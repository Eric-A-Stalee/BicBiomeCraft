package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraftforge.event.terraingen.TerrainGen;

import java.util.Random;

public class ParameterizedSaplingBlock extends BlockBush implements IGrowable {

    private final TreeDefinition tree;

    public ParameterizedSaplingBlock(TreeDefinition tree) {
        super();
        this.tree = tree;
        String baseName = tree.id().replace("bicbiome:", "").replace("_tree", "");
        this.setUnlocalizedName(baseName + "_sapling");
        this.setTickRandomly(true);
    }

    public TreeDefinition getTree() { return tree; }

    public int getTintColor() {
        // All saplings are tinted — no custom sapling textures exist.
        // Tinted trees already have the correct color. Custom trees
        // use their zone's characteristic color.
        if (tree.tintColor() != 0) return tree.tintColor();
        return ZoneType.colorForFamily(tree.id());
    }

    public String getVanillaTreeType() {
        return tree.vanillaTreeType();
    }

    /**
     * Constructs a localized display name using the client-side I18n which
     * loads mod lang files via the resource pack system. The deprecated
     * server-side I18n (net.minecraft.util.text.translation.I18n) does NOT
     * load mod lang files on the client, so custom keys like
     * "bicbiomecraft.color.tung" would be returned as raw strings.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public String getLocalizedName() {
        String vanillaType = tree.vanillaTreeType();
        if (vanillaType != null && tree.isTinted()) {
            String colorName = I18n.format(getColorKeyFromTint(tree.tintColor())).trim();
            String vanillaSaplingName = I18n.format("tile.sapling." + vanillaType + ".name").trim();
            return colorName + " " + vanillaSaplingName;
        }
        String colorKey = getCustomBlockColorKey();
        if (colorKey != null) {
            String name = I18n.format(colorKey).trim();
            if (isThemeBlock()) {
                return name + " " + I18n.format("bicbiomecraft.blocktype.sapling").trim();
            }
            return name + " " + I18n.format("tile.sapling.oak.name").trim();
        }
        return super.getLocalizedName();
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (!world.isRemote) {
            super.updateTick(world, pos, state, rand);
            if (world.getLightFromNeighbors(pos.up()) >= 9 && rand.nextInt(7) == 0) {
                growTree(world, pos, rand);
            }
        }
    }

    private void growTree(World world, BlockPos pos, Random rand) {
        if (!TerrainGen.saplingGrowTree(world, rand, pos)) return;
        world.setBlockToAir(pos);
        WorldGenAbstractTree gen = new ParameterizedTreeGenerator(tree);
        if (!gen.generate(world, rand, pos)) {
            world.setBlockState(pos, this.getDefaultState());
        }
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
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

    private String getCustomBlockColorKey() {
        String id = tree.id();
        if (id.contains("tung"))   return "bicbiomecraft.color.tung";
        if (id.contains("nether")) return "bicbiomecraft.color.nether";
        if (id.contains("glass"))  return "bicbiomecraft.color.glass";
        if (id.contains("purple")) return "item.fireworksCharge.purple";
        if (id.contains("white"))  return "item.fireworksCharge.white";
        if (id.contains("yellow")) return "item.fireworksCharge.yellow";
        return null;
    }

    private boolean isThemeBlock() {
        String id = tree.id();
        return id.contains("glass") || id.contains("nether") || id.contains("tung");
    }
}
