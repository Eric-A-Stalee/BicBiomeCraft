package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.BlockLog;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;

/**
 * One log block class for all 6 tree color variants.
 * Consolidated from: BlockTungLog, BlockNetherLog, BlockGlassLog, BlockPurpleLog,
 *   BlockWhiteLog, BlockYellowLog
 *
 * Overrides registerBlockIcons to provide side and top textures, matching
 * the reference pattern (Tunglog.java, Whitelog.java, etc.).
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

        // Derive texture resource names from the tree color.
        // Maps to assets/bicbiomecraft/textures/blocks/<name>.png
        // e.g. tung -> tunglog_side, tunglog_top
        //      glass -> glassleaf (side), glasslog_top (top) — matching reference Glasslog.java
        if (baseName.equals("glass")) {
            this.sideTextureName = "bicbiomecraft:glassleaf";
            this.topTextureName = "bicbiomecraft:glasslog_top";
        } else {
            this.sideTextureName = "bicbiomecraft:" + baseName + "log_side";
            this.topTextureName = "bicbiomecraft:" + baseName + "log_top";
        }
    }

    /**
     * Register side and top/bottom icons for this log block.
     * BlockLog stores icons in:
     *   field_150167_a[0..3] — side icons per metadata (we use one for all)
     *   field_150166_b[0..3] — top icons per metadata
     *
     * The fields are protected arrays defined in BlockLog:
     *   field_150167_a = side icon array
     *   field_150166_b = top icon array
     *
     * However in Forge 1.7.10 MCP mappings these are accessible as:
     *   this.blockIcon — default side
     *   this.field_150167_a — side icons (may not exist in all mappings)
     *
     * The safest approach mirrors the reference exactly: set blockIcon for side,
     * and the two rotated-pillar fields for top/bottom.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        // blockIcon is used for the side texture
        this.blockIcon = register.registerIcon(sideTextureName);
        // field_150167_a = side icons array (from BlockLog)
        this.field_150167_a = new IIcon[1];
        this.field_150167_a[0] = this.blockIcon;
        // field_150166_b = top icons array (from BlockLog)
        this.field_150166_b = new IIcon[1];
        this.field_150166_b[0] = register.registerIcon(topTextureName);
    }

    /**
     * Override to return the single top icon regardless of metadata,
     * preventing ArrayIndexOutOfBoundsException from metadata > 0.
     */
    @Override
    @SideOnly(Side.CLIENT)
    protected IIcon getTopIcon(int meta) {
        return this.field_150166_b[0];
    }

    /**
     * Override to return the single side icon regardless of metadata.
     */
    @Override
    @SideOnly(Side.CLIENT)
    protected IIcon getSideIcon(int meta) {
        return this.field_150167_a[0];
    }

    public TreeDefinition getTree() {
        return tree;
    }
}
