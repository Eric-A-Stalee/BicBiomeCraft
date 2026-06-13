package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * Ore block for Fabric 1.20.1.
 *
 * Forge's getExpDrop() does not exist in vanilla/Fabric. XP drops are handled
 * via loot tables instead.
 */
public class ParameterizedOreBlock extends Block {
    private final MaterialDefinition material;

    public ParameterizedOreBlock(MaterialDefinition material) {
        super(Block.Properties.of().mapColor(MapColor.STONE).strength(3.0F, 5.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
        this.material = material;
    }
    public MaterialDefinition getMaterialDefinition() { return material; }
}
