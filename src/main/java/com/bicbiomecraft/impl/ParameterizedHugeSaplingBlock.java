package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BushBlock;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.BlockState;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import java.util.Random;

/**
 * Huge sapling block -- single-block placement that grows into a HUGE tree.
 *
 * V7.0: two-stage growth via metadata bit 8. In 1.14.4+, this is a
 * BooleanProperty READY on the blockstate.
 *
 * 1.16.5 mappings:
 * - Block.Properties.create() -> AbstractBlock.Properties.of()
 * - doesNotBlockMovement() -> noCollission()
 * - tickRandomly() -> randomTicks()
 * - stateContainer -> stateDefinition
 * - getBaseState() -> any()
 * - setDefaultState() -> registerDefaultState()
 * - fillStateContainer() -> createBlockStateDefinition()
 * - getLight() -> getMaxLocalRawBrightness()
 * - tick(ServerWorld) unchanged
 * - grow(ServerWorld) unchanged
 */
public class ParameterizedHugeSaplingBlock extends BushBlock implements IGrowable {

    public static final BooleanProperty READY = BooleanProperty.create("ready");

    private final TreeDefinition normalTree;
    private final TreeDefinition hugeTree;

    public ParameterizedHugeSaplingBlock(TreeDefinition normalTree, TreeDefinition hugeTree) {
        super(AbstractBlock.Properties.of(Material.PLANT)
            .noCollission()
            .sound(SoundType.GRASS)
            .randomTicks());
        this.normalTree = normalTree;
        this.hugeTree = hugeTree;
        this.registerDefaultState(this.stateDefinition.any().setValue(READY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(READY);
    }

    public TreeDefinition getNormalTree() { return normalTree; }
    public TreeDefinition getHugeTree() { return hugeTree; }

    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random rand) {
        if (world.getMaxLocalRawBrightness(pos.above()) >= 9 && rand.nextInt(7) == 0) {
            if (!state.getValue(READY)) {
                world.setBlock(pos, state.setValue(READY, true), 4);
            } else {
                growTree(world, pos, state, rand);
            }
        }
    }

    private void growTree(World world, BlockPos pos, BlockState state, Random rand) {
        world.removeBlock(pos, false);
        ParameterizedTreeGenerator gen = new ParameterizedTreeGenerator(hugeTree);
        if (!gen.generateTree(world, rand, pos)) {
            world.setBlockAndUpdate(pos, state.setValue(READY, false));
        }
    }

    @Override
    public boolean isValidBonemealTarget(IBlockReader world, BlockPos pos, BlockState state, boolean isClient) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(World world, Random rand, BlockPos pos, BlockState state) {
        return rand.nextFloat() < 0.45f;
    }

    @Override
    public void performBonemeal(ServerWorld world, Random rand, BlockPos pos, BlockState state) {
        growTree(world, pos, state, rand);
    }
}
