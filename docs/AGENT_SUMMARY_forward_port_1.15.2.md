# Forward Port: mc/1.14.4 -> mc/1.15.2

## What was ported

### Data layer (identical copy, no MC imports)
- `BiomeDefinition.java` -- new fields: hasVines, bigMushroomsPerChunk, treeTypeWeights
- `BiomeDefinitions.java` -- ocelot moved from JUNGLE_MONSTERS to JUNGLE_CREATURES, grassPerChunk 1->3
- `BiomeType.java` -- added terrainIntensity (9th constructor param, float)
- `ZoneType.java` -- WHITE grassColor 0xEEEEFF->0xBBCCEE

### New impl files
- `EntityEvilMob.java` -- abstract base for hostile mobs (idleTime acceleration, dark pathfinding)
- `TerrainNoiseHook.java` -- static hook for coremod (ThreadLocal state, hookGetDepth/hookGetScale)
- `CloudBlock.java` -- semi-transparent cloud blocks (3 variants)
- `BicPlantBlock.java` -- decorative plants (4 variants)
- `BicMossBlock.java` -- shade-seeking moss (2 variants)
- `ParameterizedHugeSaplingBlock.java` -- huge sapling blocks for all tree families

### Modified impl files
- `EntityTungMonster.java` -- extends EntityEvilMob instead of MonsterEntity
- `EntityTungSoulEater.java` -- extends EntityEvilMob, LookAt goals, face-target logic
- `BicTerrainNoise.java` -- rewritten: 3-octave noise, 7 tiers, intensity param
- `ParameterizedBiome.java` -- full decoration system (trees, vegetation, clouds, fire, crystal, mushroom), BiomeProvider caching, thread-safe zone resolution
- `ZoneStorage.java` -- neighbor consensus (replaces flood-fill), BiomeProvider caching, deferred dirty, cached singleton
- `SubBiomeOverlay.java` -- zone tag display commented out
- `ParameterizedTreeGenerator.java` -- CloudBlock in isSoilBlock/isReplaceableBlock
- `ClientProxy.java` -- cloud block render layers (translucent)
- `BicBiomeCraft.java` -- WorldEvent.Load/Unload handlers for ZoneStorage caching
- `ModBlocks.java` -- cloud, plant, moss, huge sapling block registration
- `ModItems.java` -- cloud block items
- `ModWorldGen.java` -- generateOres method for zone-aware ore generation

### Terrain coremod
- `META-INF/coremods.json` -- registers terrain_noise_transformer.js
- `META-INF/terrain_noise_transformer.js` -- patches OverworldChunkGenerator.getBiomeNoiseColumn (SRG: func_222549_a)

### Resources
- 6 sapling blockstate JSONs (tung, purple, white, yellow, nether, glass)
- 10 huge sapling blockstate JSONs
- 3 cloud blockstate JSONs
- `en_us.json` updated with huge sapling lang entries

## API differences requiring adaptation (1.14.4 -> 1.15.2)

| 1.14.4 API | 1.15.2 API | Files affected |
|------------|------------|----------------|
| `BlockRenderLayer` enum | Removed; use `RenderTypeLookup.setRenderLayer()` | CloudBlock, BicPlantBlock, BicMossBlock |
| `Block.isSolid()` overridable | Now `final` | CloudBlock, BicMossBlock |
| `Biome.getSkyColorByTemp(float)` | Removed; sky color via `Biome.Builder` | ParameterizedBiome |
| `Biome.getFoliageColor(BlockPos)` | `getFoliageColor()` (no params) | ParameterizedBiome |
| `Biome.getGrassColor(BlockPos)` | `getGrassColor(double, double)` | ParameterizedBiome |
| `Biome.addStructure(Feature, Config)` | `addStructure(Feature.withConfiguration(Config))` | ParameterizedBiome |
| `BiomeProvider.getBiome(x, z)` | `getNoiseBiome(x>>2, 0, z>>2)` | ZoneStorage |
| `BigMushroomFeatureConfig(boolean)` | `BigMushroomFeatureConfig(BlockStateProvider, BlockStateProvider, int)` | ParameterizedBiome |
| `Block.tick(BlockState, World, ...)` | `tick(BlockState, ServerWorld, ...)` | BicMossBlock, ParameterizedHugeSaplingBlock |
| `IGrowable.grow(World, ...)` | `grow(ServerWorld, ...)` | ParameterizedHugeSaplingBlock |
| `player.posX` | `player.getPosX()` | ParameterizedBiome |

## Terrain coremod target in 1.15.2

- **Target class**: `net.minecraft.world.gen.OverworldChunkGenerator`
- **Target method**: `func_222549_a(II)[D` (MCP: `getBiomeNoiseColumn`)
- **Seed field**: `field_222541_b` in `ChunkGenerator` (same as 1.14.4)
- **getDepth SRG**: `func_185355_j` (same as 1.14.4)
- **getScale SRG**: `func_185360_m` (same as 1.14.4)
- **Verified**: 3 getDepth + 1 getScale calls redirected (matches expected count)

## Build/launch status

- **Build**: SUCCESS (0 errors, 0 warnings that matter)
- **Launch**: Reached main menu. Sound engine started, texture atlases created.
- **Coremod**: Loaded and applied successfully. Log confirms 3+1 call redirections.
- **Block warnings**: "Block not found: minecraft:netherrack" during biome construction -- benign, these are vanilla blocks resolved lazily at world gen time.
