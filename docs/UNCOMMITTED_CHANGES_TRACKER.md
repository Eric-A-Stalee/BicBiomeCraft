# Uncommitted Changes Tracker

Changes made on 1.14.4 since last git commit (`47f9d51` — backport rendering fixes).
These ALL need to propagate forward to 1.15.2 → 1.20.1 after content restoration is complete.

## Fixes Applied to 1.14.4 (not yet committed or propagated)

### Worldgen Deadlock Fix (6 paths)
**Files:** ZoneStorage.java, ParameterizedBiome.java, SubBiomeSpawnHandler.java, ZoneSyncEventHandler.java
- ZoneStorage: cached singleton pattern, deferred markDirty via AtomicBoolean, BiomeProvider-only flood-fill
- ParameterizedBiome: removed cachedServerWorld, uses ZoneStorage.getServerInstance() + getCachedBiomeProvider()
- SubBiomeSpawnHandler: BiomeProvider instead of world.getBiome()
- ZoneSyncEventHandler: calls ZoneStorage.initServerInstance() not ParameterizedBiome.setCachedWorld()

### resolveBlock Air Bug Fix
**File:** ParameterizedBiome.java
- ForgeRegistries returns air for unknown block IDs
- resolveBlock() now checks for air and returns null, letting fallbacks work

### ZoneSyncEventHandler Wiring Fix
**File:** ZoneSyncEventHandler.java
- WorldEvent.Load calls ZoneStorage.initServerInstance() (was calling ParameterizedBiome.setCachedWorld())
- WorldEvent.Unload calls ZoneStorage.clearServerInstance()

### Entity Rendering Fixes
**Files:** ClientProxy.java, EntityTungBoss.java, EntityTungSoulEater.java
- ZombieModel → BipedModel (ClassCastException fix)
- Flying entity leg animation zeroed
- Head tracking AI goals (LookAtGoal, LookRandomlyGoal)

### Zone Surface Replacement
**File:** ParameterizedBiome.java
- buildSurface() override with zone-aware SurfaceBuilderConfig
- Per-zone surface blocks (netherrack, glass, quartz, mycelium, grass)
- Hybrid zone mixing, blend support

### Zone Decoration
**File:** ParameterizedBiome.java
- decorate() override with zone-aware fire/crystal/mushroom generation
- NETHER: fire placement
- CRYSTAL: ice/packed_ice/glowstone scatter
- MUSHROOM: huge + small mushroom scatter

### Tree Generation
**File:** ParameterizedBiome.java
- Full tree selection pipeline ported from 1.12.2
- Zone-aware tree color selection
- TreeTypeWeight[] rolling
- Chromatic tree matching

### Entity Spawn Wiring
**File:** ParameterizedBiome.java
- addSpawnEntries() reads BiomeDefinition.monsterSpawns/creatureSpawns
- resolveEntityType() with bicbiome→bicbiomecraft namespace remapping

### Tags + Recipes (JSON)
**Files:** resources/data/ (37 JSON files), ModDictionaries.java, ModRecipes.java
- 6 tag files (logs, leaves, saplings for blocks + items)
- 31 plank recipe JSONs

### Structure Spawning
**File:** ParameterizedBiome.java
- registerStructuresForType() via Biome.addStructure()
- Jungle temples, witch huts, villages, desert temples per BiomeType

### TintedBlockModelLoader
**File:** TintedBlockModelLoader.java
- Texture paths updated for 1.13+ naming (block/ not blocks/)
- Oak added to tinted colors

### Debug Logging (TO REMOVE)
**File:** ParameterizedBiome.java
- BIC-DBG, BIC-SURF, BIC-CACHE println statements — REMOVE before committing

