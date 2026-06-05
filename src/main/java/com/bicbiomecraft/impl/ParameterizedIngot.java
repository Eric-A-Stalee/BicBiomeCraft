package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;

/**
 * Ingot/crystal item for each material.
 * Consolidated from: ItemTungIngot, ItemHarmuraIngot, ItemSkinkiumCrystal, etc.
 *
 * Migrated to 1.13.2: Item constructor requires Item.Properties.
 * setUnlocalizedName -> translationKey via properties not available; use
 * registry name for translation key lookup.
 */
public class ParameterizedIngot extends Item {

    private final MaterialDefinition material;

    public ParameterizedIngot(MaterialDefinition material) {
        super(new Item.Properties().group(ItemGroup.MATERIALS).maxStackSize(64));
        this.material = material;
    }

    public MaterialDefinition getMaterial() {
        return material;
    }
}
