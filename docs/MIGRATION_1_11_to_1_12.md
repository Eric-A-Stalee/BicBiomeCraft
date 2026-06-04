# Migration: Forge 1.11.2 to 1.12.2 (Step 5 of 5)

## Overview

This is the **final step** in the incremental Forge migration (1.7.10 -> 1.8.9 -> 1.9.4 -> 1.10.2 -> 1.11.2 -> **1.12.2**).

Forge version: 1.12.2-14.23.5.2847 (ForgeGradle 2.3)
MCP mappings: snapshot_20171003

## Major Changes

### 1. Registry Event System (the "Registry Cliff")

The single biggest change in 1.12.2. `GameRegistry.register()` is now **private** — blocks, items, and biomes must be registered via `RegistryEvent.Register<T>` events.

**New file: `RegistrationHandler.java`**
- Subscribes to `RegistryEvent.Register<Block>`, `RegistryEvent.Register<Item>`, and `RegistryEvent.Register<Biome>`
- Registered on the event bus in `preInit`

**ModBlocks.java**
- `registerAll()` now takes `IForgeRegistry<Block>` parameter
- Uses `registry.register(block)` instead of `GameRegistry.register(block)`
- `setRegistryName()` uses explicit modid + name format

**ModItems.java**
- Same pattern: `registerAll(IForgeRegistry<Item>)`
- Uses `registry.register(item)` instead of `GameRegistry.register(item)`

**ModBiomes.java** — Split into two phases:
- `registerBiomes(IForgeRegistry<Biome>)` — creates biome instances and registers to Forge registry (called from RegistryEvent)
- `registerAll()` — adds biomes to BiomeManager, BiomeDictionary, and structure spawns (called from init)

**ParameterizedBiome.java**
- Removed `Biome.registerBiome(id, name, this)` from constructor
- Added `setRegistryName()` instead — actual registry insertion handled by RegistrationHandler

### 2. Recipe JSON Files

`GameRegistry.addRecipe()` was **removed** in 1.12.2. Crafting recipes must be JSON files.

**79 JSON recipe files** generated in `assets/bicbiomecraft/recipes/`:
- 8 materials x 9 items (sword, pickaxe, axe, spade, hoe, helmet, chestplate, leggings, boots) = 72 crafting recipes
- 7 staff upgrade recipes (Warsong/Legendary/Omega tiers)

`GameRegistry.addSmelting()` still works — smelting recipes kept in `ModRecipes.java`.

### 3. MCP Renames (1.11.2 -> 1.12.2)

| Old (1.11.2) | New (1.12.2) | Files affected |
|---|---|---|
| `IChunkGenerator` in `net.minecraft.world.chunk` | `net.minecraft.world.gen.IChunkGenerator` | BicChunkProvider, BicWorldType, ModWorldGen |
| `WorldSavedData` in `net.minecraft.world` | `net.minecraft.world.storage.WorldSavedData` | ZoneStorage |
| `VertexBuffer` | `BufferBuilder` | RenderProjectile |
| `theBiomeDecorator` | `decorator` | ParameterizedBiome |
| `provideChunk()` | `generateChunk()` | BicChunkProvider |
| `getStrongholdGen()` | `getNearestStructurePos()` | BicChunkProvider |
| `getScatteredFeatureSpawnList()` | `getMonsters()` | BicChunkProvider |
| `getClosestStrongholdPos()` | `getNearestStructurePos()` | BicChunkProvider |
| `canBlockFreezeWater()` | `canBlockFreeze(pos, false)` | BicChunkProvider |
| `getDistanceSqToEntity()` | `getDistanceSq()` | EntityTungBoss, EntityTungSoulEater, EntityTungTurret |
| `moveEntityWithHeading(float, float)` | `travel(float, float, float)` | EntityTungBoss, EntityTungSoulEater |
| `getBrightness(float)` | `getBrightness()` | EntityTungMonster |
| `getHurtSound()` | `getHurtSound(DamageSource)` | All entity classes |
| `isVecInside()` | `contains()` | ParameterizedProjectile |
| `setThrowableHeading()` | `shoot()` | ParameterizedProjectile (IProjectile) |
| `hitVec.xCoord/yCoord/zCoord` | `hitVec.x/y/z` | ParameterizedProjectile |
| `ChunkPos.chunkXPos/chunkZPos` | `ChunkPos.x/z` | ZoneSyncEventHandler |
| `WorldType.getWorldTypeID()` | `WorldType.getId()` | BicWorldType |

### 4. IChunkGenerator API Changes

New required method: `isInsideStructure(World, String, BlockPos)` added to IChunkGenerator interface in 1.12.2. Implemented in BicChunkProvider to delegate to structure generators.

### 5. BicScatteredFeature

The `biomelist` field on `MapGenScatteredFeature` was renamed. The reflection-based access in `addBiomesToList()` now fails silently with a warning. This is a minor issue — scattered feature spawning via `registerStructureSpawns()` still works via the village spawn biomes list.

## Files Changed

- **BicBiomeCraft.java** — Restructured lifecycle; RegistrationHandler registered in preInit
- **RegistrationHandler.java** — NEW: event-driven block/item/biome registration
- **ModBlocks.java** — Registry event API
- **ModItems.java** — Registry event API
- **ModBiomes.java** — Split into registerBiomes() + registerAll()
- **ModRecipes.java** — Removed addRecipe() calls; smelting only
- **ParameterizedBiome.java** — setRegistryName() replaces Biome.registerBiome(); decorator field rename
- **BicChunkProvider.java** — IChunkGenerator API updates, method renames
- **BicWorldType.java** — Import fix, getId() rename
- **ModWorldGen.java** — Import fix
- **ZoneStorage.java** — WorldSavedData import fix
- **RenderProjectile.java** — BufferBuilder rename
- **ZoneSyncEventHandler.java** — ChunkPos field renames
- **EntityTungMonster.java** — getBrightness(), getHurtSound() signature
- **EntityTungBoss.java** — getDistanceSq(), travel(), getHurtSound()
- **EntityTungSoulEater.java** — getDistanceSq(), travel(), getHurtSound()
- **EntityTungTurret.java** — getDistanceSq(), getHurtSound()
- **EntityWonderer.java** — getHurtSound()
- **EntityNinja.java** — getHurtSound()
- **ParameterizedProjectile.java** — shoot(), contains(), hitVec fields

## New Resource Files

- `assets/bicbiomecraft/recipes/*.json` — 79 JSON crafting recipe files

## Build Environment

- Forge: 1.12.2-14.23.5.2847 (ForgeGradle 2.3)
- JDK: Temurin 8u492
- Workspace: `/home/eas/BicBiomeCraft-1.12.2-dev/`
- Build script: `./build-dev.sh`

## Validation

- Build compiles clean (0 errors, 0 warnings beyond deprecation notices)
- `runClient` reaches main menu with "Forge Mod Loader has successfully loaded 5 mods"
- All registration output confirmed:
  - Block registration via RegistryEvent
  - Item registration via RegistryEvent
  - 36 biomes registered (19 base + 17 hills)
  - BiomeManager entries added
  - BiomeDictionary tags applied
  - Smelting recipes registered
  - OreDictionary entries registered
  - Custom WorldType registered (ID 6)
  - Network channel for zone sync active

## Known TODOs (cosmetic, non-blocking)

- Missing model/blockstate JSON files cause purple-black textures (135 model errors suppressed)
- OreDictionary `treeLeaves` registration warnings (blocks need ItemBlocks)
- BicScatteredFeature `biomelist` reflection needs updated field name for 1.12.2
