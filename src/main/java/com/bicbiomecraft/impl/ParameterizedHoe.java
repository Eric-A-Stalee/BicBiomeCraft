package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;

public class ParameterizedHoe extends HoeItem {
    private final MaterialDefinition material;
    public ParameterizedHoe(MaterialDefinition material) {
        super(new BicItemTier(material), new Item.Properties().attributes(HoeItem.createAttributes(new BicItemTier(material), -2, -1.0F)));
        this.material = material;
    }
}
