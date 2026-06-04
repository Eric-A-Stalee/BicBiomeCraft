# Migration: Forge 1.7.10 to 1.8.9

## Overview

Step 1 of the 5-step incremental migration from 1.7.10 to 1.12.2.
Forge version: 1.7.10-10.13.4.1614 -> 1.8.9-11.15.1.2318

## Workspace

- 1.8.9 dev workspace: `~/BicBiomeCraft-1.8.9-dev/`
- ForgeGradle: 2.1-SNAPSHOT (up from 1.2.2)
- MCP mappings: stable_20
- JDK: 8 (same as 1.7.10)
- Java source level: 6 (same as 1.7.10)

## Changes by Category

### 1. FML Package Rename (all 17 files)

`cpw.mods.fml.*` -> `net.minecraftforge.fml.*`

Every file that imported from FML needed this rename. Affected packages:
- `cpw.mods.fml.common` -> `net.minecraftforge.fml.common`
- `cpw.mods.fml.common.registry` -> `net.minecraftforge.fml.common.registry`
- `cpw.mods.fml.common.event` -> `net.minecraftforge.fml.common.event`
- `cpw.mods.fml.common.network` -> `net.minecraftforge.fml.common.network`
- `cpw.mods.fml.common.network.simpleimpl` -> `net.minecraftforge.fml.common.network.simpleimpl`
- `cpw.mods.fml.client.registry` -> `net.minecraftforge.fml.client.registry`
- `cpw.mods.fml.relauncher` -> `net.minecraftforge.fml.relauncher`
- `cpw.mods.fml.common.eventhandler` -> `net.minecraftforge.fml.common.eventhandler`

### 2. IIcon/Texture System Removal (8 files)

The entire IIcon/IIconRegister texture system was removed in 1.8. Textures are now
handled via JSON model files in `assets/bicbiomecraft/blockstates/` and `models/`.

**Removed calls:**
- `setBlockTextureName()` - removed from ParameterizedOreBlock, ParameterizedLeafBlock
- `setTextureName()` - removed from all Parameterized item classes (Ingot, Sword, Axe, Pickaxe, Spade, Hoe, Armor, Staff)
- `registerBlockIcons()` - removed from ParameterizedLogBlock
- `IIcon`, `IIconRegister` imports - removed

**ParameterizedLogBlock** was rewritten to remove all IIcon-based texture handling.
Color tinting via `colorMultiplier()` and `getRenderColor()` was preserved but updated
to the new 1.8.9 signatures (taking `BlockPos` and `IBlockState` respectively).

**Note:** JSON model/blockstate files for blocks and items still need to be created.
The mod compiles but blocks/items will render as missing texture (purple/black) until
the JSON model files are added.

### 3. BlockPos Introduction (BicChunkProvider, ParameterizedBiome, ParameterizedTreeGenerator, all entities)

The biggest structural change: world interaction methods that took `(int x, int y, int z)`
now take `BlockPos`.

**BicChunkProvider:**
- `Block[]` terrain generation -> `ChunkPrimer`
- `Chunk(world, blocks, meta, cx, cz)` -> `Chunk(world, primer, cx, cz)`
- `world.setBlock(x,y,z,block,meta,flags)` -> `world.setBlockState(pos, state, flags)`
- `world.getPrecipitationHeight(x,z)` -> `world.getPrecipitationHeight(pos)`
- `world.isBlockFreezable(x,y,z)` -> `world.canBlockFreezeWater(pos)`
- `world.func_147478_e(x,y,z,b)` -> `world.canSnowAt(pos, b)`
- `world.getBiomeGenForCoords(x,z)` -> `world.getBiomeGenForCoords(pos)`
- `ChunkPosition` -> `BlockPos` for structure location
- `MapGenBase.func_151539_a()` -> `MapGenBase.generate()`
- `MapGenStructure.generateStructuresInChunk()` -> `generateStructure()`
- `MapGenStructure.func_143030_a()` -> `func_175798_a(BlockPos)`
- `MapGenStructure.func_151545_a()` -> `getClosestStrongholdPos()`
- `IChunkProvider` interface changes (new methods: `func_177460_a`, `provideChunk(BlockPos)`, `recreateStructures(Chunk,int,int)`)