### Plan A: Vegetation Rates (2026-06-06)
**Files:** BiomeDefinition.java, BiomeDefinitions.java, ParameterizedBiome.java
- BiomeDefinition: +bigMushroomsPerChunk (int), +hasVines (boolean) fields
- BiomeDefinitions: All 54 constructors updated with new params (13 have hasVines=true)
- ParameterizedBiome: +generateVegetation() places flowers/grass/reeds/waterlily/deadbush/clay/cacti/bigMushrooms/vines
- Zone-aware rates via BiomeDefinitions.forZone()
- Sentinel -999 handling, +10 reed bonus, 25%/12.5% mushroom scatter rates
- Removed obsolete decorator TODO comments

### Plan B: Huge Saplings (2026-06-06)
**New File:** ParameterizedHugeSaplingBlock.java
- Extends BushBlock + IGrowable, two-stage growth matching V7.0
- Takes normalTree + hugeTree TreeDefinition pair

**Files:** ModBlocks.java, ModItems.java, ParameterizedLeafBlock.java
- ModBlocks: +hugeSaplingBlocks array, +registerHugeSaplingBlocks(), +findHugeTree()
- ModItems: +BlockItem registration for hugeSaplingBlocks
- ParameterizedLeafBlock: +getDrops() with 20% drop chance, 10% huge sapling of those

**Assets:** 5 renamed textures, 6 blockstate JSONs, 6 block model JSONs, 6 item model JSONs

**FIXED (post Plan B):**
1. ~~readyToGrow per-class~~ → BooleanProperty READY on blockstate (per-position)
2. Tinted oak hugeSaplingId strings are dead references — TODO: implement tinted huge saplings (not delete refs)
3. Leaf drop WARNING for tinted oaks — will resolve when tinted huge saplings are implemented
4. ~~HugeTreeDelegate 10-12 height~~ → baseHeight + rand.nextInt(baseHeight * 9) = 10-99

### Plan C: Multi-Tree Support (2026-06-06)
**Files:** BiomeDefinition.java, BiomeDefinitions.java, BiomeType.java, ParameterizedBiome.java
- BiomeDefinition: +treeTypeWeights (TreeTypeWeight[]) optional per-definition override field
  - Backwards-compatible: existing 29-arg constructor delegates to new 30-arg with null
- BiomeDefinitions: Per-definition tree type weight overrides for 5 biomes:
  - TUNG_BTFOREST: [birch 1.0] -- V7.0: always birch (nextInt(1)==0)
  - TUNG_TMOUNTAIN: [spruce 1.0] -- V7.0: 100% spruce (33% small, 67% tall)
  - TUNG_JUNGLE: [swamp 0.50, big_oak 0.50] -- V7.0: 50% swamp tree, 50% big oak
  - SBIG_JUNGLE: [big_oak 1.0] -- V7.0: always huge jungle trees
  - SSNOW_BIG_JUNGLE: [big_oak 1.0] -- V7.0: always huge jungle trees
- BiomeType: ALL_TREES weights expanded to 6 types: big_oak, swamp, oak, birch, spruce, acacia
- ParameterizedBiome: +getShapeForVanillaType("swamp"/"big_oak"), rollVanillaTreeType now instance method

**User decisions (deviations from plan):**
- Cross-color tree mapping NOT changed (user: "the original was illogical")
- DMountain keeps yellow trees (not reverted to V7.0 purple)

### Plan E: Plants, Moss, and Vines (2026-06-06)
**New Files:** BicPlantBlock.java, BicMossBlock.java
- BicPlantBlock: parameterized BushBlock for yamariki/hamuraika/sajamila/reyuki
  - Cross-shaped, CUTOUT render, zero hardness, places on grass/dirt/farmland/tung_grass
- BicMossBlock: parameterized block for moss/moss2 (Z-strip and X-strip variants)
  - Carpet-style flat model, CUTOUT render, shade-seeking (light>11 = remove)
  - Places only on vanilla grass/dirt/farmland (not mod colored grass)

