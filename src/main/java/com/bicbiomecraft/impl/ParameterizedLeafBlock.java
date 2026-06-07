package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.IItemProvider;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.IWorld;
import net.minecraft.world.IWorldReader;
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
 * - quantityDropped signature: (BlockState, Random)
 * - setBlockToAir -> world.removeBlock(pos, false)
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
            .tickRandomly());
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

    @Override
    public boolean isSolid(BlockState state) {
        return false;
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
    public void tick(BlockState state, World world, BlockPos pos, Random rand) {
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
                    BlockState checkState = world.getBlockState(checkPos);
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
            spawnDrops(state, world, pos);
            world.removeBlock(pos, false);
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
            spawnDrops(state, world, pos);
            world.removeBlock(pos, false);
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
    // Drop behaviour
    //
    // Original V7.0 logic (from BlockTungLeaf.java decompile):
    //   - 20% chance to drop anything (random.nextInt(5) == 0)
    //   - Of those drops: 10% chance it's a huge sapling (random.nextInt(10) == 0)
    //   - Otherwise: drops the normal sapling
    //
    // In 1.14.4, getDrops() is the correct hook for block drops.
    // -------------------------------------------------------------------------

    @Override
    public java.util.List<ItemStack> getDrops(BlockState state,
            net.minecraft.world.storage.loot.LootContext.Builder builder) {
        java.util.List<ItemStack> drops = new java.util.ArrayList<ItemStack>();

        // Use the loot context's random source
        Random rand = builder.getWorld().getRandom();

        // Original V7.0: 20% chance to drop a sapling
        if (rand.nextInt(5) == 0) {
            // Find the normal sapling for this tree family
            Block sapling = null;
            if (tree.saplingId() != null) {
                sapling = ModBlocks.get(tree.saplingId());
            }

            // 10% of sapling drops are huge variant (matches V7.0 exactly)
            if (tree.hugeSaplingId() != null && rand.nextInt(10) == 0) {
                Block hugeSapling = ModBlocks.get(tree.hugeSaplingId());
                if (hugeSapling != null) {
                    drops.add(new ItemStack(hugeSapling));
                    return drops;
                }
            }

            if (sapling != null) {
                drops.add(new ItemStack(sapling));
            }
        }

        return drops;
    }

    // -------------------------------------------------------------------------
    // Visual -- drip particles (1.13.2: animateTick replaces randomDisplayTick)
    // -------------------------------------------------------------------------

    @Override
    @OnlyIn(Dist.CLIENT)
    public void animateTick(BlockState state, World world, BlockPos pos, Random rand) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (world.isRaining()
                && !world.getBlockState(pos.down()).getMaterial().isSolid()
                && rand.nextInt(15) == 1) {
            world.addParticle(ParticleTypes.DRIPPING_WATER, false,
                    x + rand.nextFloat(), y - 0.05D, z + rand.nextFloat(),
                    0.0D, 0.0D, 0.0D);
        }
        if (tree.id().contains("nether")) {
            if (rand.nextInt(4) == 0) {
                world.addParticle(ParticleTypes.FLAME, false,
                        x + rand.nextFloat(), y + 1.2F, z + rand.nextFloat(),
                        0.0D, 0.0D, 0.0D);
            }
            if (rand.nextInt(4) == 0) {
                world.addParticle(ParticleTypes.SMOKE, false,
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
