# Forward Port: mc/1.18.2 -> mc/1.19.4

## What was ported

### Data layer (identical copy from 1.18.2, no MC imports)
- `BiomeDefinition.java` -- new fields: hasVines, bigMushroomsPerChunk, treeTypeWeights
- `BiomeDefinitions.java` -- ocelot moved to JUNGLE_CREATURES, grassPerChunk 1->3, spawn list corrections, BTForest 100% birch via treeTypeWeights
- `BiomeType.java` -- added terrainIntensity (9th constructor param, float)
- `ZoneType.java` -- WHITE grassColor 0xEEEEFF->0xBBCCEE

### New impl files
- `EntityEvilMob.java` -- abstract base for hostile mobs (noActionTime acceleration, dark pathfinding)
  - Uses BlockPathTypes (same as 1.18.2)
  - Uses getBrightness() or level().getMaxLocalRawBrightness() for light detection
- `CloudBlock.java` -- semi-transparent cloud blocks (3 variants: Cloud, Red Cloud, Pendulum Cloud)
  - Material removed -> BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
  - stepOn() with BlockState parameter (same as 1.18.2)
- `BicPlantBlock.java` -- decorative plants (4 variants: yamariki, hamuraika, sajamila, reyuki)
  - Material removed -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
- `BicMossBlock.java` -- shade-seeking moss (2 variants)
  - Material removed -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
  - randomTick uses RandomSource (not java.util.Random)
- `ParameterizedHugeSaplingBlock.java` -- huge sapling blocks for all tree families
  - Material removed -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
  - BonemealableBlock: isValidBonemealTarget takes LevelReader (same as existing ParameterizedSaplingBlock)
  - randomTick/performBonemeal use RandomSource (wraps in new Random for tree generator)

### Modified impl files
- `EntityTungMonster.java` -- extends EntityEvilMob instead of Monster
- `EntityTungSoulEater.java` -- extends EntityEvilMob instead of Monster
- `BicTerrainNoise.java` -- rewritten: 3-octave noise, 7 tiers, intensity param
- `ZoneStorage.java` -- neighbor consensus (simplified: no BiomeSource dependency), deferred dirty, cached singleton
  - initServerInstance/clearServerInstance for LevelEvent.Load/Unload caching
- `ClientProxy.java` -- cloud block render layers (translucent), plant/moss/huge sapling layers (cutout)
- `BicBiomeCraft.java` -- LevelEvent.Load/Unload for ZoneStorage caching
- `ModBlocks.java` -- cloud, plant, moss, huge sapling block registration via RegisterEvent
- `ModItems.java` -- cloud block items, huge sapling items via RegisterEvent
- `RegistrationHandler.java` -- new block arrays added to creative tabs

### Resources
- 10 huge sapling blockstate JSONs
- 3 cloud blockstate JSONs
- `en_us.json` updated with cloud, plant, moss, huge sapling lang entries

## API differences (1.18.2 -> 1.19.4)

| 1.18.2 API | 1.19.4 API | Files affected |
|------------|------------|----------------|
| `Material.WOOL` / `Material.PLANT` | `BlockBehaviour.Properties.of().mapColor(MapColor.X)` | CloudBlock, BicPlantBlock, BicMossBlock, ParameterizedHugeSaplingBlock |
| `java.util.Random` (in randomTick) | `net.minecraft.util.RandomSource` | BicMossBlock, ParameterizedHugeSaplingBlock |
| `this.level` (Entity field) | `this.level()` (method call) | EntityEvilMob (already migrated in existing 1.19.4) |
| `WorldEvent.Load/Unload` | `LevelEvent.Load/Unload` | BicBiomeCraft |
| `event.getWorld()` | `event.getLevel()` | BicBiomeCraft |
| `DamageSource.isFire()` | `source.is(DamageTypeTags.IS_FIRE)` | EntityTungSoulEater (already migrated) |
| `RegistryEvent.Register<T>` | `RegisterEvent` | ModBlocks, ModItems (already migrated) |
| `IForgeRegistry<T>` | `RegisterEvent.RegisterHelper<T>` | ModBlocks, ModItems (already migrated) |
| `ColorHandlerEvent` | `RegisterColorHandlersEvent` | RegistrationHandler (already migrated) |
| `FMLJavaModLoadingContext.get()` | constructor param pattern | BicBiomeCraft (already migrated) |
| `Entity.getBrightness()` | direct level brightness query | EntityEvilMob |
| `BlockGetter` in isValidBonemealTarget | `LevelReader` | ParameterizedHugeSaplingBlock |

## TERRAIN COREMOD -- NOT PRESENT

Same as 1.18.2: The terrain coremod is deliberately NOT included. NoiseRouter-based
terrain on 1.18+ replaces the old depth/scale JS coremod approach.
BicTerrainNoise.java retained for SubBiomeOverlay F3 display and future
custom DensityFunction implementation.

## Build/launch status

- **Build**: NOT VERIFIED (sandbox restrictions prevented Gradle daemon from starting)
- **Launch**: NOT VERIFIED

The user should run `cd ~/BicBiomeCraft-1.19.4-dev && ./build-dev.sh build` to verify.
