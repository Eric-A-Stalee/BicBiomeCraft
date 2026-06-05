package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Sapling block for all tree variants.
 *
 * Migrated to 1.13.2:
 * - BlockBush requires Block.Properties
 * - IGrowable.canGrow takes IBlockReader, not World
 * - updateTick -> tick
 * - setBlockToAir -> removeBlock
 * - getLightFromNeighbors -> getLightSubtracted
 * - TerrainGen.saplingGrowTree removed
 * - getLocalizedName removed
 */
public class ParameterizedSaplingBlock extends BlockBush implements IGrowable {

    private final TreeDefinition tree;

    public ParameterizedSaplingBlock(TreeDefinition tree) {
        super(Block.Properties.create(Material.PLANTS)
            .doesNotBlockMovement()
            .sound(SoundType.PLANT)
            .needsRandomTick());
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

    // 1.13.2: tick() replaces updateTick()
    @Override
    public void tick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (!world.isRemote) {
            super.tick(state, world, pos, rand);
            if (world.getLight(pos.up()) >= 9 && rand.nextInt(7) == 0) {
                growTree(world, pos, rand);
            }
        }
    }

    private void growTree(World world, BlockPos pos, Random rand) {
        // TerrainGen.saplingGrowTree removed in 1.13.2
        world.removeBlock(pos);
        ParameterizedTreeGenerator gen = new ParameterizedTreeGenerator(tree);
        if (!gen.generateTree(world, rand, pos)) {
            world.setBlockState(pos, this.getDefaultState());
        }
    }

    // IGrowable: canGrow takes IBlockReader in 1.13.2
    @Override
    public boolean canGrow(IBlockReader world, BlockPos pos, IBlockState state, boolean isClient) {
        return true;
    }

    @Override
    public boolean canUseBonemeal(World world, Random rand, BlockPos pos, IBlockState state) {
        return rand.nextFloat() < 0.45f;
    }

    @Override
    public void grow(World world, Random rand, BlockPos pos, IBlockState state) {
        growTree(world, pos, rand);
    }
}