**ParameterizedTreeGenerator:**
Complete rewrite. Every `world.getBlock()`, `world.setBlock()`, `world.isAirBlock()`,
`block.isAir()`, `block.isLeaves()`, `setBlockAndNotifyAdequately()` call converted to
BlockPos versions. `WorldGenHugeTrees` constructor now takes `IBlockState` instead of
int metadata. `isReplaceable` renamed to `isReplaceableBlock` (method access changed).

**ParameterizedBiome:**
- `genTerrainBlocks(World,Random,Block[],byte[],int,int,double)` -> `genTerrainBlocks(World,Random,ChunkPrimer,int,int,double)`
- `genBiomeTerrain` -> `generateBiomeTerrain`
- `decorate(World,Random,int,int)` -> `decorate(World,Random,BlockPos)`
- `getBiomeGrassColor(int,int,int)` -> `getGrassColorAtPos(BlockPos)`
- `getBiomeFoliageColor(int,int,int)` -> `getFoliageColorAtPos(BlockPos)`
- `topBlock`/`fillerBlock` changed from `Block` to `IBlockState`
- `rootHeight` -> `minHeight`, `heightVariation` -> `maxHeight`
- `world.getBlock(x,y,z)` -> `world.getBlockState(pos).getBlock()`
- `world.setBlock(x,y,z,block,meta,flags)` -> `world.setBlockState(pos,state,flags)`
- `world.getHeightValue(x,z)` -> `world.getHeight(pos).getY()`
- `WorldGenAbstractTree.generate(world,rand,x,y,z)` -> `generate(world,rand,pos)`
- `WorldGenBigMushroom.generate(world,rand,x,y,z)` -> `generate(world,rand,pos)`
- `TerrainGen.decorate(world,rand,x,z,type)` -> `TerrainGen.decorate(world,rand,pos,type)`

### 4. Entity API Changes (7 entity files)

**isAIEnabled() removed:**
In 1.8.9, the AI system is always enabled. Removed `isAIEnabled()` override from all
6 entity files (EntityTungMonster, EntityTungSoulEater, EntityTungBoss, EntityWonderer,
EntityNinja, EntityTungTurret).

**EntityAINearestAttackableTarget constructor:**
`(entity, targetClass, 0, true)` -> `(entity, targetClass, true)`
The `chance` int parameter was removed.

**boundingBox -> getEntityBoundingBox():**
The `boundingBox` field is now private. All access changed to `getEntityBoundingBox()`.

**EntityTungBoss:**
- `func_145748_c_()` -> `getDisplayName()`
- `hasCustomNameTag()` -> `hasCustomName()`

**EntityTungFireball:**
- `field_92057_e` -> `explosionPower`

### 5. Rendering System Changes (4 files)

**RenderLiving/Render constructors:**
Both now require `RenderManager` as the first parameter.

**ClientProxy -> IRenderFactory:**
`RenderingRegistry.registerEntityRenderingHandler(Class, Render)` ->
`RenderingRegistry.registerEntityRenderingHandler(Class, IRenderFactory)`
Each registration now uses an anonymous `IRenderFactory` that creates the renderer
with the `RenderManager` parameter.

**RenderProjectile (Tessellator API):**
- `Tessellator.instance` -> `Tessellator.getInstance()`
- `tessellator.startDrawingQuads()` -> `worldRenderer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX)`
- `tessellator.addVertexWithUV(x,y,z,u,v)` -> `worldRenderer.pos(x,y,z).tex(u,v).endVertex()`
- `GL11.glPushMatrix/glPopMatrix/glTranslatef/glRotatef/glScalef/glEnable/glDisable` ->
  `GlStateManager` equivalents

### 6. ParameterizedProjectile (massive file, 30+ changes)

