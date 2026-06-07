package com.bicbiomecraft.impl;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import java.util.Random;

/**
 * Moss block -- shade-seeking decorative block that breaks in bright light.
 *
 * Two variants exist (Moss and Moss2) with different bounding boxes:
 * - Moss:  wide in Z direction
 * - Moss2: wide in X direction
 *
 * Key behaviors from V7.0 BlockMoss/BlockMoss2:
 * - Places only on vanilla grass, dirt, farmland (NOT mod colored grass)
 * - Random tick checks block light level > 11 -> removes self (shade-seeking)
 *
 * Original reference: BlockMoss.java, BlockMoss2.java (tungmod2.common)
 *
 * 1.16.5 mappings:
 * - Block.Properties.create() -> AbstractBlock.Properties.of()
 * - doesNotBlockMovement() -> noCollission()
 * - hardnessAndResistance() -> strength()
 * - tickRandomly() -> randomTicks()
 * - makeCuboidShape() -> box()
 * - tick() -> tick() (ServerWorld param same as 1.15.2)
 * - neighborChanged() -> neighborChanged() (unchanged)
 * - isValidPosition() -> canSurvive()
 * - removeBlock() -> removeBlock() (unchanged)
 * - destroyBlock() -> destroyBlock() (unchanged)
 */
public class BicMossBlock extends Block {

    private static final VoxelShape SHAPE_MOSS1 = Block.box(
        0.0, 0.0, 0.0, 3.2, 2.0, 16.0);

    private static final VoxelShape SHAPE_MOSS2 = Block.box(
        0.0, 0.0, 0.0, 16.0, 2.0, 3.2);

    private final boolean isVariant2;

    public BicMossBlock(boolean isVariant2) {
        super(AbstractBlock.Properties.of(Material.PLANT)
            .noCollission()
            .strength(0.0F)
            .sound(SoundType.GRASS)
            .randomTicks());
        this.isVariant2 = isVariant2;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext ctx) {
        return isVariant2 ? SHAPE_MOSS2 : SHAPE_MOSS1;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.getBrightness(LightType.BLOCK, pos) > 11) {
            world.removeBlock(pos, false);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos,
                                 Block fromBlock, BlockPos fromPos, boolean isMoving) {
        if (!canSurviveHere(state, world, pos)) {
            world.destroyBlock(pos, true);
        }
    }

    private boolean canSurviveHere(BlockState state, World world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.below());
        return isValidGround(below);
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.IWorldReader world, BlockPos pos) {
        BlockPos below = pos.below();
        return isValidGround(world.getBlockState(below));
    }

    private static boolean isValidGround(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.GRASS_BLOCK
            || block == Blocks.DIRT
            || block == Blocks.FARMLAND;
    }
}
