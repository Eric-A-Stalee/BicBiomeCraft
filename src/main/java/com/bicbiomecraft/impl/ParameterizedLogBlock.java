package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.block.LogBlock;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialColor;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * One log block class for all tree color variants.
 *
 * Migrated to 1.13.2:
 * - BlockLog now extends BlockRotatedPillar, takes (MaterialColor, Block.Properties)
 * - No more EnumAxis, uses Direction.Axis via AXIS property
 * - No more meta/state conversion (no getStateFromMeta/getMetaFromState)
 * - getLocalizedName() removed from Block
 */
public class ParameterizedLogBlock extends LogBlock {

    private final TreeDefinition tree;

    public ParameterizedLogBlock(TreeDefinition tree) {
        super(MaterialColor.WOOD, tree.id().contains("glass")
            ? Block.Properties.create(Material.WOOD).hardnessAndResistance(2.0F).sound(SoundType.WOOD).notSolid()
            : Block.Properties.create(Material.WOOD).hardnessAndResistance(2.0F).sound(SoundType.WOOD));
        this.tree = tree;
    }

    // getSilkTouchDrop removed in 1.14.4 -- silk touch drops are handled by loot tables.
    // Logs naturally drop themselves with silk touch.

    /**
     * Returns the tint color for this log block.
     * Called by IBlockColor registration in ClientProxy.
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

    public TreeDefinition getTree() {
        return tree;
    }
}