**Files:** ModBlocks.java, ModItems.java, ParameterizedBiome.java
- ModBlocks: +plantBlocks[4], +mossBlocks[2], +registerPlantBlocks(), +registerMossBlocks()
- ModItems: +BlockItem registration for 4 plants + 2 moss
- ParameterizedBiome: +plant scatter (3+2+3+2 calls x 64 attempts) + moss scatter (6+4 calls x 64 attempts) in generateVegetation()

**Assets:** 6 blockstate JSONs, 6 block model JSONs (4 cross + 2 carpet), 6 item model JSONs
- 2 textures renamed: image_part_177->moss.png, image_part_178->moss2.png
- 5 reyuki dye recipe JSONs (shaped, position-dependent, matching V7.0 PoisenFox lines 640-644)
- 6 language entries in en_us.json
- Vines already handled in Plan A -- no changes needed

### Plan G: Death Spawn Weight Fix (2026-06-06)
**File:** BiomeDefinitions.java (DEATH_MONSTERS list only)
- Fixed spawn weights to match V7.0 BiomeGenTungDeath constructor:
  - zombie_pigman: 5 -> 30, ghast: 5 -> 30, magma_cube: 2 -> 5
  - tung_monster: 2 -> 1, tung_soul_eater: 2 -> 1
  - Added missing blaze: weight 30, min 4, max 4
- Verified against decompiled source: pp=PigZombie(30), pt=Ghast(30), pr=MagmaCube(5), pj=Blaze(30)
- Affects 4 biomes sharing DEATH_MONSTERS: TUNG_DEATH, NETHER_MEGA_JUNGLE, NETHER_PILLAR, NETHER_TRIANGLE
- Total weight: vanilla nether 95 (~98%) vs custom 2 (~2%) — matches original ratio

### Plan D: Cloud System (2026-06-06)
**New File:** CloudBlock.java
- Parameterized block for 3 cloud types: CLOUD, RED_CLOUD, PENDULUM_CLOUD
- Material: WOOL, hardness 0.0, sound CLOTH, light opacity 3
- Semi-transparent: isSolid=false, TRANSLUCENT render layer
- Entity bounce: onEntityWalk motionY += 1.5 (all 3 types, V7.0 authoritative)
- ~~Light-based melting~~ REMOVED (user decision: likely unintentional V7.0 inheritance from BlockSnow)

**Files:** ModBlocks.java, ModItems.java, ParameterizedBiome.java
- ModBlocks: +cloudBlocks[3] array, +registerCloudBlocks()
- ModItems: +BlockItem registration for 3 cloud blocks
- ParameterizedBiome: +generateCloudDecoration(), +generateCloudScatter()
  - Port of all 4 V7.0 WorldGenerator classes (TCL, PTCL, TTPCL, TRCL)
  - 64 scatter attempts per call, matching V7.0 exactly
  - Zone mapping: TUNG(6+1), GLASS(2), NETHER(2), PURPLE/WHITE/YELLOW/GREEN(1)
  - Non-zone DEATH biomes: 2x TRCL + 1x TCL
  - Cached cloud block refs, lazy-initialized

**Assets:** 3 blockstate JSONs, 3 block model JSONs, 3 item model JSONs, 3 lang entries

## Changes NOT Yet Applied to 1.14.4 (from content restoration plans)

- ~~Plan A: BiomeDefinition vegetation fields extension~~ DONE (2026-06-06)
- ~~Plan B: Huge saplings~~ DONE (2026-06-06) -- with known issues above
- ~~Plan C: Multi-tree expansion~~ DONE (2026-06-06)
- ~~Plan D: Cloud system~~ DONE (2026-06-06)
- ~~Plan E: Plants, moss, vines~~ DONE (2026-06-06)
- ~~Plan F: Tree generator fixes (F2, F3)~~ ALREADY DONE by Plan C (2026-06-06) -- BTForest [birch 1.0], TMountain [spruce 1.0]
- ~~Plan G: Death spawn weight fix (F1)~~ DONE (2026-06-06)

