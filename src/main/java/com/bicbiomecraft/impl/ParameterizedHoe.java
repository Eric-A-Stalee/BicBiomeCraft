package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.Item;
import net.minecraft.item.HoeItem;

/**
 * One hoe class for all 8 materials.
 * Migrated to 1.13.2: IItemTier replaces EnumHelper.addToolMaterial().
 */
public class ParameterizedHoe extends HoeItem {

    private final MaterialDefinition material;

    public ParameterizedHoe(MaterialDefinition material) {
        super(new BicItemTier(material), -1.0F, new Item.Properties());
        this.material = material;
    }
}
