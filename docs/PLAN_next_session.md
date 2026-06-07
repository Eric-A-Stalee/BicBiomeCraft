# Plan: Next Session

Priority order. Each item must be verified in-game before moving to the next.
All work starts on 1.14.4 unless noted.

---

## 1. Zone Coherence Fix (ARCHITECTURAL — #1 priority)

**Problem:** Multi-threaded worldgen causes multiple zones per biome instance. Flood-fill race condition.

**Full writeup:** `docs/ISSUE_zone_coherence.md` (6 approaches analyzed)

**Recommended approach:** Neighbor consensus (Approach 5)
- When getOrAssignZone() is called, FIRST check adjacent same-archetype chunks for existing zone
- If found, adopt that zone (consensus)
- If not found, pick via Voronoi + flood-fill
- Makes zone assignment order-independent within a biome region

**After fixing:**
- Revert per-tree zone resolution (unnecessary if coherence works)
- Verify: one biome instance = one zone everywhere (surface, trees, decoration)
- Test: create world, fly through biomes, confirm no zone patchwork

**Files likely affected:** ZoneStorage.java (getOrAssignZone, floodFillZone)

---

## 2. Forward Propagation (1.14.4 → 1.20.1)

**Only after zone coherence is fixed and tested on 1.14.4.**

Sequential, one version at a time, verified at each step. Skip 1.13.2.

### Per-version adaptation needed:

**1.15.2:**
- ModelBakeEvent (already has it from earlier work — merge with new content)
- BiomeProvider.getNoiseBiome() uses quarter-resolution coordinates
- Same buildSurface/decorate override pattern as 1.14.4

**1.16.5:**
- Biome is final — ZoneSurfaceBuilder + ZoneDecorationFeature classes
- ModelBakeEvent (different API: Vector3f, AtlasTexture naming)
- Entity attributes via GlobalEntityTypeAttributes
- DeferredRegister pattern

**1.18.2:**
- ChunkEvent.Load for zone surface/decoration (no buildSurface override)
- ModelBakeEvent (different class renames: BakedModel, BlockModelRotation)
- JDK 17
- SavedData (not WorldSavedData)
- EntityAttributeCreationEvent
- Mineable tags required

**1.19.4:**
- ModelEvent.ModifyBakingResult (not ModelBakeEvent)
- RegisterEvent (not RegistryEvent)
- org.joml.Vector3f
- Sprite extraction from baked vanilla models (atlas stale on worker thread)

**1.20.1:**
- Same as 1.19.4
- Material system removed (Block.Properties.of().mapColor())
- Entity.level() accessor
- All the 1.20.1 agent's 11 fixes already applied (creative tabs, lang, loot, etc.)

### What propagates (from UNCOMMITTED_CHANGES_TRACKER.md):
- Data layer changes (BiomeDefinition vegetation fields, BiomeDefinitions values, TreeDefinitions huge variants, spawn list cleanup) — IDENTICAL across all versions
- Impl changes (vegetation generation, huge saplings, clouds, plants, moss, ore gen, mob spawning, ModelBakeEvent) — version-specific adaptation needed
- Resource files (blockstate JSONs, loot tables, recipes, textures) — mostly identical

### Approach:
- One agent per version
- Agent reads 1.14.4 workspace for logic, adapts API for target version
- Sequential: each agent verifies build + launch before next starts
- Commit each version to its git branch

---

## 3. Remaining Open Items (after propagation)

### Structures on 1.18+ (#29)
- Biome tags for structure spawning exist but BiomeGenerationSettings.Builder is empty
- May need verification that structures actually generate on 1.18-1.20

### Custom Terrain Generation (#30)
- BicChunkProvider stubbed since 1.14.4
- Per-position height variation within biomes (BicTerrainNoise)
- Lower priority — mod works without it, but terrain is vanilla-shaped

### Tinted Huge Saplings for Birch/Spruce/Acacia
- We have tinted oak huge saplings (blue/green/orange/red)
- Tinted birch/spruce/acacia huge saplings don't exist yet
- Not urgent — can be added later

### Cloud Tuning
- May need further adjustment after zone coherence fix
- Clouds should only generate in GEOMETRIC biome types

### Prototype Branches (#17, #18)
- NeoForge and Fabric prototypes
- Blocked on ALL of the above
- Research docs ready: docs/RESEARCH_neoforge_migration.md, docs/RESEARCH_fabric_migration.md

---

## 4. Session Preparation Checklist

Before starting next session:
- [ ] Read docs/ISSUE_zone_coherence.md (zone coherence full writeup)
- [ ] Read docs/UNCOMMITTED_CHANGES_TRACKER.md (what changed on 1.14.4)
- [ ] Read docs/SESSION_2_SUMMARY.md (what was done and how)
- [ ] Read memory files (project_next_session.md, project_zone_coherence.md)
- [ ] The V7.0 decompiled source is deobfuscated — readable class names
- [ ] All content restoration plans at docs/PLAN_A through PLAN_G (completed)
- [ ] Biome fidelity cross-reference at docs/BIOME_FIDELITY_CROSSREF.md
