package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

public class ParameterizedIngot extends Item {
    private final MaterialDefinition material;
    public ParameterizedIngot(MaterialDefinition material) {
        super(new Item.Properties().tab(CreativeModeTab.TAB_MATERIALS).stacksTo(64));
        this.material = material;
    }
    public MaterialDefinition getMaterial() { return material; }
}
