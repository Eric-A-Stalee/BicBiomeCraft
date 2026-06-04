# Migration: Forge 1.10.2 to 1.11.2

## Overview

Step 4 of the 5-step incremental migration from 1.7.10 to 1.12.2.
Forge version: 1.10.2-12.18.3.2511 -> 1.11.2-13.20.1.2588
ForgeGradle: 2.2-SNAPSHOT (same)
MCP mappings: snapshot_20161111 -> snapshot_20161220
JDK: 8 (same)

## Workspace

- 1.11.2 dev workspace: `~/BicBiomeCraft-1.11.2-dev/`

## Changes by Category

### 1. MCP Mapping Renames (snapshot_20161220)

The MCP snapshot_20161220 introduces several field and method renames compared
to snapshot_20161111. These are the primary source of compilation errors.

#### Entity.worldObj -> Entity.world (15 files)

The `worldObj` field on Entity (field_70170_p) was remapped from `worldObj` to
`world`. Also affects the Minecraft client fields: `Minecraft.theWorld` ->
`Minecraft.world` and `Minecraft.thePlayer` -> `Minecraft.player`.

**Files affected:**
- BicChunkProvider.java (private field + all references)
- BicScatteredFeature.java
- EntityTungBoss.java
- EntityTungMonster.java
- EntityTungSoulEater.java
- EntityTungTurret.java
- EntityWonderer.java (no direct worldObj, but included in sweep)
- ParameterizedBiome.java (Minecraft.theWorld -> .world, thePlayer -> .player)
- ParameterizedProjectile.java
- ParameterizedLeafBlock.java
- SubBiomeOverlay.java (mc.theWorld -> mc.world, mc.thePlayer -> mc.player)
- ZoneSyncEventHandler.java (player.worldObj -> player.world)
- ZoneSyncHandler.java (Minecraft.getMinecraft().theWorld -> .world)

#### MathHelper renames (7 files)

- `MathHelper.sqrt_double(double)` -> `MathHelper.sqrt(double)`
- `MathHelper.sqrt_float(float)` -> `MathHelper.sqrt(float)`
- `MathHelper.floor_double(double)` -> `MathHelper.floor(double)`
- `MathHelper.ceiling_double_int(double)` -> `MathHelper.ceil(double)`
- `MathHelper.denormalizeClamp(double,double,double)` -> `MathHelper.clampedLerp(double,double,double)`

**Files affected:**
- BicChunkProvider.java (sqrt_float, denormalizeClamp)
- EntityTungBoss.java (sqrt_double)
- EntityTungSoulEater.java (sqrt_double)
- EntityTungTurret.java (sqrt_double)
- ParameterizedProjectile.java (sqrt_double, ceiling_double_int, floor_double)
- SubBiomeOverlay.java (floor_double)
- SubBiomeSpawnHandler.java (floor_double)

#### Entity.moveEntity -> Entity.move with MoverType (2 files)

`Entity.moveEntity(double, double, double)` was renamed to
`Entity.move(MoverType, double, double, double)` and gained a MoverType
parameter. All callers use `MoverType.SELF`.

**Files affected:**
- EntityTungBoss.java
- EntityTungSoulEater.java

#### World.spawnEntityInWorld -> World.spawnEntity (5 files)

**Files affected:**
- EntityTungBoss.java
- EntityTungSoulEater.java
- EntityTungTurret.java
- ParameterizedProjectile.java
- ParameterizedStaff.java

### 2. GameRegistry.registerBlock / registerItem Removed (2 files)

`GameRegistry.registerBlock(block, name)` and `GameRegistry.registerItem(item, name)`
were removed in 1.11. Replaced with:
```java
block.setRegistryName(name);
GameRegistry.register(block);
```

**Files affected:**
- ModBlocks.java (3 registration sites: ore, log, leaf)
- ModItems.java (1 registration helper method)

