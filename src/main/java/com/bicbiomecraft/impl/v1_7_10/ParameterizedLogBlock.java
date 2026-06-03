package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.block.BlockLog;

/**
 * One log block class for all 6 tree color variants.
 * Consolidated from: BlockTungLog, BlockNetherLog, BlockGlassLog, BlockPurpleLog,
 *   BlockWhiteLog, BlockYellowLog
 */
public class ParameterizedLogBlock extends BlockLog {

    private final TreeDefinition tree;

    public ParameterizedLogBlock(TreeDefinition tree) {
        super();
        this.tree = tree;
        String baseName = tree.id().replace("bicbiome:", "").replace("_tree", "");
        this.setBlockName(baseName + "_log");
    }

    public TreeDefinition getTree() {
        return tree;
    }
}
