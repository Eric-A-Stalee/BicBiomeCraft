package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;

import java.util.Random;

/**
 * Sapling block for all tree color variants.
 *
 * Extends BlockBush for basic plant behaviour (can only be placed on
 * valid soil, breaks when support is removed). Implements IGrowable
 * for bone-meal growth acceleration.
 *
 * Each sapling instance is linked to a TreeDefinition so it knows
 * which tree to generate when grown.
 */
public class ParameterizedSaplingBlock extends BlockBush implements IGrowable {

    private final TreeDefinition tree;

    public ParameterizedSaplingBlock(TreeDefinition tree) {
        super();
        this.tree = tree;
        String baseName = tree.id().replace("bicbiome:", "").replace("_tree", "");
        this.setUnlocalizedName(baseName + "_sapling");
        this.setSoundType(SoundType.PLANT);
    }

    // -------------------------------------------------------------------------
    // Growth
    // -------------------------------------------------------------------------

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (!world.isRemote) {
            super.updateTick(world, pos, state, rand);
            if (world.getLightFromNeighbors(pos.up()) >= 9 && rand.nextInt(7) == 0) {
                grow(world, rand, pos, state);
            }
        }
    }

    // IGrowable — bone meal support
    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return true;
    }

    @Override
    public boolean canUseBonemeal(World world, Random rand, BlockPos pos, IBlockState state) {
        return world.rand.nextFloat() < 0.45D;
    }

    @Override
    public void grow(World world, Random rand, BlockPos pos, IBlockState state) {
        if (world.isRemote) return;

        // Remove the sapling before generating the tree
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 4);

        WorldGenAbstractTree generator = new ParameterizedTreeGenerator(tree);
        if (!generator.generate(world, rand, pos)) {
            // Restore sapling if tree generation failed
            world.setBlockState(pos, state, 4);
        }
    }

    // -------------------------------------------------------------------------
    // Soil validation — matches ParameterizedTreeGenerator.isSoilBlock()
    // -------------------------------------------------------------------------

    @Override
    protected boolean canSustainBush(IBlockState state) {
        return state.getBlock() == Blocks.GRASS
            || state.getBlock() == Blocks.DIRT
            || state.getBlock() == Blocks.NETHERRACK
            || state.getBlock() == Blocks.SOUL_SAND
            || state.getBlock() == Blocks.MYCELIUM
            || state.getBlock() == Blocks.QUARTZ_BLOCK
            || state.getBlock() == Blocks.GLASS
            || state.getBlock() == Blocks.SAND
            || state.getBlock() == Blocks.SANDSTONE;
    }

    // -------------------------------------------------------------------------
    // Tint support
    // -------------------------------------------------------------------------

    /**
     * Returns the tint color for this sapling block.
     * Called by IBlockColor registration in ClientProxy.
     */
    public int getTintColor() {
        if (tree.isTinted()) {
            return tree.tintColor();
        }
        return 0xFFFFFF;
    }

    public TreeDefinition getTree() {
        return tree;
    }
}
