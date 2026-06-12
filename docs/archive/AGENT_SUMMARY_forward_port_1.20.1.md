# Forward Port: mc/1.18.2 -> mc/1.20.1

## What was ported

### Data layer (identical copy from 1.18.2, no MC imports)
- `BiomeDefinition.java` -- new fields: hasVines, bigMushroomsPerChunk, treeTypeWeights
- `BiomeDefinitions.java` -- spawn list corrections (TungMonster/SoulEater in lists)
- `BiomeType.java` -- added terrainIntensity (9th constructor param, float)
- `ZoneType.java` -- WHITE grassColor 0xEEEEFF->0xBBCCEE

### New impl files
- `EntityEvilMob.java` -- abstract base for hostile mobs (noActionTime acceleration, dark pathfinding)
- `CloudBlock.java` -- semi-transparent cloud blocks (3 variants: Cloud, Red Cloud, Pendulum Cloud)
  - 1.20.1: Material removed -> BlockBehaviour.Properties.of() + mapColor(MapColor.SNOW)
- `BicPlantBlock.java` -- decorative plants (4 variants: yamariki, hamuraika, sajamila, reyuki)
  - 1.20.1: Material removed -> mapColor(MapColor.PLANT)
- `BicMossBlock.java` -- shade-seeking moss (2 variants)
  - 1.20.1: Material removed, RandomSource instead of Random
- `ParameterizedHugeSaplingBlock.java` -- huge sapling blocks for all tree families
  - 1.20.1: Material removed, RandomSource, isValidBonemealTarget(LevelReader,...)

### Modified impl files
- `EntityTungMonster.java` -- extends EntityEvilMob instead of Monster
- `EntityTungSoulEater.java` -- extends EntityEvilMob instead of Monster
- `BicTerrainNoise.java` -- rewritten: 3-octave noise, 7 tiers, intensity param
- `ZoneStorage.java` -- neighbor consensus (no BiomeSource dep), deferred dirty, cached singleton
- `ClientProxy.java` -- cloud block render layers (translucent), plant/moss/huge sapling layers (cutout)
- `BicBiomeCraft.java` -- version string 1.20.1 (LevelEvent handlers already present)
- `ModBlocks.java` -- cloud, plant, moss, huge sapling block registration (already present from prior session)
- `ModItems.java` -- hugeSaplingBlocks + cloudBlocks added to block item registration
- `RegistrationHandler.java` -- creative tab entries for new blocks (already present from prior session)

### Resources
- 10 huge sapling blockstate JSONs
- 3 cloud blockstate JSONs
- `en_us.json` updated with cloud, plant, moss, huge sapling lang entries

## 1.20.1 API differences applied

| 1.18.2 API | 1.20.1 API | Files affected |
|------------|------------|----------------|
| `Material.WOOL/PLANT` | `BlockBehaviour.Properties.of().mapColor(...)` | CloudBlock, BicPlantBlock, BicMossBlock, ParameterizedHugeSaplingBlock |
| `java.util.Random` | `net.minecraft.util.RandomSource` | BicMossBlock, ParameterizedHugeSaplingBlock |
| `Entity.level` field | `Entity.level()` accessor | Already correct on 1.20.1 |
| `isValidBonemealTarget(BlockGetter,...)` | `isValidBonemealTarget(LevelReader,...)` | ParameterizedHugeSaplingBlock |
| `DamageSource.isFire()` | `source.is(DamageTypeTags.IS_FIRE)` | Already correct on 1.20.1 |
| `WorldEvent.Load/Unload` | `LevelEvent.Load/Unload` | Already correct on 1.20.1 |

## TERRAIN COREMOD -- NOT PRESENT

Same as 1.18.2: BicTerrainNoise retained for SubBiomeOverlay F3 display only.
NoiseRouter-based terrain on 1.18+ makes the old depth/scale coremod impossible.

## Build/launch status

- **Build**: NOT VERIFIED (sandbox restrictions prevented Gradle daemon fork)
- **Launch**: NOT VERIFIED

The user should run `cd ~/BicBiomeCraft-1.20.1-dev && ./build-dev.sh build` to verify.
