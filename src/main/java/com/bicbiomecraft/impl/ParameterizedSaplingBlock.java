package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.block.Block;
import net.minecraft.block.BushBlock;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import java.util.Random;

/**
 * Sapling block for all tree variants.
 *
 * Migrated to 1.15.2:
 * - tick() takes ServerWorld instead of World
 * - IGrowable.grow() takes ServerWorld instead of World
 * - IGrowable.canUseBonemeal() takes World (unchanged)
 */
public class ParameterizedSaplingBlock extends BushBlock implements IGrowable {

    private final TreeDefinition tree;

    public ParameterizedSaplingBlock(TreeDefinition tree) {
        super(Block.Properties.create(Material.PLANTS)
            .doesNotBlockMovement()
            .sound(SoundType.PLANT)
            .tickRandomly());
        this.tree = tree;
    }

    public TreeDefinition getTree() { return tree; }

    public int getTintColor() {
        if (tree.tintColor() != 0) return tree.tintColor();
        return ZoneType.colorForFamily(tree.id());
    }

    public String getVanillaTreeType() {
        return tree.vanillaTreeType();
    }

    // 1.15.2: tick() takes ServerWorld instead of World
    @Override
    public void tick(BlockState state, ServerWorld world, BlockPos pos, Random rand) {
        if (!world.isRemote) {
            super.tick(state, world, pos, rand);
            if (world.getLight(pos.up()) >= 9 && rand.nextInt(7) == 0) {
                growTree(world, pos, rand);
            }
        }
    }

    private void growTree(World world, BlockPos pos, Random rand) {
        world.removeBlock(pos, false);
        ParameterizedTreeGenerator gen = new ParameterizedTreeGenerator(tree);
        if (!gen.generateTree(world, rand, pos)) {
            world.setBlockState(pos, this.getDefaultState());
        }
    }

    // IGrowable: canGrow takes IBlockReader
    @Override
    public boolean canGrow(IBlockReader world, BlockPos pos, BlockState state, boolean isClient) {
        return true;
    }

    @Override
    public boolean canUseBonemeal(World world, Random rand, BlockPos pos, BlockState state) {
        return rand.nextFloat() < 0.45f;
    }

    // 1.15.2: grow() takes ServerWorld instead of World
    @Override
    public void grow(ServerWorld world, Random rand, BlockPos pos, BlockState state) {
        growTree(world, pos, rand);
    }
}
