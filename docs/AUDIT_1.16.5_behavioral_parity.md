# Audit: mc/1.16.5 Behavioral Parity with mc/1.15.2

**Date:** 2026-06-08
**Auditor:** Claude (read-only source audit)
**Source of truth:** mc/1.15.2 (commit 59efd08)
**Target under audit:** mc/1.16.5 (commit d46e1e1)

---

## Data Layer (IDENTICAL copy from 1.15.2)

| Item | Status | Notes |
|------|--------|-------|
| BiomeType.java -- terrainIntensity field (9th param) | WORKING | Identical to 1.15.2 (git diff empty) |
| BiomeDefinitions.java -- ocelot in CREATURE, grassPerChunk=3 | WORKING | Identical to 1.15.2 (git diff empty) |
| ZoneType.java -- cloud attempt fields, WHITE grassColor 0xBBCCEE | WORKING | Identical to 1.15.2 (git diff empty) |

---

## BicTerrainNoise.java

| Item | Status | Notes |
|------|--------|-------|
| 3-octave noise with trimodal shaping (pow(0.7)+pow(0.4) blend x 1.3) | WORKING | Identical to 1.15.2: `0.55 * moderate + 0.45 * extreme) * 1.3` |
| PEAKS tier: 4.0/6.0 baseHeight/heightVariation | WORKING | Identical values: `4.0f` and `6.0f` in profile arrays |
| Intensity scales OUTPUT (not input noise) | WORKING | `out[0] = interpolateProfile(noise, BASE_HEIGHTS) * intensity` -- intensity multiplies after profile lookup |
| Debug code commented out (preserved) | WORKING | `// private static int noiseDebugCount = 0;` and related lines present |

---

## Terrain Coremod (1.14-1.16 ONLY)

| Item | Status | Notes |
|------|--------|-------|
| TerrainNoiseHook with terrainIntensity from biome | WORKING | Adapted: uses `ParameterizedBiome.getByBiome()` instead of `instanceof` (Biome is final). Gets intensity via `pb.getDefinition().type().terrainIntensity()` |
| terrain_noise_transformer.js targeting correct method | WORKING | Targets `NoiseChunkGenerator.func_222548_a` with desc `([DII)V` (fillNoiseColumn). Seed field updated to `field_236084_w_`. Local var indices adjusted (buffer=1, noiseX=2, noiseZ=3) |
| coremods.json registered | WORKING | Identical to 1.15.2 (git diff empty for coremods.json) |
| Debug code commented out in TerrainNoiseHook | WORKING | `// if (hookCallCount++ % 10000 == 0)` block preserved |

---

## Entity

| Item | Status | Notes |
|------|--------|-------|
| EntityEvilMob base class (accelerated despawn + dark pathfinding) | WORKING | Present with correct 1.16.5 mappings: `aiStep()`, `noActionTime`, `setPathfindingMalus()`, `getWalkTargetValue()`, `getMaxLocalRawBrightness()` |
| EntityTungMonster extends EntityEvilMob | WORKING | Extends EntityEvilMob, has `createAttributes()` with correct stats |
| EntityTungSoulEater extends EntityEvilMob | WORKING | Extends EntityEvilMob, has flying AI, fireball attack, fire immunity |
| EntityTungBoss: hurt override (fireball immunity) | WORKING | `source.isFire() \|\| source.getDirectEntity() instanceof EntityTungFireball` |
| EntityTungBoss: dropCustomDeathLoot | WORKING | Drops tung_chops, ARROW, random (tung_sword/tung_ingot/DIAMOND) |
| Head tracking goals on Boss + SoulEater | WORKING | Both have `LookAtGoal(this, PlayerEntity.class, 64.0F)` + `LookRandomlyGoal` |

---

## Rendering

