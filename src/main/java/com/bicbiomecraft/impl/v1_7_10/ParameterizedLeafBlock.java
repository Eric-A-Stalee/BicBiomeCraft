package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.StatCollector;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One leaf block class for all 6 tree color variants.
 * Migrated from 1.7.10 to 1.8.9: BlockPos, IBlockState, EnumParticleTypes.
 */
public class ParameterizedLeafBlock extends Block implements IShearable {

    private final TreeDefinition tree;

    private int[] leafDecayCache;

    public ParameterizedLeafBlock(TreeDefinition tree) {
        super(Material.leaves);
        this.tree = tree;
        String baseName = tree.id().replace("bicbiome:", "").replace("_tree", "");
        this.setUnlocalizedName(baseName + "_leaf");
        this.setStepSound(soundTypeGrass);
    }

    // -------------------------------------------------------------------------
    // Tint support
    // -------------------------------------------------------------------------

    @Override
    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess world, BlockPos pos, int renderPass) {
        if (tree.isTinted()) {
            return tree.tintColor();
        }
        return 0xFFFFFF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderColor(IBlockState state) {
        if (tree.isTinted()) {
            return tree.tintColor();
        }
        return 0xFFFFFF;
    }

    /**
     * Returns the tint color for this leaf block.
     * Called by IBlockColor registration in ClientProxy (1.9.4+).
     */
    public int getTintColor() {
        if (tree.isTinted()) {
            return tree.tintColor();
        }
        return 0xFFFFFF;
    }

    /**
     * Returns the vanilla tree type for this leaf block, or null if custom-textured.
     * Used by TintedBlockModelLoader to select the correct vanilla texture.
     */
    public String getVanillaTreeType() {
        return tree.vanillaTreeType();
    }

    /**
     * Constructs a localized display name.
     *
     * For tinted vanilla tree blocks (vanillaTreeType set): composes the name from
     * our translated color key + vanilla's translated leaves name. E.g., in English:
     *   bicbiomecraft.color.blue ("Blue") + tile.leaves.spruce.name ("Spruce Leaves")
     *   = "Blue Spruce Leaves"
     * This localizes automatically because both parts reference upstream translations.
     *
     * For custom-textured blocks (tung, nether, etc.): falls through to the standard
     * I18n lookup which uses our lang file entries (tile.tung_leaf.name=Tung Leaves).
     */
    @Override
    @SuppressWarnings("deprecation")
    public String getLocalizedName() {
        // Tinted vanilla blocks: compose from vanilla color + vanilla leaf name
        String vanillaType = tree.vanillaTreeType();
        if (vanillaType != null && tree.isTinted()) {
            String colorName = StatCollector.translateToLocal(getColorKeyFromTint(tree.tintColor())).trim();
            String vanillaLeafName = StatCollector.translateToLocal("tile.leaves." + vanillaType + ".name").trim();
            return colorName + " " + vanillaLeafName;
        }
        // Color blocks (purple, white, yellow): compose "{Color} Oak Leaves"
        // Theme blocks (glass, nether, tung): fall through to lang file
        String colorKey = getCustomBlockColorKey();
        if (colorKey != null) {
            String name = StatCollector.translateToLocal(colorKey).trim();
            return name + " " + StatCollector.translateToLocal("tile.leaves.oak.name").trim();
        }
        return super.getLocalizedName();
    }

    private String getCustomBlockColorKey() {
        String id = tree.id();
        if (id.contains("purple")) return "item.fireworksCharge.purple";
        if (id.contains("white"))  return "item.fireworksCharge.white";
        if (id.contains("yellow")) return "item.fireworksCharge.yellow";
        return null;
    }

    private static String getColorKeyFromTint(int tint) {
        switch (tint) {
            case 0xAA00FF: return "item.fireworksCharge.purple";
            case 0xEEEEFF: return "item.fireworksCharge.white";
            case 0xFFFF00: return "item.fireworksCharge.yellow";
            case 0x4488FF: return "item.fireworksCharge.blue";
            case 0x66CC00: return "item.fireworksCharge.green";
            case 0xFF8800: return "item.fireworksCharge.orange";
            case 0xCC3300: return "item.fireworksCharge.red";
            default:       return "item.fireworksCharge.white";
        }
    }

    // -------------------------------------------------------------------------
    // Leaf properties
    // -------------------------------------------------------------------------

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public EnumWorldBlockLayer getBlockLayer() {
        return EnumWorldBlockLayer.CUTOUT_MIPPED;
    }

    @Override
    public boolean isLeaves(IBlockAccess world, BlockPos pos) {
        return true;
    }

    public boolean isShearable(ItemStack item, IBlockAccess world, BlockPos pos) {
        return true;
    }

    public List<ItemStack> onSheared(ItemStack item, IBlockAccess world, BlockPos pos, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        drops.add(new ItemStack(this, 1, 0));
        return drops;
    }

    // -------------------------------------------------------------------------
    // Decay
    // -------------------------------------------------------------------------

    @Override
    public void beginLeavesDecay(World world, BlockPos pos) {
        // In 1.8.9, leaf decay is handled differently via BlockLeaves.
        // Since we extend Block directly, we handle it manually.
        // Mark the block for update to trigger decay check.
        world.markBlockForUpdate(pos);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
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
                    Block b = world.getBlockState(checkPos).getBlock();
                    int idx = (dx + half) * area + (dy + half) * width + (dz + half);
                    if (b.canSustainLeaves(world, checkPos)) {
                        leafDecayCache[idx] = 0;
                        hasLog = true;
                    } else if (b.isLeaves(world, checkPos)) {
                        leafDecayCache[idx] = -2;
                    } else {
                        leafDecayCache[idx] = -1;
                    }
                }
            }
        }

        if (!hasLog) {
            // No log found in range, destroy this leaf
            this.dropBlockAsItemWithChance(world, pos, state, 1.0F, 0);
            world.setBlockToAir(pos);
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
            this.dropBlockAsItemWithChance(world, pos, state, 1.0F, 0);
            world.setBlockToAir(pos);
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
    // -------------------------------------------------------------------------

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        Block sapling = ModBlocks.get(tree.saplingId());
        return sapling != null ? Item.getItemFromBlock(sapling) : Item.getItemFromBlock(this);
    }

    @Override
    public int quantityDropped(Random rand) {
        return rand.nextInt(20) == 0 ? 1 : 0;
    }

    // -------------------------------------------------------------------------
    // Visual — drip particles
    // -------------------------------------------------------------------------

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, BlockPos pos, IBlockState state, Random rand) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (world.isRaining()
                && !world.getBlockState(pos.down()).getBlock().getMaterial().isSolid()
                && rand.nextInt(15) == 1) {
            world.spawnParticle(EnumParticleTypes.DRIP_WATER,
                    x + rand.nextFloat(), y - 0.05D, z + rand.nextFloat(),
                    0.0D, 0.0D, 0.0D);
        }
        if (tree.id().contains("nether")) {
            if (rand.nextInt(4) == 0) {
                world.spawnParticle(EnumParticleTypes.FLAME,
                        x + rand.nextFloat(), y + 1.2F, z + rand.nextFloat(),
                        0.0D, 0.0D, 0.0D);
            }
            if (rand.nextInt(4) == 0) {
                world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL,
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
