package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

public class ParameterizedLogBlock extends RotatedPillarBlock {
    private final TreeDefinition tree;
    public ParameterizedLogBlock(TreeDefinition tree) {
        super(Block.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD));
        this.tree = tree;
    }
    public int getTintColor() { return tree.isTinted() ? tree.tintColor() : 0xFFFFFF; }
    public String getVanillaTreeType() { return tree.vanillaTreeType(); }
    public TreeDefinition getTree() { return tree; }

    @Override
    public MutableComponent getName() {
        if (tree.dyeColorName() != null && tree.vanillaTreeType() != null) {
            return Component.translatable("block.bicbiomecraft.tinted_format",
                Component.translatable("color.minecraft." + tree.dyeColorName()),
                Component.translatable("block.minecraft." + tree.vanillaTreeType() + "_log"));
        }
        return super.getName();
    }
}
