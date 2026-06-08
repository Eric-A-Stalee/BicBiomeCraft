package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.block.RotatedPillarBlock;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialColor;

/**
 * One log block class for all tree color variants.
 *
 * Migrated to 1.16.5:
 * - LogBlock removed, use RotatedPillarBlock directly
 */
public class ParameterizedLogBlock extends RotatedPillarBlock {

    private final TreeDefinition tree;

    public ParameterizedLogBlock(TreeDefinition tree) {
        super(tree.id().contains("glass")
            ? Block.Properties.of(Material.WOOD, MaterialColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion()
            : Block.Properties.of(Material.WOOD, MaterialColor.WOOD).strength(2.0F).sound(SoundType.WOOD));
        this.tree = tree;
    }

    public int getTintColor() {
        if (tree.isTinted()) {
            return tree.tintColor();
        }
        return 0xFFFFFF;
    }

    public String getVanillaTreeType() {
        return tree.vanillaTreeType();
    }

    public TreeDefinition getTree() {
        return tree;
    }
}
