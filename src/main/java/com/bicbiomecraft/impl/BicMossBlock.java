package com.bicbiomecraft.impl;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Moss block -- shade-seeking decorative block that breaks in bright light.
 *
 * Two variants exist (Moss and Moss2) with different bounding boxes:
 * - Moss:  wide in Z direction (0,0,0 -> 0.2, 0.125, 1.0) -- "strip" running north/south
 * - Moss2: wide in X direction (0,0,0 -> 1.0, 0.125, 2.0) -- "strip" running east/west
 *
 * Key behaviors from V7.0 BlockMoss/BlockMoss2:
 * - Places only on vanilla grass, dirt, farmland (NOT mod colored grass)
 * - Random tick checks block light level > 11 -> removes self (shade-seeking)
 * - Not opaque, no collision box
 * - Transparent on top face (a() returns true for side==1)
 *
 * Original reference: BlockMoss.java, BlockMoss2.java (tungmod2.common)
 *
 * Consolidated from: 2 V7.0 classes into one parameterized block.
 */
public class BicMossBlock extends Block {

    /** Moss (variant 1): thin strip wide in Z -- 0,0,0 to 3.2,2.0,16.0 in pixels */
    private static final VoxelShape SHAPE_MOSS1 = Block.makeCuboidShape(
        0.0, 0.0, 0.0, 3.2, 2.0, 16.0);

    /** Moss2 (variant 2): thin strip wide in X -- 0,0,0 to 16.0,2.0,3.2 in pixels */
    private static final VoxelShape SHAPE_MOSS2 = Block.makeCuboidShape(
        0.0, 0.0, 0.0, 16.0, 2.0, 3.2);

    private final boolean isVariant2;

    /**
     * @param isVariant2 false=Moss (Z-strip), true=Moss2 (X-strip)
     */
    public BicMossBlock(boolean isVariant2) {
        super(Block.Properties.create(Material.PLANTS)
            .doesNotBlockMovement()
            .hardnessAndResistance(0.0F)
            .sound(SoundType.PLANT)
            .tickRandomly());
        this.isVariant2 = isVariant2;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext ctx) {
        return isVariant2 ? SHAPE_MOSS2 : SHAPE_MOSS1;
    }

    /**
     * Random tick: check block light level. If > 11, remove self.
     * Matches V7.0 BlockMoss.b() which checks EnumSkyBlock.b (block light) > 11.
     *
     * In 1.14.4, tick() replaces updateTick(). tickRandomly() in Properties
     * causes this to be called on random ticks.
     */
    @Override
    public void tick(BlockState state, World world, BlockPos pos, Random random) {
        if (!world.isRemote) {
            if (world.getLightFor(LightType.BLOCK, pos) > 11) {
                world.removeBlock(pos, false);
            }
        }
    }

    /**
     * Neighbor changed: check if the block below is still valid.
     * Matches V7.0 BlockMoss.a() which calls canSnowStay().
     */
    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos,
                                 Block fromBlock, BlockPos fromPos, boolean isMoving) {
        if (!canSurvive(state, world, pos)) {
            world.destroyBlock(pos, true);
        }
    }

    /**
     * Moss can only survive on vanilla grass, dirt, or farmland.
     * NOT on mod colored grass -- matching V7.0 BlockMoss.canThisPlantGrowOnThisBlockID().
     */
    private boolean canSurvive(BlockState state, World world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.down());
        return isValidGround(below);
    }

    /**
     * Checks if the moss can be placed at this position.
     * Requires air at the position and valid ground below.
     */
    @SuppressWarnings("deprecation")
    @Override
    public boolean isValidPosition(BlockState state, net.minecraft.world.IWorldReader world, BlockPos pos) {
        BlockPos below = pos.down();
        return isValidGround(world.getBlockState(below));
    }

    /**
     * Only vanilla grass, dirt, farmland. NOT mod colored grass.
     * V7.0: par1 == Block.x.cm || par1 == Block.y.cm || par1 == Block.aD.cm
     */
    private static boolean isValidGround(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.GRASS_BLOCK
            || block == Blocks.DIRT
            || block == Blocks.FARMLAND;
    }

    /** Not opaque -- matches V7.0 BlockMoss.c() returning false */
    @Override
    public boolean isSolid(BlockState state) {
        return false;
    }

    /** Moss uses CUTOUT render layer for transparency. */
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }
}
