package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.block.BlockLog;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.StatCollector;
import net.minecraft.world.IBlockAccess;

/**
 * One log block class for all tree color variants.
 *
 * In 1.9.4, textures are handled via JSON model files.
 * Color tinting is handled via IBlockColor registered in ClientProxy.
 *
 * Block state uses BlockLog.LOG_AXIS (x/y/z/none) for orientation,
 * matching vanilla BlockOldLog/BlockNewLog patterns. The blockstate JSON
 * must define variants for axis=y, axis=x, axis=z, and axis=none.
 */
public class ParameterizedLogBlock extends BlockLog {

    private final TreeDefinition tree;

    public ParameterizedLogBlock(TreeDefinition tree) {
        super();
        this.tree = tree;
        String baseName = tree.id().replace("bicbiome:", "").replace("_tree", "");
        this.setUnlocalizedName(baseName + "_log");
        this.setDefaultState(this.blockState.getBaseState().withProperty(LOG_AXIS, BlockLog.EnumAxis.Y));
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, new IProperty[] {LOG_AXIS});
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        IBlockState state = this.getDefaultState();
        switch (meta & 12) {
            case 0:
                state = state.withProperty(LOG_AXIS, BlockLog.EnumAxis.Y);
                break;
            case 4:
                state = state.withProperty(LOG_AXIS, BlockLog.EnumAxis.X);
                break;
            case 8:
                state = state.withProperty(LOG_AXIS, BlockLog.EnumAxis.Z);
                break;
            default:
                state = state.withProperty(LOG_AXIS, BlockLog.EnumAxis.NONE);
                break;
        }
        return state;
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        switch ((BlockLog.EnumAxis) state.getValue(LOG_AXIS)) {
            case X:
                return 4;
            case Y:
                return 0;
            case Z:
                return 8;
            default:
                return 12;
        }
    }

    @Override
    protected ItemStack createStackedBlock(IBlockState state) {
        return new ItemStack(Item.getItemFromBlock(this));
    }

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
     * Returns the tint color for this log block.
     * Called by IBlockColor registration in ClientProxy (1.9.4+).
     */
    public int getTintColor() {
        if (tree.isTinted()) {
            return tree.tintColor();
        }
        return 0xFFFFFF;
    }

    /**
     * Returns the vanilla tree type for this log block, or null if custom-textured.
     * Used by TintedBlockModelLoader to select the correct vanilla texture.
     */
    public String getVanillaTreeType() {
        return tree.vanillaTreeType();
    }

    /**
     * Constructs a localized display name.
     *
     * For tinted vanilla tree blocks (vanillaTreeType set): composes the name from
     * our translated color key + vanilla's translated log name. E.g., in English:
     *   bicbiomecraft.color.blue ("Blue") + tile.log.spruce.name ("Spruce Wood")
     *   = "Blue Spruce Wood"
     * This localizes automatically because both parts reference upstream translations.
     *
     * For custom-textured blocks (tung, nether, etc.): falls through to the standard
     * I18n lookup which uses our lang file entries (tile.tung_log.name=Tung Log).
     */
    @Override
    @SuppressWarnings("deprecation")
    public String getLocalizedName() {
        // Tinted vanilla blocks: compose from vanilla color + vanilla log name
        String vanillaType = tree.vanillaTreeType();
        if (vanillaType != null && tree.isTinted()) {
            String colorName = StatCollector.translateToLocal(getColorKeyFromTint(tree.tintColor())).trim();
            String vanillaLogName = StatCollector.translateToLocal("tile.log." + vanillaType + ".name").trim();
            return colorName + " " + vanillaLogName;
        }
        // Color blocks (purple, white, yellow): compose "{Color} Oak Wood"
        // Theme blocks (glass, nether, tung): fall through to lang file ("Glass Log" etc.)
        String colorKey = getCustomBlockColorKey();
        if (colorKey != null) {
            String name = StatCollector.translateToLocal(colorKey).trim();
            return name + " " + StatCollector.translateToLocal("tile.log.oak.name").trim();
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

    public TreeDefinition getTree() {
        return tree;
    }
}