### Post-Plan Fixes (2026-06-06)
**Files:** ParameterizedHugeSaplingBlock.java, ParameterizedTreeGenerator.java, ParameterizedBiome.java, CloudBlock.java
- Huge sapling: readyToGrow → BooleanProperty READY (per-position)
- Huge sapling blockstate JSONs: added ready=false/true variants
- Huge tree height: rand.nextInt(3)+base → base+rand.nextInt(base*9) (10-99 range)
- Cloud melting removed (tickRandomly removed from properties, tick() deleted)
- Cloud scatter: 64 individual blocks → clusterCount disc clusters (radius 2-3, scales with spread)
- Debug printlns removed from ParameterizedBiome (BIC-DBG, BIC-SURF, BIC-CACHE)
- 63 tinted blockstate JSONs added for birch/spruce/acacia × 7 colors (ICustomModelLoader routing)

### Ore Generation (2026-06-06)
**Files:** MaterialDefinitions.java (data), ModWorldGen.java (impl), ParameterizedBiome.java (impl)
- MaterialDefinitions: Fixed OreGeneration params to match V7.0 mod_tungGeneration (vein sizes, Y ranges, counts)
- ModWorldGen: Rewritten from stub, iterates MaterialDefinitions.ALL, Feature.ORE.place()
- ParameterizedBiome: decorate() now handles UNDERGROUND_ORES stage, zone-aware nether gating
- Nether-gated ores (Whlopmore, Crevbura, Penoium) only spawn in nether zones

### Bug Fixes: Tinted Models + Clouds (2026-06-06)
**Files:** TintedBlockModelLoader.java, ClientProxy.java, BicBiomeCraft.java, RegistrationHandler.java, ParameterizedBiome.java

**Bug 1 — Tinted block models (checkerboard fix):**
- TintedBlockModelLoader: Complete rewrite from ICustomModelLoader to ModelBakeEvent
  - ICustomModelLoader.accepts() never called in 1.14.4 for blockstate-referenced models
  - Now uses @SubscribeEvent onModelBake() with FaceBakery.makeBakedQuad() (1.14.4 API)
  - Generates and injects IBakedModel at correct ModelResourceLocation keys
  - 25 log (x3 axes) + 25 leaf + 38 sapling models
- ClientProxy: registerTintedModelLoader() takes IEventBus parameter
- BicBiomeCraft: Registers loader from constructor (FMLJavaModLoadingContext only valid there)
- RegistrationHandler: Removed old registerTintedModelLoader() call from ModelRegistryEvent
- 12 new blockstate JSONs for tinted oak blocks: {blue,green,orange,red}_{log,leaf,sapling}.json

**Bug 2 — Cloud generation improvements:**
- generateCloudScatter(): radius 1-2 -> 1-4, added Y thickness 1-3 layers (3D blobs)
  - Upper layers shrink radius for rounded shape
  - Increased cluster count formula
- Attempt counts: TCL 1->2, PTCL 2->3, TTPCL 2->4, TRCL 2->3

**Bug 3 — TungMonster/SoulEater spawns: NO CHANGE (correct as-is)**
- V7.0 original has global weight-1 (mod_tung.java addSpawn) + per-biome weight-2 (BiomeGenTung)
- Current code: only Wonderer+Ninja global. TUNG_MONSTERS per-biome weight-2 is correct.

## Propagation Order (after 1.14.4 is fully working)

1.14.4 → 1.15.2 → 1.16.5 → 1.18.2 → 1.19.4 → 1.20.1

Sequential, one at a time, verified at each step.
Skip 1.13.2 (not a development target).

