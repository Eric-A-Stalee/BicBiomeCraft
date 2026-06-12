# Agent Summary: Fix Three Issues on mc/1.18.2

## Issue 1: "setBlock in a far chunk" errors -- FIXED

**Root cause**: ZoneDecorationFeature used `chunkX + random.nextInt(16) + 8` (and `+ 10` for moss/clouds) for block placement positions, extending 8-10 blocks beyond the chunk boundary into neighboring chunks. On 1.18.2's multi-threaded worldgen, this triggers "setBlock in a far chunk" errors.

**Fix**: Removed ALL `+ 8` and `+ 10` offsets from placement position calculations across the entire file -- trees, flowers, grass, dead bushes, reeds, water lilies, mushrooms, cacti, plants, moss, vines, fire, crystal, mushroom zone, clouds, entity spawning.

**Preserved**: All `chunkX + 8` usages for zone center lookups (biome sampling, zone resolution) -- these correctly sample the center of the chunk and do not place blocks.

**Bonus**: Replaced `System.err.println` with Log4j LOGGER for tree gen failure logging.

**File**: `src/main/java/com/bicbiomecraft/impl/ZoneDecorationFeature.java`

## Issue 2: Plant/moss items not registered -- FIXED

**Root cause**: `ModItems.registerBlockItems()` iterated over `oreBlocks, logBlocks, leafBlocks, saplingBlocks, hugeSaplingBlocks, cloudBlocks` but did NOT include `plantBlocks` or `mossBlocks`. The blocks existed but had no corresponding BlockItems, so loot tables referencing `bicbiomecraft:moss2`, `bicbiomecraft:sajamila`, etc. failed.

**Fix**: Added `ModBlocks.plantBlocks` and `ModBlocks.mossBlocks` to the `arrays` list in `ModItems.registerBlockItems()`.

**File**: `src/main/java/com/bicbiomecraft/impl/ModItems.java`

## Issue 3: F3 sub-biome overlay not showing zone info -- FIXED

**Root cause**: `SubBiomeOverlay` used `ParameterizedBiome.getByBiome(biome)` which fails on 1.18.2 because the Biome instances from `world.getBiome().value()` may differ from the instances stored during registration. The class needed the `getByKey()` fallback pattern used elsewhere (ZoneSurfaceFeature.lookupPB).

**Fix**: 
- Changed to use `Holder<Biome>` from `world.getBiome()` 
- Added `getByKey()` fallback via `holder.unwrapKey()` (same pattern as ZoneSurfaceFeature.lookupPB)
- Used `ZoneStorage.getCachedWorldSeed()` for terrain noise display instead of hardcoded `0L`

**File**: `src/main/java/com/bicbiomecraft/impl/SubBiomeOverlay.java`

## Build Status

BUILD SUCCESSFUL -- 12 warnings (all pre-existing deprecation warnings), zero errors.
