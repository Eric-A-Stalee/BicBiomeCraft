package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public class TintedBlockItem extends BlockItem {
    private final TreeDefinition tree;
    private final String vanillaBlockSuffix;

    public TintedBlockItem(Block block, TreeDefinition tree, String vanillaBlockSuffix, Properties props) {
        super(block, props);
        this.tree = tree;
        this.vanillaBlockSuffix = vanillaBlockSuffix;
    }

    @Override
    public Component getName(ItemStack stack) {
        return new TranslatableComponent("block.bicbiomecraft.tinted_format",
            new TranslatableComponent("color.minecraft." + tree.dyeColorName()),
            new TranslatableComponent("block.minecraft." + tree.vanillaTreeType() + "_" + vanillaBlockSuffix));
    }
}