### Zone-Gated Mob Spawning (2026-06-07)
**Files:** BiomeDefinitions.java (data), ModEntities.java (impl), BicBiomeCraft.java (impl), ParameterizedBiome.java (impl)
- TUNG_MONSTERS → empty list (custom mobs no longer in spawn lists)
- ModEntities.registerGlobalSpawns() → deleted (no global spawn list injection)
- BicBiomeCraft.commonSetup: removed registerGlobalSpawns() call
- ParameterizedBiome.decorate(): added zone-gated per-chunk probability spawning
  - Hostile zones (TUNG/NETHER/NETHER_HYBRID): TungMonster 1/40, SoulEater 1/60
  - Other zones: Wonderer 1/25, Ninja 1/37
  - Non-zone Death biomes: TungMonster 1/40, SoulEater 1/60
  - spawnModEntity() helper: finds surface Y, creates entity, places at random XZ
- Mobs spawn ONCE during chunk generation, never respawn via tick-based system
- No interference with vanilla spawn system or other mods

### Tinted Model Fix — ModelBakeEvent (2026-06-07)
**Files:** TintedBlockModelLoader.java (complete rewrite), ClientProxy.java, BicBiomeCraft.java, RegistrationHandler.java
- ICustomModelLoader approach abandoned (MC never calls accepts() on 1.14.4)
- Switched to ModelBakeEvent: generates IBakedModel via FaceBakery at startup/reload
- 25 logs × 3 axes + 25 leaves + 38 saplings generated dynamically
- 12 missing tinted oak blockstate JSONs created
- Registration moved to mod constructor (FMLJavaModLoadingContext valid there)

### Cloud Shape Improvements (2026-06-07)
**File:** ParameterizedBiome.java
- Cluster radius: 1-4 (was 1-2)
- Y thickness: 1-3 layers with shrinking upper layers (was flat)
- Attempt counts increased: TCL 2, PTCL 3, TTPCL 4, TRCL 3

### Per-Biome Spawn Lists (2026-06-07)
**File:** BiomeDefinitions.java (data)
- Added FOREST_CREATURES (wolf 5), MOUNTAIN_CREATURES (wolf 8), JUNGLE_CREATURES (chicken 10), JUNGLE_MONSTERS (ocelot 2)
- TUNG_CREATURES → empty (Wonderer/Ninja now zone-gated decoration spawns)
- Applied to TUNG_BTFOREST, TUNG_SFOREST, TUNG_TMOUNTAIN, TUNG_JUNGLE
- Vanilla spawn lists preserved (not cleared) for modpack compatibility

### Spawn List Timing Fix (2026-06-07)
**File:** ParameterizedBiome.java, ModBiomes.java
- populateSpawnLists() deferred to FMLCommonSetupEvent (was in biome constructor)
- Fixes ForgeRegistries returning PIG for entity lookups before registration completes
- PIG guard in resolveEntityType() as defense-in-depth

### Cloud Density/Size Tuning Round 2 (2026-06-07)
**File:** ParameterizedBiome.java
- Cluster count divisor: /30 → /50 (fewer clusters)
- Cluster radius: 1-3 → 2-4 (slightly bigger blobs)
- Y thickness: 1-2 → 1-3 (more 3D depth)
- Origin Y: 80+random(100) (was 0-139, now biased higher)

### Remove Custom Mobs from ALL Spawn Lists (2026-06-07)
**File:** BiomeDefinitions.java (data)
- DEATH_MONSTERS: removed tung_monster(1,4,4) + tung_soul_eater(1,4,4), kept vanilla nether mobs only
- JUNGLE_MONSTERS: removed tung_soul_eater(2,4,4) + tung_monster(2,4,4), kept ocelot only
- All custom mobs now EXCLUSIVELY spawned via zone-gated decoration (no spawn list duplication)

### Per-Tree Zone Resolution (2026-06-07) — NEEDS REVISION
**File:** ParameterizedBiome.java
- Agent changed tree loop to resolve zone per-tree XZ position
- Removed overrideZoneForDefinitionTree() (biome-override approach was wrong)
- BUT: this is a band-aid for the deeper zone coherence issue (docs/ISSUE_zone_coherence.md)
- One biome instance should have ONE zone, not multiple — fixing zone coherence makes per-tree resolution unnecessary

