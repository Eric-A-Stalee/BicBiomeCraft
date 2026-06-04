package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;

import java.util.ArrayList;
import java.util.Random;

/**
 * One leaf block class for all 6 tree color variants.
 * Consolidated from: TungLeaf, NetherLeaf, GlassLeaf, PurpleLeaf, WhiteLeaf, YellowLeaf
 *
 * Implements leaf behaviour by extending Block directly (matching TungLeaf in the
 * reference, which also extends Block rather than BlockLeaves) and replicating the
 * decay, drip-water particles, and shearing from that reference class.
 */
public class ParameterizedLeafBlock extends Block implements IShearable {

    private final TreeDefinition tree;

    // Reused across updateTick calls, allocated lazily — matches the
    // field_150128_a pattern in TungLeaf.
    private int[] leafDecayCache;

    public ParameterizedLeafBlock(TreeDefinition tree) {
        super(Material.leaves);
        this.tree = tree;
        String baseName = tree.id().replace("bicbiome:", "").replace("_tree", "");
        this.setBlockName(baseName + "_leaf");
        this.setStepSound(soundTypeGrass);

        if (tree.isTinted()) {
            this.setBlockTextureName("leaves_oak");
        } else if (baseName.equals("white")) {
            this.setBlockTextureName("bicbiomecraft:leafwhite");
        } else {
            this.setBlockTextureName("bicbiomecraft:" + baseName + "leaf");
        }
    }

    // -------------------------------------------------------------------------
    // Tint support
    // -------------------------------------------------------------------------

    @Override
    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        if (tree.isTinted()) {
            return tree.tintColor();
        }
        return 0xFFFFFF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderColor(int meta) {
        if (tree.isTinted()) {
            return tree.tintColor();
        }
        return 0xFFFFFF;
    }

    // -------------------------------------------------------------------------
    // Leaf properties
    // -------------------------------------------------------------------------

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean isLeaves(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    public boolean isShearable(ItemStack item, IBlockAccess world, int x, int y, int z) {
        return true;
    }

    public ArrayList<ItemStack> onSheared(ItemStack item, IBlockAccess world, int x, int y, int z, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        drops.add(new ItemStack(this, 1, world.getBlockMetadata(x, y, z)));
        return drops;
    }

    // -------------------------------------------------------------------------
    // Decay — mirrors TungLeaf.updateTick / beginLeavesDecay
    // -------------------------------------------------------------------------

    @Override
    public void beginLeavesDecay(World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        if ((meta & 8) == 0) {
            world.setBlockMetadataWithNotify(x, y, z, meta | 8, 4);
        }
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) {
        if (world.isRemote) return;

        int meta = world.getBlockMetadata(x, y, z);
        if ((meta & 8) == 0 || (meta & 4) != 0) return;

        final int reach  = 4;
        final int width  = 32;
        final int area   = width * width;
        final int half   = width / 2;
        final int span   = reach + 1;

        if (leafDecayCache == null) {
            leafDecayCache = new int[width * width * width];
        }

        if (!world.checkChunksExist(x - span, y - span, z - span, x + span, y + span, z + span)) {
            return;
        }

        for (int dx = -reach; dx <= reach; dx++) {
            for (int dy = -reach; dy <= reach; dy++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    Block b = world.getBlock(x + dx, y + dy, z + dz);
                    int idx = (dx + half) * area + (dy + half) * width + (dz + half);
                    if (b.canSustainLeaves(world, x + dx, y + dy, z + dz)) {
                        leafDecayCache[idx] = 0;
                    } else if (b.isLeaves(world, x + dx, y + dy, z + dz)) {
                        leafDecayCache[idx] = -2;
                    } else {
                        leafDecayCache[idx] = -1;
                    }
                }
            }
        }

        // BFS — propagate distance from log-adjacent leaves outward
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
        if (centerVal >= 0) {
            world.setBlockMetadataWithNotify(x, y, z, meta & -9, 4);
        } else {
            dropBlockAsItem(world, x, y, z, meta, 0);
            world.setBlockToAir(x, y, z);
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
    // Drop behaviour — 1-in-20 chance of dropping a sapling, matching TungLeaf
    // -------------------------------------------------------------------------

    @Override
    public int quantityDropped(Random rand) {
        return rand.nextInt(20) == 0 ? 1 : 0;
    }

    // -------------------------------------------------------------------------
    // Visual — drip particles matching TungLeaf.randomDisplayTick
    // -------------------------------------------------------------------------

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random rand) {
        if (world.canLightningStrikeAt(x, y + 1, z)
                && !World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)
                && rand.nextInt(15) == 1) {
            world.spawnParticle("dripWater",
                    x + rand.nextFloat(), y - 0.05D, z + rand.nextFloat(),
                    0.0D, 0.0D, 0.0D);
        }
        if (tree.id().contains("nether")) {
            if (rand.nextInt(4) == 0) {
                world.spawnParticle("flame",
                        x + rand.nextFloat(), y + 1.2F, z + rand.nextFloat(),
                        0.0D, 0.0D, 0.0D);
            }
            if (rand.nextInt(4) == 0) {
                world.spawnParticle("smoke",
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