| Item | Status | Notes |
|------|--------|-------|
| BipedModel (NOT ZombieModel) for all hostile mobs | WORKING | `new BipedModel(0.0F)` used for TungMonster, Wonderer, Ninja. `createFlyingBipedModel()` for SoulEater, Boss |
| Flying model suppression for SoulEater + Boss | WORKING | `createFlyingBipedModel()` zeros out `rightLeg.xRot`, `leftLeg.xRot`, `rightArm.xRot`, `leftArm.xRot` via `setupAnim()` override |
| ParameterizedProjectile renderer registered | **PRESENT BUT NOT WIRED** | `ModEntities.PARAMETERIZED_PROJECTILE` is registered in ModEntities but **no renderer** is registered in `ClientProxy.registerRenderers()`. 1.15.2 has `RenderingRegistry.registerEntityRenderingHandler(ModEntities.PARAMETERIZED_PROJECTILE, ...)` but 1.16.5 only registers `TUNG_FIREBALL` renderer. |
| Glass log TRANSLUCENT render layer | WORKING | `RenderTypeLookup.setRenderLayer(log, RenderType.translucent())` for logs containing "glass" |
| Glass log noOcclusion property | **PRESENT BUT NOT WIRED** | 1.15.2 `ParameterizedLogBlock` conditionally applies `.notSolid()` for glass trees (`tree.id().contains("glass") ? ... .notSolid() : ...`). 1.16.5 version has NO `noOcclusion()` in properties -- all logs use identical opaque properties. Glass logs will render translucent (via render layer) but block faces will be culled by the engine since the block reports as solid. |
| Leaf noOcclusion (Properties) | WORKING | `ParameterizedLeafBlock` constructor uses `.noOcclusion()` in Block.Properties |
| Plant + moss + huge sapling render layers | WORKING | `registerRenderLayers()` iterates all plantBlocks (cutout), mossBlocks (cutout), hugeSaplingBlocks (cutout) |

---

## Tree Generator

| Item | Status | Notes |
|------|--------|-------|
| Huge tree height: baseHeight + rand.nextInt(baseHeight * 9) | WORKING | `HugeTreeDelegate.generate()`: `height=baseHeight+rand.nextInt(baseHeight*9)` |
| Pillar tree soil check after water descent (CloudBlock exclusion) | WORKING | `generatePillarTree()`: descends through water, then `isSoilBlock()` which returns false for `CloudBlock` |
| CloudBlock in isSoilBlock (return false) | WORKING | `if (soil instanceof CloudBlock) return false;` |
| CloudBlock in isReplaceableBlock (return true) | WORKING | `\|\| block instanceof CloudBlock;` in isReplaceableBlock |

---

## Resources

| Item | Status | Notes |
|------|--------|-------|
| 6 sapling blockstate JSONs (purple, white, yellow, tung, nether, glass) | WORKING | All 6 present: `purple_sapling.json`, `white_sapling.json`, `yellow_sapling.json`, `tung_sapling.json`, `nether_sapling.json`, `glass_sapling.json` |
| 10 huge sapling lang entries | WORKING | All 10 present in en_us.json: huge_blue, huge_glass, huge_green, huge_nether, huge_orange, huge_purple, huge_red, huge_tung, huge_white, huge_yellow |
| Plant blockstate + block model + item model JSONs | WORKING | All 4 plants (yamariki, hamuraika, sajamila, reyuki) have blockstate, block model, and item model JSONs |
| Moss blockstate + block model JSONs | WORKING | moss.json and moss2.json blockstates + block models + item models present |
| Cloud block model JSONs | WORKING | cloud.json, cloud_red.json, cloud_pendulum.json blockstates + block models present |
| Texture paths use `block/` not `blocks/` | WORKING | Verified: yamariki model uses `"cross": "bicbiomecraft:block/yamariki"`, moss uses `"wool": "bicbiomecraft:block/moss"`, cloud uses `"all": "bicbiomecraft:block/cloud"` |

---

## Vegetation

| Item | Status | Notes |
|------|--------|-------|
| Flowers use heightmap | WORKING | `world.getHeight(Heightmap.Type.WORLD_SURFACE, x, z)` |
| Dead bushes use heightmap | WORKING | `world.getHeight(Heightmap.Type.WORLD_SURFACE, x, z)` |
| Reeds use heightmap | WORKING | `world.getHeight(Heightmap.Type.WORLD_SURFACE, x, z)` |
| Cacti use heightmap | WORKING | `world.getHeight(Heightmap.Type.WORLD_SURFACE, x, z)` |
| Mushrooms KEEP random Y (underground spawning) | WORKING | `random.nextInt(128)` for mushroom Y coordinate |
| Water lilies KEEP descend-to-water logic | WORKING | `int y = random.nextInt(128); while (y > 0 && world.getBlockState(...).isAir()) y--;` |
| Cloud config reads ZoneType.tclAttempts() etc | WORKING | `chunkZone.tclAttempts()`, `chunkZone.ptclAttempts()`, `chunkZone.ttpclAttempts()`, `chunkZone.trclAttempts()` -- data-driven from ZoneType fields |

