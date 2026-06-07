# Session 2 Summary (2026-06-05 to 2026-06-07)

## Overview
Migrated BicBiomeCraft from 1.12.2 to 1.20.1 in 7 incremental steps, then discovered massive content gaps from the migration agents stubbing everything. Spent the second half restoring original V7.0 content and fixing bugs on 1.14.4.

## Stats
- ~20+ hours across 3 days
- ~8M+ agent tokens, 70+ agents dispatched
- 13 git branches (mc/1.7.10 through mc/1.20.1)
- Final commit: `84154df` on mc/1.14.4 — 170 files, 4016 insertions

---

## Phase 1: Migration (Day 1)

### 1.12.2 → 1.20.1 in 7 Steps
| Step | Target | Duration | Key Changes |
|------|--------|----------|-------------|
| 1 | mc/1.13.2 | 82 min | The Flattening: metadata→blockstates, FML lifecycle, SimpleChannel |
| 2 | mc/1.14.4 | 36 min | Entity system modernization, WorldSavedData changes |
| 3 | mc/1.15.2 | 16 min | Rendering engine, entity position getters |
| 4 | mc/1.16.5 | 32 min | Biome final, Mojang mappings, entity attributes |
| 5 | mc/1.18.2 | 47 min | Worldgen cliff, JDK 17, Mojang mapping renames |
| 6 | mc/1.19.4 | 26 min | RegisterEvent, DamageSource refactor |
| 7 | mc/1.20.1 | 18 min | Material removed, level() accessor |

Data/api/color layers unchanged across all 7 steps (verified by diff).

### What Agents Stubbed During Migration
- BicChunkProvider (custom terrain)
- Zone surface replacement
- Zone decoration (fire/crystal/mushroom)
- Tree generation during worldgen
- Ore generation
- Structure generation
- TintedBlockModelLoader (dynamic models)
- OreDictionary → Tags
- Entity spawns
- Creative tabs, lang files, loot tables

---

## Phase 2: Stub Restoration (Day 1-2)

### Systems Restored Across ALL Versions
- Structures (addStructure / biome tags)
- Dynamic models (ICustomModelLoader on 1.13-1.14, ModelBakeEvent on 1.15+)
- Tags + recipes (JSON for 1.13-1.16, programmatic where available)
- Entity spawns wired to biomes
- Entity rendering fixes (ZombieModel crash, flying legs, head tracking)
- Zone surface replacement (buildSurface on 1.14-1.15, SurfaceBuilder on 1.16, ChunkEvent.Load on 1.18+)
- Zone decoration (fire, crystal scatter, mushrooms)
- Creative tabs, en_us.json lang, loot tables (101 files), model JSON format fixes

### 1.20.1-Specific Fixes (by user's agent)
- TintedBlockModelLoader: sprite extraction from baked vanilla models (undocumented technique)
- 11 cascading fixes from one debug task
- 81 dynamic models, raw vertex cross saplings
- Properly renders in-game with JEI integration

---

## Phase 3: Content Fidelity Audit (Day 2)

### Discovery: 51 of 71 Textures Unused
Traced all 26 image_part files to original V7.0 code via sprite sheet indices in mod_tung.java constructors. Found missing: clouds, huge saplings, plants, moss, penium dimension blocks.

### V7.0 Deep Analysis
- Deobfuscated 331 decompiled source files (class names: alf→Block, xe→World, etc.)
- Read BiomeDecoratorBicBiome (master decorator) — mapped all vegetation rates
- Cross-referenced all 54 biome classes against our BiomeDefinitions
- Found 3 critical + 4 significant divergences in biome fidelity
- Mapped per-biome decorator values (flowers, grass, reeds, waterlily, etc.)
- Discovered Wonderer/Ninja are GLOBAL spawns (weight 1, monster category), not per-biome

### Key Documents Created
- `docs/ORIGINAL_CONTENT_TRACEABILITY.md` — block-by-block V7.0 mapping
- `docs/BIOME_FIDELITY_CROSSREF.md` — original vs rebuild comparison
- `docs/V7_MISSING_CONTENT_ANALYSIS.md` — 1053-line analysis with pseudo-implementations
- `docs/DECORATOR_VALUES_MAPPING.md` — per-biome vegetation rates
- `docs/CLOUD_SYSTEM_INVESTIGATION.md` — cloud block/worldgen details
- `docs/RESEARCH_fabric_migration.md` — Fabric/Sodium port feasibility
- `docs/RESEARCH_neoforge_migration.md` — NeoForge migration research
- `docs/RESEARCH_tags_migration.md` — Tags system research

---

## Phase 4: Content Restoration on 1.14.4 (Day 2-3)

### Plans A-G Executed

**Plan A: Vegetation Rates**
- Extended BiomeDefinition with flowersPerChunk, grassPerChunk, reedsPerChunk, etc.
- Populated all 54 definitions from verified V7.0 source
- generateVegetation() places all non-tree vegetation with original rates

**Plan B: Huge Saplings**
- 6 custom-textured + 4 tinted huge saplings
- Two-stage growth (BooleanProperty READY), height 10-99 blocks
- 10% of leaf sapling drops are huge variant

**Plan C: Multi-Tree Expansion**
- Per-definition treeTypeWeights overrides
- BTForest→birch, TMountain→spruce, Jungle→swamp/big_oak mix
- Cross-color mapping skipped (user decision: original was illogical)

**Plan D: Cloud System**
- 3 cloud blocks (Cloud, Red Cloud, Pendulum Cloud)
- Semi-transparent, entity bounce (motionY += 1.5), no melting (user decision)
- 4 worldgen algorithms, zone-mapped generation
- Cloud density/size tuned across 3 iterations

**Plan E: Plants, Moss, Vines**
- 4 decorative plants (Yamariki, Hamuraika, Sajamila, Reyuki) + loot tables
- 2 moss blocks (shade-seeking, melts in light > 11)
- 5 reyuki dye recipes
- Vines handled via hasVines field in Plan A

**Plan F: Tree Generator Fixes**
- Already done by Plan C

**Plan G: Death Spawn Weights**
- Fixed DEATH_MONSTERS: added Blaze, corrected weights (30:1 ratio)

### Additional Fixes
- Worldgen deadlock: 6 paths fixed (cached singleton, BiomeProvider, deferred markDirty)
- resolveBlock air bug: ForgeRegistries returns AIR for unknowns
- ForgeRegistries PIG bug: returns PIG for unknown entity IDs
- Spawn list timing: deferred to FMLCommonSetupEvent
- TintedBlockModelLoader: ICustomModelLoader→ModelBakeEvent on 1.14.4
- Zone-gated mob spawning: decoration-time per-chunk probability, no spawn lists
- Per-biome creature lists: wolves in forest, ocelots in jungle
- 75 blockstate JSONs for tinted blocks
- Plant/moss loot tables

---

## Phase 5: Bug Discovery (Day 3)

### Zone Coherence Issue (OPEN — #1 priority for next session)
Multiple zones appear within one biome instance instead of one zone per biome. Root cause: multi-threaded worldgen creates flood-fill race condition. Two wrong fixes attempted and documented. Full writeup at `docs/ISSUE_zone_coherence.md`.

### Remaining Open Items
- Zone coherence fix
- Forward propagation (1.14.4 → 1.15.2 → 1.16.5 → 1.18.2 → 1.19.4 → 1.20.1)
- Custom terrain generation (BicChunkProvider)
- Vanilla structures on 1.18+ (biome tags)
- Prototype branches (NeoForge, Fabric) — blocked on everything else
