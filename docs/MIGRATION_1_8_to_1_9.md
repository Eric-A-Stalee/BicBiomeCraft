# Migration: Forge 1.8.9 to 1.9.4

## Overview

Step 2 of the 5-step incremental migration from 1.7.10 to 1.12.2.
Forge version: 1.8.9-11.15.1.2318 -> 1.9.4-12.17.0.2317
ForgeGradle: 2.1-SNAPSHOT -> 2.2-SNAPSHOT
MCP mappings: stable_20 -> snapshot_20160518
JDK: 8 (same)

## Workspace

- 1.9.4 dev workspace: `~/BicBiomeCraft-1.9.4-dev/`

## Changes by Category

### 1. BiomeGenBase -> Biome (all biome-referencing files)

The class `BiomeGenBase` was renamed to `Biome` in 1.9. Package stays
`net.minecraft.world.biome`. Affected every file that references biomes.

Also:
- `Biome.desert`, `Biome.jungle`, etc. static fields -> `Biome.getBiome(id)` lookups
- `biome.biomeID` -> `Biome.getIdForBiome(biome)`
- `biome.minHeight`/`biome.maxHeight` -> `biome.getBaseHeight()`/`biome.getHeightVariation()`
- `Biome(int id)` constructor -> `Biome(Biome.BiomeProperties)` with builder pattern
- Biome registration via `Biome.registerBiome(id, name, instance)`

**ParameterizedBiome** was rewritten with a static `buildProperties()` helper that
constructs `BiomeProperties` from `BiomeDefinition` + `TerrainProfile`.

### 2. IChunkProvider Split -> IChunkGenerator (BicChunkProvider, BicWorldType, ModWorldGen)

In 1.9, chunk generation was separated from chunk loading:
- `IChunkProvider` is now for chunk loading only
- `IChunkGenerator` is the new interface for chunk generation

**BicChunkProvider** now implements `IChunkGenerator` instead of `IChunkProvider`.

Key method changes:
- `populate(IChunkProvider, int, int)` -> `populate(int, int)`
- `func_177460_a(IChunkProvider, Chunk, int, int)` -> `generateStructures(Chunk, int, int)`
- Removed: `chunkExists`, `saveChunks`, `saveExtraData`, `unloadQueuedChunks`, `canSave`,
  `makeString`, `getLoadedChunkCount`, `provideChunk(BlockPos)`

**BicWorldType**: `getChunkGenerator()` returns `IChunkGenerator` instead of `IChunkProvider`.

**ModWorldGen**: `IWorldGenerator.generate()` parameter changed from
`(Random, int, int, World, IChunkProvider, IChunkProvider)` to
`(Random, int, int, World, IChunkGenerator, IChunkProvider)`.

### 3. MapGenBase.generate() Signature (BicChunkProvider)

`MapGenBase.generate(IChunkProvider, World, int, int, ChunkPrimer)` ->
`MapGenBase.generate(World, int, int, ChunkPrimer)` (provider parameter removed).

### 4. TerrainGen.getModdedNoiseGenerators (BicChunkProvider)

Changed from `NoiseGenerator[]` array to typed `InitNoiseGensEvent.ContextOverworld`
with getter methods (`getLPerlin1()`, `getLPerlin2()`, `getPerlin()`, `getHeight()`,
`getScale()`, `getDepth()`, `getForest()`).

### 5. Biome.BiomeProperties Builder (ParameterizedBiome)

Direct field assignment (`this.temperature = ...`, `this.enableSnow = ...`) no longer
possible. All biome properties set through `Biome.BiomeProperties` builder:
`setTemperature()`, `setRainfall()`, `setBaseHeight()`, `setHeightVariation()`,
`setSnowEnabled()`, `setRainDisabled()`.

### 6. Block Method Signature Changes (ParameterizedTreeGenerator, ParameterizedLeafBlock)

Many Block methods gained an `IBlockState` parameter:
- `block.isAir(world, pos)` -> `block.isAir(state, world, pos)`
- `block.isLeaves(world, pos)` -> `block.isLeaves(state, world, pos)`
- `block.canSustainLeaves(world, pos)` -> `block.canSustainLeaves(state, world, pos)`
- `block.canSustainPlant(world, pos, ...)` -> `block.canSustainPlant(state, world, pos, ...)`
- `block.onPlantGrow(world, pos, ...)` -> `block.onPlantGrow(state, world, pos, ...)`
- `block.getMaterial()` -> `state.getMaterial()`
- `block.onEntityCollidedWithBlock(world, pos, entity)` ->
  `block.onEntityCollidedWithBlock(world, pos, state, entity)`
- `block.setBlockBoundsBasedOnState()` removed (bounds computed per-state)
- `block.getCollisionBoundingBox(world, pos, state)` ->
  `block.getCollisionBoundingBox(state, world, pos)`