- `yOffset` field removed (no longer exists on Entity)
- `Vec3.createVectorHelper()` -> `new Vec3()`
- `world.func_147447_a()` -> `world.rayTraceBlocks()`
- `MovingObjectPosition.blockX/blockY/blockZ` -> `mop.getBlockPos().getX/Y/Z()`
- `MovingObjectPosition.sideHit` changed from `int` to `EnumFacing`
- `world.spawnParticle(String,...)` -> `world.spawnParticle(EnumParticleTypes,...)`
- `Block.setBlockBoundsBasedOnState(world,x,y,z)` -> `block.setBlockBoundsBasedOnState(world,pos)`
- `Block.getCollisionBoundingBoxFromPool(world,x,y,z)` -> `block.getCollisionBoundingBox(world,pos,state)`
- `Block.onEntityCollidedWithBlock(world,x,y,z,entity)` -> `block.onEntityCollidedWithBlock(world,pos,entity)`
- `EnchantmentHelper.func_151384_a` -> `EnchantmentHelper.applyThornEnchantments`
- `EnchantmentHelper.func_151385_b` -> `EnchantmentHelper.applyArthropodEnchantments`
- `getShadowSize()` removed (shadows handled by renderer in 1.8.9)
- `setPositionAndRotation2` @Override removed (signature changed)
- Block metadata handling simplified (IBlockState replaces metadata ints)
- `func_145775_I()` -> `doBlockCollisions()`

### 7. Block/Item Registration Changes

**ParameterizedOreBlock:**
- `setBlockName()` -> `setUnlocalizedName()`
- `getItemDropped(int,Random,int)` -> `getItemDropped(IBlockState,Random,int)`

**ParameterizedLeafBlock:**
- `setBlockName()` -> `setUnlocalizedName()`
- `colorMultiplier(IBlockAccess,int,int,int)` -> `colorMultiplier(IBlockAccess,BlockPos,int)`
- `getRenderColor(int)` -> `getRenderColor(IBlockState)`
- `randomDisplayTick(World,int,int,int,Random)` -> `randomDisplayTick(World,BlockPos,IBlockState,Random)`
- `updateTick(World,int,int,int,Random)` -> `updateTick(World,BlockPos,IBlockState,Random)`
- `beginLeavesDecay(World,int,int,int)` -> `beginLeavesDecay(World,BlockPos)`
- `canLightningStrikeAt` -> `isRaining()` (simplified)
- `World.doesBlockHaveSolidTopSurface` -> material check
- `world.checkChunksExist` -> `world.isAreaLoaded`
- `world.spawnParticle(String,...)` -> `world.spawnParticle(EnumParticleTypes,...)`

**ParameterizedArmor:**
- `EnumHelper.addArmorMaterial()` gained a `textureName` string parameter

### 8. Miscellaneous

- `EnumAction.bow` -> `EnumAction.BOW` (enum constant uppercasing)
- `player.inventory.hasItem(Item)` -> `player.inventory.hasItemStack(ItemStack)`
- `player.inventory.consumeInventoryItem(Item)` -> `player.inventory.clearMatchingItems(Item,-1,1,null)`
- `World.perWorldStorage` -> `World.getPerWorldStorage()`
- `world.provider.dimensionId` -> `world.provider.getDimensionId()`
- `Minecraft.func_152344_a()` -> `Minecraft.addScheduledTask()`
- `BiomeManager.warmBiomes/coolBiomes/icyBiomes/desertBiomes` deprecated fields no longer accessible
  (vanilla biome weight rebalancing commented out - needs alternative approach)
- `WorldGenMinable` constructor now takes `IBlockState` instead of `Block`
- `ForgeDirection.UP` -> `EnumFacing.UP`
- `MapGenScatteredFeature.func_143030_a` -> `func_175798_a(BlockPos)`
- `net.minecraftforge.common.util.EnumHelper` -> `net.minecraftforge.common.util.EnumHelper` (same)

## Known TODOs

1. **JSON model files** need to be created for all blocks and items. Without them, everything renders as missing texture.
2. **Vanilla biome weight rebalancing** (`ModBiomes.rebalanceVanillaBiomes()`) is disabled because the BiomeManager internal lists are no longer directly accessible in 1.8.9.
3. **Particle type mapping** for `definition.particleType()` string -> `EnumParticleTypes` enum needs a proper lookup function.
4. **Block metadata** throughout ParameterizedProjectile was simplified to 0. Full IBlockState preservation for lodged arrows may need attention.

## Files Modified

All 43 files in `src/main/java/com/bicbiomecraft/impl/v1_7_10/` were modified.
The `data/`, `api/`, and `color/` packages were NOT modified (MC-independent).
