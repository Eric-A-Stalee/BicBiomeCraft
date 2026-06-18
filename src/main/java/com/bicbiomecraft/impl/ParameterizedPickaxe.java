package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;

public class ParameterizedPickaxe extends PickaxeItem {
    private final MaterialDefinition material;
    public ParameterizedPickaxe(MaterialDefinition material) {
        super(new BicItemTier(material), new Item.Properties().attributes(PickaxeItem.createAttributes(new BicItemTier(material), 1, -2.8F)));
        this.material = material;
    }
}
