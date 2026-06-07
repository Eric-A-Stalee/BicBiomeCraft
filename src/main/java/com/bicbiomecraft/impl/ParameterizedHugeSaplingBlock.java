package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

import java.util.Random;

/**
 * Huge sapling block -- single-block placement that grows into a HUGE tree.
 *
 * V7.0: two-stage growth via metadata bit 8. In 1.14.4+, this is a
 * BooleanProperty READY on the blockstate.
 *
 * 1.18.2 mappings (same as 1.16.5):
 * - BlockBehaviour.Properties.of() for block properties
 * - noCollission(), randomTicks()
 * - stateDefinition, registerDefaultState(), createBlockStateDefinition()
 * - getMaxLocalRawBrightness()
 * - isValidBonemealTarget(), isBonemealSuccess(), performBonemeal() (BonemealableBlock)
 */
public class ParameterizedHugeSaplingBlock extends BushBlock implements BonemealableBlock {

    public static final BooleanProperty READY = BooleanProperty.create("ready");

    private final TreeDefinition normalTree;
    private final TreeDefinition hugeTree;

    public ParameterizedHugeSaplingBlock(TreeDefinition normalTree, TreeDefinition hugeTree) {
        super(BlockBehaviour.Properties.of(Material.PLANT)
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
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, Random rand) {
        if (world.getMaxLocalRawBrightness(pos.above()) >= 9 && rand.nextInt(7) == 0) {
            if (!state.getValue(READY)) {
                world.setBlock(pos, state.setValue(READY, true), 4);
            } else {
                growTree(world, pos, state, rand);
            }
        }
    }

    private void growTree(Level world, BlockPos pos, BlockState state, Random rand) {
        world.removeBlock(pos, false);
        ParameterizedTreeGenerator gen = new ParameterizedTreeGenerator(hugeTree);
        if (!gen.generateTree(world, rand, pos)) {
            world.setBlockAndUpdate(pos, state.setValue(READY, false));
        }
    }

    @Override
    public boolean isValidBonemealTarget(BlockGetter world, BlockPos pos, BlockState state, boolean isClient) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level world, Random rand, BlockPos pos, BlockState state) {
        return rand.nextFloat() < 0.45f;
    }

    @Override
    public void performBonemeal(ServerLevel world, Random rand, BlockPos pos, BlockState state) {
        growTree(world, pos, state, rand);
    }
}
