package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;

public class ParameterizedAxe extends AxeItem {
    private final MaterialDefinition material;
    public ParameterizedAxe(MaterialDefinition material) {
        super(new BicItemTier(material), new Item.Properties().attributes(AxeItem.createAttributes(new BicItemTier(material), material.attackDamage() + 4.0F, -3.1F)));
        this.material = material;
    }
}