**ParameterizedLeafBlock**:
- `isOpaqueCube()` -> `isOpaqueCube(IBlockState)`
- `isLeaves(IBlockAccess, BlockPos)` -> `isLeaves(IBlockState, IBlockAccess, BlockPos)`
- `beginLeavesDecay(World, BlockPos)` -> `beginLeavesDecay(IBlockState, World, BlockPos)`
- `randomDisplayTick(World, BlockPos, IBlockState, Random)` ->
  `randomDisplayTick(IBlockState, World, BlockPos, Random)`

### 7. Block Color System (ParameterizedLogBlock, ParameterizedLeafBlock)

`colorMultiplier(IBlockAccess, BlockPos, int)` and `getRenderColor(IBlockState)` removed
from Block. In 1.9, block coloring uses `IBlockColor` registered via `BlockColors`.
Replaced override methods with `getTintColor()` helper methods for future IBlockColor
registration in ClientProxy.

### 8. Sound System: String -> SoundEvent (all 6 entity files, ParameterizedProjectile, ParameterizedStaff)

All sound methods now use `SoundEvent` objects instead of strings:
- `getLivingSound()` -> `getAmbientSound()` returning `SoundEvent`
- `getHurtSound()` -> returns `SoundEvent`
- `getDeathSound()` -> returns `SoundEvent`
- `playSound(String, ...)` -> `playSound(SoundEvent, ...)`
- `playSoundAtEntity(entity, String, ...)` ->
  `playSound(null, x, y, z, SoundEvent, SoundCategory, ...)`

Sound constant mappings:
- `"mob.ghast.moan"` -> `SoundEvents.ENTITY_GHAST_AMBIENT`
- `"mob.ghast.scream"` -> `SoundEvents.ENTITY_GHAST_SCREAM`
- `"mob.ghast.death"` -> `SoundEvents.ENTITY_GHAST_DEATH`
- `"mob.zombiedeath"` -> `SoundEvents.ENTITY_ZOMBIE_DEATH`
- `"mob.irongolem.hit"` -> `SoundEvents.ENTITY_IRONGOLEM_HURT`
- `"mob.irongolem.death"` -> `SoundEvents.ENTITY_IRONGOLEM_DEATH`
- `"mob.ghast.fireball"` -> `SoundEvents.ENTITY_GHAST_SHOOT`

### 9. DataWatcher -> EntityDataManager (EntityTungSoulEater, EntityTungBoss, ParameterizedProjectile)

`DataWatcher` replaced with typed `EntityDataManager` + `DataParameter<T>`:
- `this.dataWatcher.addObject(slot, value)` ->
  `this.dataManager.register(PARAM, value)` with static `DataParameter<T>` field
- `this.dataWatcher.updateObject(slot, value)` -> `this.dataManager.set(PARAM, value)`
- `this.dataWatcher.getWatchableObjectByte(slot)` -> `this.dataManager.get(PARAM)`
- DataParameter created via
  `EntityDataManager.createKey(EntityClass.class, DataSerializers.BYTE)`

### 10. IBossDisplayData -> BossInfoServer (EntityTungBoss)

`IBossDisplayData` interface removed. Boss bar now uses `BossInfoServer`:
- Create: `new BossInfoServer(TextComponentString, BossInfo.Color, BossInfo.Overlay)`
- Update: `bossInfo.setPercent(health / maxHealth)` in `onLivingUpdate()`
- Player tracking: override `addTrackingPlayer`/`removeTrackingPlayer` to call
  `bossInfo.addPlayer()`/`bossInfo.removePlayer()`
- `BossStatus.setBossStatus(entity, true)` removed

### 11. EntityAI Changes (EntityNinja, EntityTungMonster, EntityWonderer)

`EntityAIAttackOnCollide` -> `EntityAIAttackMelee`. Constructor no longer takes
the target entity class -- targeting is handled by the target task (`EntityAINearestAttackableTarget`).

`setCurrentItemOrArmor(0, stack)` ->
`setItemStackToSlot(EntityEquipmentSlot.MAINHAND, stack)`

### 12. Armor System (ParameterizedArmor)

- `ItemArmor(material, renderIndex, int armorSlot)` ->
  `ItemArmor(material, renderIndex, EntityEquipmentSlot)`
- `EnumHelper.addArmorMaterial(name, texture, durability, reductions, enchant)` gained
  `SoundEvent soundOnEquip` and `float toughness` parameters
- `getArmorTexture(stack, entity, int slot, type)` ->
  `getArmorTexture(stack, entity, EntityEquipmentSlot, type)`
- `armorType == 2` -> `slot == EntityEquipmentSlot.LEGS`

### 13. ItemAxe Constructor (ParameterizedAxe)

`ItemAxe(ToolMaterial)` now indexes into a fixed 5-element `ATTACK_DAMAGES` array by
ordinal. Custom tool materials (ordinal >= 5) cause `ArrayIndexOutOfBoundsException`.
Fixed by using `ItemAxe(material, damage, speed)` constructor instead.

### 14. Item.onItemRightClick / ArrowNockEvent / ArrowLooseEvent (ParameterizedStaff)

