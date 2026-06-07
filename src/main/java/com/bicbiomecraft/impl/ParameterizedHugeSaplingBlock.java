package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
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

import java.util.Random;

/**
 * Huge sapling block -- single-block placement that grows into a HUGE tree.
 *
 * V7.0: two-stage growth via metadata bit 8. In 1.14.4+, this is a
 * BooleanProperty READY on the blockstate (per-position, not per-class).
 */
public class ParameterizedHugeSaplingBlock extends BushBlock implements IGrowable {

    public static final BooleanProperty READY = BooleanProperty.create("ready");

    private final TreeDefinition normalTree;
    private final TreeDefinition hugeTree;

    /**
     * @param normalTree The NORMAL shape tree definition for this family
     *                   (used to find log/leaf blocks and family identity)
     * @param hugeTree   The HUGE shape tree definition (used for generation)
     */
    public ParameterizedHugeSaplingBlock(TreeDefinition normalTree, TreeDefinition hugeTree) {
        super(Block.Properties.create(Material.PLANTS)
            .doesNotBlockMovement()
            .sound(SoundType.PLANT)
            .tickRandomly());
        this.normalTree = normalTree;
        this.hugeTree = hugeTree;
        this.setDefaultState(this.stateContainer.getBaseState().with(READY, false));
    }

    @Override
    protected void fillStateContainer(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(READY);
    }

    public TreeDefinition getNormalTree() { return normalTree; }
    public TreeDefinition getHugeTree() { return hugeTree; }

    /**
     * Tick behavior matching original V7.0 two-stage growth.
     * Stage 1: on 1-in-7 random tick, set readyToGrow flag.
     * Stage 2: on next 1-in-7 random tick, generate the huge tree.
     */
    @Override
    public void tick(BlockState state, net.minecraft.world.server.ServerWorld world, BlockPos pos, Random rand) {
        {
            super.tick(state, world, pos, rand);
            if (world.getLight(pos.up()) >= 9 && rand.nextInt(7) == 0) {
                if (!state.get(READY)) {
                    world.setBlockState(pos, state.with(READY, true), 4);
                } else {
                    growTree(world, pos, state, rand);
                }
            }
        }
    }

    private void growTree(World world, BlockPos pos, BlockState state, Random rand) {
        world.removeBlock(pos, false);
        ParameterizedTreeGenerator gen = new ParameterizedTreeGenerator(hugeTree);
        if (!gen.generateTree(world, rand, pos)) {
            world.setBlockState(pos, state.with(READY, false));
        }
    }

    // IGrowable: bonemeal bypasses the two-stage delay
    @Override
    public boolean canGrow(IBlockReader world, BlockPos pos, BlockState state, boolean isClient) {
        return true;
    }

    @Override
    public boolean canUseBonemeal(World world, Random rand, BlockPos pos, BlockState state) {
        return rand.nextFloat() < 0.45f;
    }

    @Override
    public void grow(net.minecraft.world.server.ServerWorld world, Random rand, BlockPos pos, BlockState state) {
        growTree(world, pos, state, rand);
    }
}
