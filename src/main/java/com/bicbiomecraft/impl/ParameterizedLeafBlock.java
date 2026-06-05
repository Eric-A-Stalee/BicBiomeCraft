package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Particles;
import net.minecraft.item.ItemStack;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.IItemProvider;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.IWorld;
import net.minecraft.world.IWorldReaderBase;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One leaf block class for all tree color variants.
 *
 * Migrated to 1.13.2:
 * - Block constructor takes Block.Properties instead of Material
 * - isOpaqueCube is now final, use Properties instead
 * - randomDisplayTick -> animateTick
 * - updateTick -> tick
 * - getItemDropped returns IItemProvider
 * - quantityDropped signature: (IBlockState, Random)
 * - setBlockToAir -> world.removeBlock(pos)
 * - dropBlockAsItemWithChance signature changed
 * - isLeaves/canSustainLeaves replaced by tag checks (BlockTags.LOGS/LEAVES)
 * - IShearable.onSheared takes IWorld instead of IBlockReader
 * - beginLeavesDecay removed
 * - getBlockLayer/isOpaqueCube replaced by Block.Properties
 */
public class ParameterizedLeafBlock extends Block implements IShearable {

    private final TreeDefinition tree;

    private int[] leafDecayCache;

    public ParameterizedLeafBlock(TreeDefinition tree) {
        super(Block.Properties.create(Material.LEAVES)
            .hardnessAndResistance(0.2F)
            .sound(SoundType.PLANT)
            .needsRandomTick());
        this.tree = tree;
    }

    // -------------------------------------------------------------------------
    // Tint support
    // -------------------------------------------------------------------------

    public int getTintColor() {
        if (tree.isTinted()) {
            return tree.tintColor();
        }
        return 0xFFFFFF;
    }

    public String getVanillaTreeType() {
        return tree.vanillaTreeType();
    }

    // -------------------------------------------------------------------------
    // Render layer
    // -------------------------------------------------------------------------

    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    // -------------------------------------------------------------------------
    // Shearing
    // -------------------------------------------------------------------------

    @Override
    public boolean isShearable(ItemStack item, net.minecraft.world.IWorldReader world, BlockPos pos) {
        return true;
    }

    @Override
    public List<ItemStack> onSheared(ItemStack item, IWorld world, BlockPos pos, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        drops.add(new ItemStack(this));
        return drops;
    }

    // -------------------------------------------------------------------------
    // Decay -- simplified for 1.13.2, using tag checks instead of removed methods
    // -------------------------------------------------------------------------

    @Override
    public void tick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (world.isRemote) return;

        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();

        final int reach  = 4;
        final int width  = 32;
        final int area   = width * width;
        final int half   = width / 2;
        final int span   = reach + 1;

        if (leafDecayCache == null) {
            leafDecayCache = new int[width * width * width];
        }

        BlockPos min = pos.add(-span, -span, -span);
        BlockPos max = pos.add(span, span, span);
        if (!world.isAreaLoaded(min, max)) {
            return;
        }

        boolean hasLog = false;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dy = -reach; dy <= reach; dy++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    BlockPos checkPos = new BlockPos(x + dx, y + dy, z + dz);
                    IBlockState checkState = world.getBlockState(checkPos);
                    Block b = checkState.getBlock();
                    int idx = (dx + half) * area + (dy + half) * width + (dz + half);
                    // In 1.13.2, use tag checks instead of canSustainLeaves/isLeaves
                    if (checkState.isIn(BlockTags.LOGS) || b instanceof ParameterizedLogBlock) {
                        leafDecayCache[idx] = 0;
                        hasLog = true;
                    } else if (checkState.isIn(BlockTags.LEAVES) || b instanceof ParameterizedLeafBlock) {
                        leafDecayCache[idx] = -2;
                    } else {
                        leafDecayCache[idx] = -1;
                    }
                }
            }
        }

        if (!hasLog) {
            dropBlockAsItemWithChance(state, world, pos, 1.0F, 0);
            world.removeBlock(pos);
            return;
        }

        for (int dist = 1; dist <= reach; dist++) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dy = -reach; dy <= reach; dy++) {
                    for (int dz = -reach; dz <= reach; dz++) {
                        int idx = (dx + half) * area + (dy + half) * width + (dz + half);
                        if (leafDecayCache[idx] == dist - 1) {
                            tryPropagate(leafDecayCache, dx - 1, dy, dz, half, area, width, dist);
                            tryPropagate(leafDecayCache, dx + 1, dy, dz, half, area, width, dist);
                            tryPropagate(leafDecayCache, dx, dy - 1, dz, half, area, width, dist);
                            tryPropagate(leafDecayCache, dx, dy + 1, dz, half, area, width, dist);
                            tryPropagate(leafDecayCache, dx, dy, dz - 1, half, area, width, dist);
                            tryPropagate(leafDecayCache, dx, dy, dz + 1, half, area, width, dist);
                        }
                    }
                }
            }
        }

        int centerVal = leafDecayCache[half * area + half * width + half];
        if (centerVal < 0) {
            dropBlockAsItemWithChance(state, world, pos, 1.0F, 0);
            world.removeBlock(pos);
        }
    }

    private static void tryPropagate(int[] cache, int dx, int dy, int dz,
                                     int half, int area, int width, int dist) {
        int idx = (dx + half) * area + (dy + half) * width + (dz + half);
        if (idx >= 0 && idx < cache.length && cache[idx] == -2) {
            cache[idx] = dist;
        }
    }

    // -------------------------------------------------------------------------
    // Drop behaviour (1.13.2: getItemDropped returns IItemProvider)
    // -------------------------------------------------------------------------

    @Override
    public IItemProvider getItemDropped(IBlockState state, World world, BlockPos pos, int fortune) {
        Block sapling = ModBlocks.get(tree.saplingId());
        return sapling != null ? sapling : this;
    }

    @Override
    public int quantityDropped(IBlockState state, Random rand) {
        return rand.nextInt(20) == 0 ? 1 : 0;
    }

    // -------------------------------------------------------------------------
    // Visual -- drip particles (1.13.2: animateTick replaces randomDisplayTick)
    // -------------------------------------------------------------------------

    @Override
    @OnlyIn(Dist.CLIENT)
    public void animateTick(IBlockState state, World world, BlockPos pos, Random rand) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (world.isRaining()
                && !world.getBlockState(pos.down()).getMaterial().isSolid()
                && rand.nextInt(15) == 1) {
            world.addParticle(Particles.DRIPPING_WATER, false,
                    x + rand.nextFloat(), y - 0.05D, z + rand.nextFloat(),
                    0.0D, 0.0D, 0.0D);
        }
        if (tree.id().contains("nether")) {
            if (rand.nextInt(4) == 0) {
                world.addParticle(Particles.FLAME, false,
                        x + rand.nextFloat(), y + 1.2F, z + rand.nextFloat(),
                        0.0D, 0.0D, 0.0D);
            }
            if (rand.nextInt(4) == 0) {
                world.addParticle(Particles.SMOKE, false,
                        x + rand.nextFloat(), y + 1.2F, z + rand.nextFloat(),
                        0.0D, 0.0D, 0.0D);
            }
        }
    }

    // -------------------------------------------------------------------------

    public TreeDefinition getTree() {
        return tree;
    }
}
