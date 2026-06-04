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
import net.minecraft.world.IBlockAccess;

/**
 * One log block class for all tree color variants.
 *
 * In 1.8.9, textures are handled via JSON model files in
 * assets/bicbiomecraft/blockstates/ and models/block/.
 * Color tinting is handled via colorMultiplier.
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

    public TreeDefinition getTree() {
        return tree;
    }
}
