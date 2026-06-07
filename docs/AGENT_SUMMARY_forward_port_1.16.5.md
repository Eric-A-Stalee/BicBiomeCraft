# Forward Port: mc/1.15.2 -> mc/1.16.5

## What was ported

### Data layer (identical copy from 1.15.2, no MC imports)
- `BiomeDefinition.java` -- new fields: hasVines, bigMushroomsPerChunk, treeTypeWeights
- `BiomeDefinitions.java` -- ocelot moved from JUNGLE_MONSTERS to JUNGLE_CREATURES, grassPerChunk 1->3
- `BiomeType.java` -- added terrainIntensity (9th constructor param, float)
- `ZoneType.java` -- WHITE grassColor 0xEEEEFF->0xBBCCEE

### New impl files
- `EntityEvilMob.java` -- abstract base for hostile mobs (noActionTime acceleration, dark pathfinding)
- `TerrainNoiseHook.java` -- static hook for coremod (ThreadLocal state, hookGetDepth/hookGetScale)
  - Uses ParameterizedBiome.getByBiome() lookup since Biome is final in 1.16.5
- `CloudBlock.java` -- semi-transparent cloud blocks (3 variants)
- `BicPlantBlock.java` -- decorative plants (4 variants)
- `BicMossBlock.java` -- shade-seeking moss (2 variants)
- `ParameterizedHugeSaplingBlock.java` -- huge sapling blocks for all tree families

### Modified impl files
- `EntityTungMonster.java` -- extends EntityEvilMob instead of MonsterEntity
- `EntityTungSoulEater.java` -- extends EntityEvilMob, LookAt goals, face-target logic
- `BicTerrainNoise.java` -- rewritten: 3-octave noise, 7 tiers, intensity param
- `ZoneStorage.java` -- neighbor consensus (replaces flood-fill), BiomeProvider caching, deferred dirty, cached singleton
- `ClientProxy.java` -- cloud block render layers (translucent), plant/moss/huge sapling layers
- `BicBiomeCraft.java` -- WorldEvent.Load/Unload handlers for ZoneStorage caching
- `ModBlocks.java` -- cloud, plant, moss, huge sapling block registration
- `ModItems.java` -- cloud block items, huge sapling items

### Terrain coremod
- `META-INF/coremods.json` -- registers terrain_noise_transformer.js
- `META-INF/terrain_noise_transformer.js` -- patches NoiseChunkGenerator.fillNoiseColumn (SRG: func_222548_a)

### Resources
- 10 huge sapling blockstate JSONs
- 3 cloud blockstate JSONs
- `en_us.json` updated with cloud, plant, moss, huge sapling lang entries

## API differences requiring adaptation (1.15.2 -> 1.16.5)

| 1.15.2 API | 1.16.5 API | Files affected |
|------------|------------|----------------|
| `Biome` extensible | `Biome` is final | TerrainNoiseHook uses `getByBiome()` lookup |
| `Block.Properties.create()` | `AbstractBlock.Properties.of()` | CloudBlock, BicPlantBlock, BicMossBlock, ParameterizedHugeSaplingBlock |
| `hardnessAndResistance()` | `strength()` | CloudBlock, BicPlantBlock, BicMossBlock |
| `doesNotBlockMovement()` | `noCollission()` | BicPlantBlock, BicMossBlock, ParameterizedHugeSaplingBlock |
| `tickRandomly()` | `randomTicks()` | BicMossBlock, ParameterizedHugeSaplingBlock |
| `makeCuboidShape()` | `box()` | BicPlantBlock, BicMossBlock |
| `SoundType.CLOTH` | `SoundType.WOOL` | CloudBlock |
| `SoundType.PLANT` | `SoundType.GRASS` | BicPlantBlock, BicMossBlock, ParameterizedHugeSaplingBlock |
| `Material.PLANTS` | `Material.PLANT` | BicPlantBlock, BicMossBlock, ParameterizedHugeSaplingBlock |
| `stateContainer` | `stateDefinition` | ParameterizedHugeSaplingBlock |
| `setDefaultState()` | `registerDefaultState()` | ParameterizedHugeSaplingBlock |
| `fillStateContainer()` | `createBlockStateDefinition()` | ParameterizedHugeSaplingBlock |
| `getBaseState()` | `any()` | ParameterizedHugeSaplingBlock |
| `onEntityWalk()` | `stepOn()` | CloudBlock |
| `getMotion()` | `getDeltaMovement()` | CloudBlock |
| `setMotion()` | `setDeltaMovement()` | CloudBlock |
| `isValidGround()` | `mayPlaceOn()` | BicPlantBlock |
| `isValidPosition()` | `canSurvive()` | BicMossBlock |
| `getOpacity()` | `getLightBlock()` | CloudBlock |
| `canGrow()` | `isValidBonemealTarget()` | ParameterizedHugeSaplingBlock |
| `canUseBonemeal()` | `isBonemealSuccess()` | ParameterizedHugeSaplingBlock |
| `grow()` | `performBonemeal()` | ParameterizedHugeSaplingBlock |
| `idleTime` | `noActionTime` | EntityEvilMob |
| `setPathPriority()` | `setPathfindingMalus()` | EntityEvilMob |
| `getBlockPathWeight()` | `getWalkTargetValue()` | EntityEvilMob |
| `getLight()` | `getMaxLocalRawBrightness()` | EntityEvilMob |
| `getSavedData()` | `getDataStorage()` | ZoneStorage |
| `isRemote` | `isClientSide` | ZoneStorage |
| `write()` | `save()` | ZoneStorage |
| `read()` | `load()` | ZoneStorage |
| `markDirty()` | `setDirty()` | ZoneStorage |
| `getChunkProvider()` | `getChunkSource()` | ZoneStorage |
| `getBiomeProvider()` | `getBiomeSource()` | ZoneStorage |
| `OverworldChunkGenerator` | `NoiseChunkGenerator` | terrain coremod |
| `ChunkGenerator.seed` (`field_222541_b`) | `NoiseChunkGenerator.seed` (`field_236084_w_`) | terrain coremod |
| `getBiomeNoiseColumn` (`func_222549_a`, `(II)[D`) | `fillNoiseColumn` (`func_222548_a`, `([DII)V`) | terrain coremod |
| `ItemGroup.BUILDING_BLOCKS` | `ItemGroup.TAB_BUILDING_BLOCKS` | ModBlocks |

## Terrain coremod target in 1.16.5

- **Target class**: `net.minecraft.world.gen.NoiseChunkGenerator` (1.16 merged OverworldChunkGenerator into this)
- **Target method**: `func_222548_a([DII)V` (MCP: `fillNoiseColumn`)
- **Seed field**: `field_236084_w_` in NoiseChunkGenerator (moved from ChunkGenerator)
- **getDepth SRG**: `func_185355_j` (same as 1.14.4/1.15.2)
- **getScale SRG**: `func_185360_m` (same as 1.14.4/1.15.2)
- **Verified**: 2 getDepth + 1 getScale calls redirected (1.16.5 has one fewer getDepth call than 1.15.2)

## Build/launch status

- **Build**: SUCCESS (0 errors)
- **Launch**: Reached main menu. Sound engine started, texture atlases created.
- **Coremod**: Loaded and applied successfully. Log confirms 2+1 call redirections.
- **Render layers**: 31 leaves, 31 saplings, 3 clouds, 4 plants, 2 moss, 6 huge saplings
- **Benign warnings**: "zombie_pigman" not found (renamed to zombified_piglin in 1.16), missing sapling blockstate files (pre-existing)
