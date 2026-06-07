# Forward Port: mc/1.16.5 -> mc/1.18.2

## What was ported

### Data layer (identical copy from 1.16.5, no MC imports)
- `BiomeDefinition.java` -- new fields: hasVines, bigMushroomsPerChunk, treeTypeWeights
- `BiomeDefinitions.java` -- ocelot moved to JUNGLE_CREATURES, grassPerChunk 1->3, spawn list corrections, BTForest 100% birch via treeTypeWeights
- `BiomeType.java` -- added terrainIntensity (9th constructor param, float)
- `ZoneType.java` -- WHITE grassColor 0xEEEEFF->0xBBCCEE

### New impl files
- `EntityEvilMob.java` -- abstract base for hostile mobs (noActionTime acceleration, dark pathfinding)
  - Uses BlockPathTypes (renamed from PathNodeType in 1.17+)
- `CloudBlock.java` -- semi-transparent cloud blocks (3 variants: Cloud, Red Cloud, Pendulum Cloud)
  - stepOn() has BlockState parameter (1.17+ change)
- `BicPlantBlock.java` -- decorative plants (4 variants: yamariki, hamuraika, sajamila, reyuki)
- `BicMossBlock.java` -- shade-seeking moss (2 variants)
- `ParameterizedHugeSaplingBlock.java` -- huge sapling blocks for all tree families
  - Uses BonemealableBlock interface (renamed from IGrowable in 1.17+)

### Modified impl files
- `EntityTungMonster.java` -- extends EntityEvilMob instead of Monster
- `EntityTungSoulEater.java` -- extends EntityEvilMob instead of Monster
- `BicTerrainNoise.java` -- rewritten: 3-octave noise, 7 tiers, intensity param
- `ZoneStorage.java` -- neighbor consensus (simplified: no BiomeSource dependency), deferred dirty, cached singleton
  - Removed BiomeSource.getNoiseBiome() calls (requires Climate.Sampler on 1.18.2)
  - Neighbor lookup checks stored zone entries only
- `ClientProxy.java` -- cloud block render layers (translucent), plant/moss/huge sapling layers (cutout)
- `BicBiomeCraft.java` -- WorldEvent.Load/Unload for ZoneStorage caching, tinted model loader registration
- `ModBlocks.java` -- cloud, plant, moss, huge sapling block registration
- `ModItems.java` -- cloud block items, huge sapling items

### Resources
- 10 huge sapling blockstate JSONs
- 3 cloud blockstate JSONs
- `en_us.json` updated with cloud, plant, moss, huge sapling lang entries

## TERRAIN COREMOD -- NOT PRESENT

The terrain coremod (coremods.json, terrain_noise_transformer.js, TerrainNoiseHook.java) is
deliberately NOT included on 1.18.2. This is the "world generation cliff":

- 1.16.5 and earlier: terrain shape driven by Biome.getDepth() / Biome.getScale()
  - Coremod patches NoiseChunkGenerator.fillNoiseColumn to redirect these calls
- 1.18.2 and later: terrain shape driven by NoiseRouter and DensityFunction objects
  - getDepth()/getScale() do not exist in the terrain pipeline
  - The JS coremod approach CANNOT work

BicTerrainNoise.java is RETAINED for:
- SubBiomeOverlay F3 debug display
- Future custom DensityFunction implementation (long-term correct solution)

The terrain will use static depth/scale values from biome registration, without
per-position variation. This is the safest approach for 1.18.2.

## API differences (1.16.5 -> 1.18.2)

| 1.16.5 API | 1.18.2 API | Files affected |
|------------|------------|----------------|
| `MonsterEntity` | `Monster` | EntityEvilMob |
| `PathNodeType` | `BlockPathTypes` | EntityEvilMob |
| `IWorldReader` | `LevelReader` | EntityEvilMob, BicMossBlock |
| `Block.Properties.create()` | `BlockBehaviour.Properties.of()` | CloudBlock, BicPlantBlock, BicMossBlock, ParameterizedHugeSaplingBlock |
| `IBlockReader` | `BlockGetter` | CloudBlock, BicPlantBlock, BicMossBlock |
| `ISelectionContext` | `CollisionContext` | BicPlantBlock, BicMossBlock |
| `VoxelShapes` | `VoxelShape` | BicPlantBlock, BicMossBlock |
| `IGrowable` | `BonemealableBlock` | ParameterizedHugeSaplingBlock |
| `StateContainer` | `StateDefinition` | ParameterizedHugeSaplingBlock |
| `onEntityWalk(World,BlockPos,Entity)` | `stepOn(Level,BlockPos,BlockState,Entity)` | CloudBlock |
| `WorldSavedData` | `SavedData` | ZoneStorage |
| `BiomeProvider` | `BiomeSource` | ZoneStorage (removed dependency) |
| `BiomeProvider.getNoiseBiome(x,0,z)` | `BiomeSource.getNoiseBiome(x,y,z,sampler)` | ZoneStorage (not used, requires Climate.Sampler) |
| `RenderTypeLookup.setRenderLayer()` | `ItemBlockRenderTypes.setRenderLayer()` | ClientProxy |
| `RenderingRegistry.registerEntityRenderingHandler()` | `EntityRenderers.register()` | ClientProxy (already migrated) |
| `GlobalEntityTypeAttributes.put()` | `EntityAttributeCreationEvent` | ModEntities (already migrated) |
| `net.minecraft.world.server.ServerWorld` | `net.minecraft.server.level.ServerLevel` | BicBiomeCraft, ZoneStorage |
| `net.minecraftforge.event.world.WorldEvent` | same | BicBiomeCraft |

## Build/launch status

- **Build**: NOT VERIFIED (sandbox restrictions prevented Gradle execution)
- **Launch**: NOT VERIFIED

The user should run `cd ~/BicBiomeCraft-1.18.2-dev && ./build-dev.sh build` to verify.
If daemon fork fails, use `./run-gradle.sh build` instead.
