# Migration: Forge 1.9.4 to 1.10.2

## Overview

Step 3 of the 5-step incremental migration from 1.7.10 to 1.12.2.
Forge version: 1.9.4-12.17.0.2317 -> 1.10.2-12.18.3.2511
ForgeGradle: 2.2-SNAPSHOT (same)
MCP mappings: snapshot_20160518 -> snapshot_20161111
JDK: 8 (same)

## Workspace

- 1.10.2 dev workspace: `~/BicBiomeCraft-1.10.2-dev/`

## Changes by Category

### 1. World.getBiomeGenForCoords() -> World.getBiome() (6 files)

MCP mapping rename. The method `World.getBiomeGenForCoords(BlockPos)` was remapped
to `World.getBiome(BlockPos)` in snapshot_20161111.

**Files affected:**
- BicChunkProvider.java (2 occurrences)
- BicScatteredFeature.java (1)
- ModWorldGen.java (1)
- SubBiomeOverlay.java (1)
- SubBiomeSpawnHandler.java (2)
- ZoneStorage.java (1)

### 2. BiomeProvider.loadBlockGeneratorData() -> BiomeProvider.getBiomes() (1 file)

MCP mapping rename. `BiomeProvider.loadBlockGeneratorData()` was remapped to
`BiomeProvider.getBiomes()` in snapshot_20161111.

**Files affected:**
- BicChunkProvider.java (1 occurrence)

## Summary

This was the smallest migration step. Only 2 MCP mapping renames were required,
affecting 6 files with a total of 9 line changes. No Forge API changes, no
structural changes, no new deprecations.

**Note:** Many names that will eventually change (worldObj->world, theWorld->world,
thePlayer->player, sqrt_double->sqrt, floor_double->floor, spawnEntityInWorld->
spawnEntity, etc.) have NOT yet changed in snapshot_20161111. These will change
in the 1.10.2->1.12.2 step (Step 5) which uses a later MCP snapshot.

## Known TODOs (Carried Forward)

1. **JSON model files** still need to be created for all blocks and items.
2. **Vanilla biome weight rebalancing** still disabled.
3. **Block color registration** via `IBlockColor`/`BlockColors` not yet implemented
   (ParameterizedLogBlock/ParameterizedLeafBlock have `getTintColor()` helpers ready).
4. **Scattered feature biome list** reflection may need updating (field name changed).
5. **Particle type mapping** for definition.particleType() still uses SMOKE_NORMAL fallback.

## Files Modified

6 files in `src/main/java/com/bicbiomecraft/impl/v1_7_10/`:
- BicChunkProvider.java
- BicScatteredFeature.java
- ModWorldGen.java
- SubBiomeOverlay.java
- SubBiomeSpawnHandler.java
- ZoneStorage.java

The `data/`, `api/`, `color/`, and `behavior/` packages were NOT modified (MC-independent).
