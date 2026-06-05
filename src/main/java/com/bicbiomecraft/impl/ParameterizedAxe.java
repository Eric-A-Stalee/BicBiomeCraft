package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.Item;
import net.minecraft.item.AxeItem;

/**
 * One axe class for all 8 materials.
 * Migrated to 1.13.2: IItemTier replaces EnumHelper.addToolMaterial().
 */
public class ParameterizedAxe extends AxeItem {

    private final MaterialDefinition material;

    public ParameterizedAxe(MaterialDefinition material) {
        super(new BicItemTier(material), material.attackDamage() + 4.0F, -3.1F, new Item.Properties());
        this.material = material;
    }
}
