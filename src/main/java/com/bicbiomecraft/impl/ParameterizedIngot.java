package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;

/**
 * Ingot/crystal item for each material.
 * Migrated to 1.16.5: ItemGroup.MATERIALS -> ItemGroup.TAB_MATERIALS
 */
public class ParameterizedIngot extends Item {

    private final MaterialDefinition material;

    public ParameterizedIngot(MaterialDefinition material) {
        super(new Item.Properties().tab(ItemGroup.TAB_MATERIALS).stacksTo(64));
        this.material = material;
    }

    public MaterialDefinition getMaterial() {
        return material;
    }
}