---

## Worldgen Wiring (1.16.5-specific, replaces ParameterizedBiome subclass)

| Item | Status | Notes |
|------|--------|-------|
| ZoneSurfaceBuilder registered | WORKING | Registered via `RegistrationHandler.registerSurfaceBuilders()` -> `ZoneWorldGenHandler.registerSurfaceBuilders()` |
| ZoneDecorationFeature registered | WORKING | Registered via `RegistrationHandler.registerFeatures()` -> `ZoneWorldGenHandler.registerFeatures()` |
| BiomeLoadingEvent injects surface builder + feature | WORKING | `ZoneWorldGenHandler.onBiomeLoading()` replaces surface builder and adds VEGETAL_DECORATION feature for `bicbiomecraft:` biomes |
| ConfiguredSurfaceBuilder + ConfiguredFeature in WorldGenRegistries | WORKING | `ZoneWorldGenHandler.register()` registers both to WorldGenRegistries during commonSetup |
| Zone-aware grass/foliage color via block color handlers | WORKING | Since Biome is final, ClientProxy registers block color handlers on GRASS_BLOCK and vanilla leaf blocks that resolve zone via `ParameterizedBiome.getByBiome()` + ZoneStorage |
| Biome lookup via ParameterizedBiome.getByBiome() | WORKING | Identity-based cache with ResourceLocation fallback for dynamic registry recreation |

---

## Summary

### Issues Found: 2

**1. PARAMETERIZED_PROJECTILE renderer not registered (PRESENT BUT NOT WIRED)**
- **File:** `src/main/java/com/bicbiomecraft/impl/ClientProxy.java`
- **Gap:** Entity type `ModEntities.PARAMETERIZED_PROJECTILE` is registered in `ModEntities.registerAll()` and has a static TYPE field set, but `ClientProxy.registerRenderers()` does not call `RenderingRegistry.registerEntityRenderingHandler(ModEntities.PARAMETERIZED_PROJECTILE, ...)`. The 1.15.2 version registers this at line 204. Without this, parameterized projectiles will crash on the client when rendered.
- **Fix:** Add renderer registration line to `ClientProxy.registerRenderers()`:
  ```java
  RenderingRegistry.registerEntityRenderingHandler(ModEntities.PARAMETERIZED_PROJECTILE,
      (IRenderFactory) manager -> new RenderProjectile(manager));
  ```

**2. Glass log missing noOcclusion() property (PRESENT BUT NOT WIRED)**
- **File:** `src/main/java/com/bicbiomecraft/impl/ParameterizedLogBlock.java`
- **Gap:** The 1.15.2 version conditionally applies `.notSolid()` for glass trees: `tree.id().contains("glass") ? Block.Properties.create(...).notSolid() : Block.Properties.create(...)`. The 1.16.5 version always uses `Block.Properties.of(Material.WOOD, MaterialColor.WOOD).strength(2.0F).sound(SoundType.WOOD)` without any `noOcclusion()`. While `ClientProxy.registerRenderLayers()` correctly sets the render type to `RenderType.translucent()`, the block's properties will cause adjacent face culling -- glass logs will appear to eat adjacent block faces.
- **Fix:** Add conditional `noOcclusion()` to the constructor:
  ```java
  public ParameterizedLogBlock(TreeDefinition tree) {
      super(tree.id().contains("glass")
          ? Block.Properties.of(Material.WOOD, MaterialColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion()
          : Block.Properties.of(Material.WOOD, MaterialColor.WOOD).strength(2.0F).sound(SoundType.WOOD));
      this.tree = tree;
  }
  ```

### Everything Else: WORKING

All 30+ other checklist items are present, correctly wired, and have proper 1.16.5 API adaptations. The 1.16.5 branch has the additional complexity of ZoneWorldGenHandler / ZoneSurfaceBuilder / ZoneDecorationFeature (since Biome is final), and this architecture is correctly implemented with proper registration, BiomeLoadingEvent injection, and ConfiguredFeature/ConfiguredSurfaceBuilder registration to WorldGenRegistries.