### Plant/Moss Loot Tables (2026-06-07)
**Files:** 6 new loot table JSONs
- yamariki.json, hamuraika.json, sajamila.json, reyuki.json, moss.json, moss2.json
- All drop self with survives_explosion condition

### Session 3 Fixes (2026-06-07, commit fd207b7)

**CRITICAL: BiomeProvider caching fix (ZoneStorage.java)**
- Root cause of ALL tung-trees-everywhere: `ZoneStorage.get()` fallback created serverInstance before WorldEvent.Load but never cached `cachedBiomeProvider`. Every tree defaulted to ZoneType.TUNG (25,122 fallback hits per session → 0 after fix).
- Fix: `get()` fallback now caches biomeProvider + worldSeed alongside serverInstance.

**Tree color: getDefinitionTreeFamily() (ParameterizedBiome.java)**
- Added `getDefinitionTreeFamily()` — extracts color family from definition's treeGeneratorId
- TUNG zones now respect biome definition's preferred tree color (White Forest → white trees)
- Applied in both `handleTungZone()` and `getTreeWithTypeRoll()` TUNG-zone branches
- Added Voronoi fallback in decorate() tree path matching buildSurface() pattern

**Cloud system improvements (ParameterizedBiome.java)**
- Voronoi noise varies cloud altitude (Y 90-150) and density (0.6-1.4x) per ~300-block region
- Cluster count halved (divisor /50 → /100)
- TCL clouds restricted to TUNG zones only (V7.0: purple/white/yellow/green had no clouds)

**Vegetation fixes (ParameterizedBiome.java, BiomeDefinitions.java)**
- Tallgrass uses heightmap instead of random.nextInt(128) — see docs/ISSUE_vegetation_y_sampling.md
- Grassland grassPerChunk 1→3
- Sparse tree 1/10 chance for treesPerChunk=0 biomes (vanilla plains behavior)

**Tree generator (ParameterizedTreeGenerator.java)**
- CloudBlock excluded from isSoilBlock (no trees rooting on clouds)
- CloudBlock added to isReplaceableBlock (trees grow through clouds)

**F3 overlay (SubBiomeOverlay.java)**
- Removed redundant zone name tag — "Purple Jungle [Purple]" → "Purple Jungle"
- Gameplay tags [FIRE] [PEACEFUL] [MIXED] [MOOSHROOMS] still shown
- Zone tag code commented out (not deleted) for easy re-enable

**Docs added:** docs/ISSUE_vegetation_y_sampling.md, docs/tree_architecture.html

### Session 3 Fixes (2026-06-07, commit cf5d96a)

**Cloud config to data layer (ZoneType.java, ParameterizedBiome.java)**
- 4 cloud attempt fields on ZoneType enum (tclAttempts, ptclAttempts, ttpclAttempts, trclAttempts)
- Replaces 4 hardcoded switch statements (~50 lines removed from ParameterizedBiome)
- V7.0 mapping: TUNG=TCL+TTPCL, GLASS=PTCL, NETHER=TRCL, all others=0

**Vegetation heightmap fix (ParameterizedBiome.java)**
- Flowers, dead bushes, reeds switched from random.nextInt(128) to heightmap
- Mushrooms kept random Y (underground), water lilies kept descend-to-water

**Huge sapling model fix (TintedBlockModelLoader.java)**
- 6 original colors use V7.0 custom textures (blocks/huge_*_sapling.png)
- 4 tinted colors use tinted jungle sapling (dynamically generated)
- Deleted 12 broken static model JSONs (wrong path, no tintindex)

**Projectile renderer (ClientProxy.java)**
- ParameterizedProjectile renderer registered — staff weapons now visible

**EntityTungBoss (EntityTungBoss.java)**
- Immune to fire damage + own EntityTungFireball
- Drops TungChops + Arrow always, 1/3 chance TungSword/TungIngot/Diamond
