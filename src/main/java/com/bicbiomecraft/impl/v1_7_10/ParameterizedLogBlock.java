package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.block.BlockLog;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;

/**
 * One log block class for all tree color variants.
 *
 * In 1.8.9, textures are handled via JSON model files in
 * assets/bicbiomecraft/blockstates/ and models/block/.
 * Color tinting is handled via colorMultiplier.
 */
public class ParameterizedLogBlock extends BlockLog {

    private final TreeDefinition tree;

    public ParameterizedLogBlock(TreeDefinition tree) {
        super();
        this.tree = tree;
        String baseName = tree.id().replace("bicbiome:", "").replace("_tree", "");
        this.setUnlocalizedName(baseName + "_log");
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
