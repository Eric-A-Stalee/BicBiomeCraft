package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.Item;
import net.minecraft.item.ShovelItem;

/**
 * One spade class for all 8 materials.
 * Migrated to 1.13.2: IItemTier replaces EnumHelper.addToolMaterial().
 */
public class ParameterizedSpade extends ShovelItem {

    private final MaterialDefinition material;

    public ParameterizedSpade(MaterialDefinition material) {
        super(new BicItemTier(material), 1.5F, -3.0F, new Item.Properties());
        this.material = material;
    }
}
