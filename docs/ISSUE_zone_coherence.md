# Zone Coherence Issue

## The Problem

When Minecraft generates a contiguous biome region (e.g., a large area of TUNG_SFOREST), MULTIPLE zone types appear within that single biome instance. You get purple grass + purple trees in one area and white grass + white trees 100 blocks away, within the same generated biome.

**Expected behavior:** Each generated biome instance gets ONE zone roll. The entire contiguous TUNG_SFOREST region is either all-WHITE or all-PURPLE or all-NETHER — not a patchwork. Different instances of the same biome type (a second TUNG_SFOREST elsewhere on the map) would get a different zone roll.

**Actual behavior:** Each chunk within the biome gets its own zone via Voronoi noise. Voronoi cells don't respect biome boundaries. The flood-fill system is supposed to enforce coherence but fails under multi-threaded worldgen.

## Root Cause: Flood-Fill Race Condition

### How zone assignment works now:
1. Chunk X starts generating on Worker-Thread-A
2. `getOrAssignZone()` checks `chunkZones` — empty for this chunk
3. `ZoneResolver.getZone()` picks a zone via Voronoi noise → WHITE
4. `chunkZones.putIfAbsent(key, WHITE)` — stored
5. `floodFillZone()` BFS expands to neighboring chunks, assigning them WHITE too
6. But meanwhile, Chunk Y (50 chunks away) starts generating on Worker-Thread-B
7. Chunk Y's Voronoi says PURPLE (different Voronoi cell)
8. Chunk Y's flood-fill starts assigning PURPLE to its neighbors
9. The two flood-fills race — whoever reaches a chunk first wins (putIfAbsent)
10. Result: a patchwork of WHITE and PURPLE within one biome

### Why it worked in 1.7.10-1.12.2:
Worldgen was single-threaded. One chunk generated at a time. The first chunk to generate in a biome region would flood-fill the entire region before the next chunk started generating. No race.

### Why it breaks in 1.14.4+:
Worldgen is multi-threaded. Multiple chunks generate simultaneously on different Worker threads. Each does its own flood-fill concurrently. The fills can't reach the entire biome region before other threads start generating more chunks with potentially different zones.

## The Deeper Design Question

The current system assigns zones per-CHUNK via Voronoi noise, then flood-fills to make nearby chunks agree. This is fundamentally a per-chunk system with coherence patching.

The user's intended design is per-BIOME-INSTANCE: detect the contiguous region of the same biome, assign ONE zone to the entire region. This is fundamentally different.

### Approach 1: Fix the flood-fill race
- Use a global lock or synchronization point so only one flood-fill runs at a time
- Pro: minimal code change
- Con: serializes worldgen, massive performance hit

### Approach 2: Pre-compute zones at biome placement time
- During BiomeProvider setup (before any chunks generate), identify contiguous biome regions and assign zones
- Pro: zones are determined before worldgen starts, no race possible
- Con: requires understanding MC's biome generation internals, may not be feasible with modded BiomeProvider

### Approach 3: Seed-deterministic zone assignment without flood-fill
- Instead of Voronoi cells (which are independent of biome boundaries), compute zone from biome region identity
- E.g., hash the biome's origin point (first chunk of contiguous region) to determine zone
- Pro: deterministic, no flood-fill needed, no race condition
- Con: requires detecting biome region boundaries, which may not be available during decoration

### Approach 4: Larger Voronoi cells that approximate biome boundaries
- Increase Voronoi cell size to be larger than typical biome regions
- Most biome instances would fall within a single Voronoi cell, getting one zone
- Pro: simple, no architectural change
- Con: doesn't guarantee 1:1 mapping, some biomes would still straddle cells

### Approach 5: Zone assignment on first access with consensus
- First chunk in a biome region picks a zone
- Subsequent chunks query neighbors: if any neighbor of the same archetype already has a zone, use THAT zone instead of Voronoi
- Only fall back to Voronoi if no neighbors have been assigned yet
- Pro: works with multi-threading (each chunk checks already-assigned neighbors)
- Con: generation order matters — if chunks generate in a specific pattern, could still get multiple zones

### Approach 6: BiomeProvider-level zone pre-assignment
- During world creation, extend BiomeProvider to walk the biome map and assign zones per contiguous region
- Store in a structure accessible during worldgen
- Pro: clean separation, zones decided before any chunk generates
- Con: requires BiomeProvider extension, may conflict with other worldgen mods

## What Currently Exists

### ZoneStorage (persistent WorldSavedData)
- `chunkZones: ConcurrentHashMap<Long, ZoneType>` — per-chunk zone assignment
- `getOrAssignZone(seed, biomeProvider, chunkX, chunkZ, archetype)` — lookup or assign + flood-fill
- `floodFillZone(biomeProvider, seed, startX, startZ, zone, archetype)` — BFS expansion
- Flood-fill uses BiomeProvider (safe, no chunk loading) to check if neighbors share the same archetype
- MAX_RADIUS = 32 chunks for flood-fill expansion

### ZoneResolver (noise-based)
- `getZone(seed, blockX, blockZ, archetype)` — Voronoi noise → zone type
- `getZoneWithBlend(seed, blockX, blockZ, archetype)` — with blend info
- Voronoi cell size determines how large zones are before flood-fill
- Zone weights from `ZoneWeightTables` determine probability distribution

### Key Parameters
- Voronoi scale factor in ZoneResolver (determines cell size)
- MAX_RADIUS in ZoneStorage (limits flood-fill expansion)
- Zone weight tables per archetype (probability of each zone type)

## Impact on Other Systems

### Surface generation (buildSurface)
Currently resolves zone per block column. If zone coherence is fixed (one zone per biome instance), this would still work but would always get the same zone for every column in the biome. No code change needed.

### Zone decoration (fire/crystal/mushroom)
Currently resolves zone per chunk. Same — would get same zone for every chunk. No change needed.

### Tree generation
Currently resolves zone per tree position (latest fix) or per chunk. With coherence fix, all trees in one biome instance get the same zone. The per-tree resolution would be unnecessary overhead but wouldn't break anything.

### Zone sync (server → client)
ZoneSyncEventHandler sends chunk zones to clients. No change needed — chunks still have zones, just all the same within a biome instance.

## Recommendation

Start with Approach 5 (neighbor consensus) as it's the most practical for multi-threaded worldgen:
1. When `getOrAssignZone()` is called for a new chunk, FIRST check if any adjacent chunk of the same archetype already has a zone assigned
2. If yes, use THAT zone (consensus with existing assignment)
3. If no, pick via Voronoi and flood-fill
4. This makes zone assignment order-independent within a biome region — the first chunk to generate "seeds" the zone, and all subsequent chunks in the same biome adopt it

This doesn't require any changes to BiomeProvider, worldgen hooks, or synchronization. It works with multi-threaded generation because each chunk independently checks its neighbors before choosing. The only race is between truly simultaneously-generating chunks with no assigned neighbors — which would be rare and could be further mitigated by checking a wider neighbor radius.

## Related Fixes Applied (may need revision)

- Tree resolution was changed to per-tree position (may revert to per-chunk if coherence is fixed)
- `overrideZoneForDefinitionTree()` was added then removed (biome-level tree override — wrong approach)
- Flood-fill uses BiomeProvider (thread-safe, correct)
- Flood-fill is NOT skipped on worker threads (correct, but race condition remains)