- `onItemRightClick(ItemStack, World, EntityPlayer)` ->
  `onItemRightClick(ItemStack, World, EntityPlayer, EnumHand)` returning `ActionResult<ItemStack>`
- `player.setItemInUse(stack, duration)` -> `player.setActiveHand(hand)`
- `onPlayerStoppedUsing(ItemStack, World, EntityPlayer, int)` ->
  `onPlayerStoppedUsing(ItemStack, World, EntityLivingBase, int)`
- `ArrowNockEvent(player, stack)` -> `ArrowNockEvent(player, stack, hand, world, hasAmmo)`
- `ArrowLooseEvent(player, stack, charge)` -> `ArrowLooseEvent(player, stack, world, charge, hasAmmo)`

### 15. Enchantment System (ParameterizedStaff)

`Enchantment.infinity.effectId` -> `Enchantments.INFINITY` (moved to Enchantments class,
now Enchantment objects instead of int IDs).

### 16. Potion System (ParameterizedSword)

`Potion.wither.id` -> `MobEffects.WITHER` (moved to MobEffects class, now Potion
objects instead of int IDs).

### 17. Event Field Access (SubBiomeSpawnHandler, ZoneSyncEventHandler, SubBiomeOverlay)

Event fields became private with getter methods:
- `event.entity` -> `event.getEntity()`
- `event.world` -> `event.getWorld()`
- `event.x`/`event.z` -> `event.getX()`/`event.getZ()`
- `event.player` -> `event.getPlayer()`
- `event.chunk` -> `event.getChunk()`
- `event.left` -> `event.getLeft()` (RenderGameOverlayEvent.Text)

### 18. Entity.renderDistanceWeight (ParameterizedProjectile)

`renderDistanceWeight` became `private static`. Access via `setRenderDistanceWeight()`.

### 19. Entity.canAttackWithItem -> canBeAttackedWithItem (ParameterizedProjectile)

### 20. WorldSavedData.writeToNBT (ZoneStorage)

`void writeToNBT(NBTTagCompound)` -> `NBTTagCompound writeToNBT(NBTTagCompound)`.
Must return the NBTTagCompound.

### 21. MapStorage.loadData -> getOrLoadData (ZoneStorage)

### 22. WorldRenderer -> VertexBuffer (RenderProjectile)

`tessellator.getWorldRenderer()` -> `tessellator.getBuffer()`.
Type `WorldRenderer` -> `VertexBuffer`.

### 23. Miscellaneous Renames

- `CreativeTabs.tabBlock` -> `CreativeTabs.BUILDING_BLOCKS`
- `Material.rock` -> `Material.ROCK`, `Material.leaves` -> `Material.LEAVES`, etc.
- `Items.stick` -> `Items.STICK`
- `Blocks.VINE`, `Blocks.SAND`, `Blocks.SANDSTONE`, `Blocks.SAPLING` (uppercased)
- `SharedMonsterAttributes.maxHealth` -> `SharedMonsterAttributes.MAX_HEALTH`, etc.
- `BiomeProvider.loadBlockGeneratorData()` name unchanged in this MCP snapshot
- `ChunkPos.chunkXPos`/`.chunkZPos` field names unchanged in this MCP snapshot
- `Entity.worldObj` field name unchanged in this MCP snapshot
- `Minecraft.theWorld`/`.thePlayer` field names unchanged in this MCP snapshot
- `MathHelper.sqrt_double`/`.floor_double` names unchanged in this MCP snapshot
- `world.getBiomeGenForCoords()` name unchanged in this MCP snapshot
- `NoiseGeneratorPerlin.func_151599_a` -> `getRegion`

**Note:** Many renames that typically happen in 1.9 (worldObj->world, theWorld->world,
sqrt_double->sqrt, floor_double->floor) have NOT happened in MCP snapshot_20160518.
These names will change in later MCP snapshots used by 1.10/1.12.

### 24. MapGenScatteredFeature (BicScatteredFeature)

- `func_175798_a(pos)` -> `isInsideStructure(pos)`
- `biomelist` reflection field name may have changed (reflection failure is non-fatal)

### 25. WorldGenHugeTrees (ParameterizedTreeGenerator.HugeTreeDelegate)

- `func_150533_a(rand)` -> manual `rand.nextInt(3) + this.baseHeight`
- `func_175929_a(world, rand, pos, height)` -> `ensureGrowable(world, rand, pos, height)`

## Known TODOs (Carried Forward)

1. **JSON model files** still need to be created for all blocks and items.
2. **Vanilla biome weight rebalancing** still disabled.
3. **Block color registration** via `IBlockColor`/`BlockColors` not yet implemented
   (ParameterizedLogBlock/ParameterizedLeafBlock have `getTintColor()` helpers ready).
4. **Scattered feature biome list** reflection may need updating (field name changed).
5. **Particle type mapping** for definition.particleType() still uses SMOKE_NORMAL fallback.

## Files Modified

All 43 files in `src/main/java/com/bicbiomecraft/impl/v1_7_10/` were modified.
The `data/`, `api/`, and `color/` packages were NOT modified (MC-independent).