### 3. EntityRegistry.registerModEntity Signature Change (1 file)

`EntityRegistry.registerModEntity` gained a `ResourceLocation` as the first
parameter. Old signature:
```java
registerModEntity(Class, String name, int id, Object mod, int range, int freq, boolean vel)
```
New signature:
```java
registerModEntity(ResourceLocation, Class, String name, int id, Object mod, int range, int freq, boolean vel)
```

**Files affected:**
- ModEntities.java (7 registration calls, each gains a `new ResourceLocation(MODID, "entity_name")`)

### 4. BiomeDictionary.registerBiomeType -> BiomeDictionary.addTypes (1 file)

Simple method rename.

**Files affected:**
- ModBiomes.java (20 tagging calls)

### 5. Item.onItemRightClick Signature Change (1 file)

`Item.onItemRightClick(ItemStack, World, EntityPlayer, EnumHand)` changed to
`Item.onItemRightClick(World, EntityPlayer, EnumHand)`. The ItemStack is now
obtained via `player.getHeldItem(hand)`.

**Files affected:**
- ParameterizedStaff.java

### 6. IChunkGenerator.getStrongholdGen Signature Change (1 file)

Gained a `boolean findUnexplored` parameter.

**Files affected:**
- BicChunkProvider.java

### 7. EntityList.createEntityByName -> EntityList.createEntityByIDFromName (1 file)

`EntityList.createEntityByName(String, World)` was removed. Replaced with
`EntityList.createEntityByIDFromName(ResourceLocation, World)`.

**Files affected:**
- ParameterizedProjectile.java (spawnDefinedEntity method)

## Summary

This migration had significantly more changes than Step 3 (1.9.4->1.10.2).
The MCP snapshot_20161220 introduced a large batch of field/method renames
(worldObj->world, thePlayer->player, MathHelper simplifications) that affected
nearly every entity and world-interaction file. The Forge API also introduced
several breaking changes to registration (blocks, items, entities) and item
interaction patterns.

Total: 100 compilation errors across 7 change categories, affecting 20 of 43
implementation files. The data/, api/, and color/ packages were NOT modified.

**Note:** The field renames `moveEntityWithHeading`, `getDistanceSqToEntity`,
`canBlockFreezeWater`, `canSnowAt`, `ChunkPos.chunkXPos/chunkZPos`, and
`Vec3d.xCoord/yCoord/zCoord` have NOT yet changed in snapshot_20161220.
These will change in the 1.11.2->1.12.2 step (Step 5) which uses a later MCP
snapshot.

## Known TODOs (Carried Forward)

1. **JSON model files** still need to be created for all blocks and items.
2. **Vanilla biome weight rebalancing** still disabled.
3. **Block color registration** via `IBlockColor`/`BlockColors` not yet implemented
   (ParameterizedLogBlock/ParameterizedLeafBlock have `getTintColor()` helpers ready).
4. **Scattered feature biome list** reflection may need updating (field name changed).
5. **Particle type mapping** for definition.particleType() still uses SMOKE_NORMAL fallback.

## Files Modified

20 files in `src/main/java/com/bicbiomecraft/impl/v1_7_10/`:
- BicChunkProvider.java
- BicScatteredFeature.java
- EntityTungBoss.java
- EntityTungMonster.java
- EntityTungSoulEater.java
- EntityTungTurret.java
- ModBiomes.java
- ModBlocks.java
- ModEntities.java
- ModItems.java
- ParameterizedBiome.java
- ParameterizedProjectile.java
- ParameterizedStaff.java
- RenderProjectile.java (attempted BufferBuilder rename, reverted -- still VertexBuffer in 1.11.2)
- SubBiomeOverlay.java
- SubBiomeSpawnHandler.java
- ZoneSyncEventHandler.java
- ZoneSyncHandler.java

The `data/`, `api/`, `color/`, and `behavior/` packages were NOT modified (MC-independent).
