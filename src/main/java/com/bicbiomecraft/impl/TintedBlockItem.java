package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
        return Component.translatable("block.bicbiomecraft.tinted_format",
            Component.translatable("color.minecraft." + tree.dyeColorName()),
            Component.translatable("block.minecraft." + tree.vanillaTreeType() + "_" + vanillaBlockSuffix));
    }
}
