package com.bicbiomecraft.impl;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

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
 * 1.20.1: Material removed -> Properties.of().mapColor(MapColor.PLANT).
 * randomTick() uses RandomSource instead of java.util.Random (1.19+ change).
 */
public class BicMossBlock extends Block {

    private static final VoxelShape SHAPE_MOSS1 = Block.box(
        0.0, 0.0, 0.0, 3.2, 2.0, 16.0);

    private static final VoxelShape SHAPE_MOSS2 = Block.box(
        0.0, 0.0, 0.0, 16.0, 2.0, 3.2);

    private final boolean isVariant2;

    public BicMossBlock(boolean isVariant2) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.PLANT)
            .noCollission()
            .strength(0.0F)
            .sound(SoundType.GRASS)
            .randomTicks());
        this.isVariant2 = isVariant2;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return isVariant2 ? SHAPE_MOSS2 : SHAPE_MOSS1;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (world.getBrightness(LightLayer.BLOCK, pos) > 11) {
            world.removeBlock(pos, false);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level world, BlockPos pos,
                                 Block fromBlock, BlockPos fromPos, boolean isMoving) {
        if (!canSurviveHere(state, world, pos)) {
            world.destroyBlock(pos, true);
        }
    }

    private boolean canSurviveHere(BlockState state, Level world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.below());
        return isValidGround(below);
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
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
