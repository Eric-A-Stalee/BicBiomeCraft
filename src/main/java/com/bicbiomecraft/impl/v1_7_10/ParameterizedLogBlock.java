package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.BlockLog;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

/**
 * One log block class for all tree color variants.
 *
 * Trees with tintColor=0 use custom mod textures (the original 6 colors).
 * Trees with tintColor!=0 use vanilla birch log textures with a color multiplier,
 * producing tinted wood without requiring custom texture assets. This approach
 * inherits texture pack changes automatically.
 */
public class ParameterizedLogBlock extends BlockLog {

    private final TreeDefinition tree;
    private final String sideTextureName;
    private final String topTextureName;

    public ParameterizedLogBlock(TreeDefinition tree) {
        super();
        this.tree = tree;
        String baseName = tree.id().replace("bicbiome:", "").replace("_tree", "");
        this.setBlockName(baseName + "_log");

        if (tree.isTinted()) {
            this.sideTextureName = "log_oak";
            this.topTextureName = "log_oak_top";
        } else if (baseName.equals("glass")) {
            this.sideTextureName = "bicbiomecraft:glassleaf";
            this.topTextureName = "bicbiomecraft:glasslog_top";
        } else {
            this.sideTextureName = "bicbiomecraft:" + baseName + "log_side";
            this.topTextureName = "bicbiomecraft:" + baseName + "log_top";
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        this.blockIcon = register.registerIcon(sideTextureName);
        this.field_150167_a = new IIcon[1];
        this.field_150167_a[0] = this.blockIcon;
        this.field_150166_b = new IIcon[1];
        this.field_150166_b[0] = register.registerIcon(topTextureName);
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected IIcon getTopIcon(int meta) {
        return this.field_150166_b[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected IIcon getSideIcon(int meta) {
        return this.field_150167_a[0];
    }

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

    public TreeDefinition getTree() {
        return tree;
    }
}
