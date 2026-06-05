package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;

public class ParameterizedPickaxe extends PickaxeItem {
    private final MaterialDefinition material;
    public ParameterizedPickaxe(MaterialDefinition material) {
        super(new BicItemTier(material), 1, -2.8F, new Item.Properties());
        this.material = material;
    }
}
