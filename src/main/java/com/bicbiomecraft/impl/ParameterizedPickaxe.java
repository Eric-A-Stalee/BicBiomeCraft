package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPickaxe;

/**
 * One pickaxe class for all 8 materials.
 * Migrated to 1.13.2: IItemTier replaces EnumHelper.addToolMaterial().
 */
public class ParameterizedPickaxe extends ItemPickaxe {

    private final MaterialDefinition material;

    public ParameterizedPickaxe(MaterialDefinition material) {
        super(new BicItemTier(material), 1, -2.8F, new Item.Properties());
        this.material = material;
    }
}
