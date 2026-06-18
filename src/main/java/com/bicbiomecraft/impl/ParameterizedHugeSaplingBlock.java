package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

import com.mojang.serialization.MapCodec;
import java.util.Random;

/**
 * Huge sapling block -- single-block placement that grows into a HUGE tree.
 *
 * V7.0: two-stage growth via metadata bit 8. In 1.14.4+, this is a
 * BooleanProperty READY on the blockstate.
 *
 * 1.19.4 mappings:
 * - Material removed (1.20) -> Properties.of().mapColor(MapColor.PLANT)
 * - java.util.Random -> RandomSource in randomTick/performBonemeal
 * - BonemealableBlock: isValidBonemealTarget takes LevelReader (1.19.4+)
 * - ParameterizedTreeGenerator still takes java.util.Random (bridge via new Random)
 */
public class ParameterizedHugeSaplingBlock extends BushBlock implements BonemealableBlock {
    private static final MapCodec<ParameterizedHugeSaplingBlock> CODEC = MapCodec.unit(() -> { throw new UnsupportedOperationException("ParameterizedHugeSaplingBlock is not data-driven"); });
    @Override public MapCodec<ParameterizedHugeSaplingBlock> codec() { return CODEC; }

    public static final BooleanProperty READY = BooleanProperty.create("ready");

    private final TreeDefinition normalTree;
    private final TreeDefinition hugeTree;

    public ParameterizedHugeSaplingBlock(TreeDefinition normalTree, TreeDefinition hugeTree) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.PLANT)
            .noCollission()
            .sound(SoundType.GRASS)
            .randomTicks());
        this.normalTree = normalTree;
        this.hugeTree = hugeTree;
        this.registerDefaultState(this.stateDefinition.any().setValue(READY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(READY);
    }

    public TreeDefinition getNormalTree() { return normalTree; }
    public TreeDefinition getHugeTree() { return hugeTree; }

    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource rand) {
        if (world.getMaxLocalRawBrightness(pos.above()) >= 9 && rand.nextInt(7) == 0) {
            if (!state.getValue(READY)) {
                world.setBlock(pos, state.setValue(READY, true), 4);
            } else {
                growTree(world, pos, state, rand);
            }
        }
    }

    private void growTree(Level world, BlockPos pos, BlockState state, RandomSource rand) {
        world.removeBlock(pos, false);
        ParameterizedTreeGenerator gen = new ParameterizedTreeGenerator(hugeTree);
        if (!gen.generateTree(world, new Random(rand.nextLong()), pos)) {
            world.setBlockAndUpdate(pos, state.setValue(READY, false));
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader world, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level world, RandomSource rand, BlockPos pos, BlockState state) {
        return rand.nextFloat() < 0.45f;
    }

    @Override
    public void performBonemeal(ServerLevel world, RandomSource rand, BlockPos pos, BlockState state) {
        growTree(world, pos, state, rand);
    }
}
