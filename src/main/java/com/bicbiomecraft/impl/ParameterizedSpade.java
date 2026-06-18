package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;

public class ParameterizedSpade extends ShovelItem {
    private final MaterialDefinition material;
    public ParameterizedSpade(MaterialDefinition material) {
        super(new BicItemTier(material), new Item.Properties().attributes(ShovelItem.createAttributes(new BicItemTier(material), 1.5F, -3.0F)));
        this.material = material;
    }
}
