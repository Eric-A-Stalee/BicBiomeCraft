package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.Item;

/**
 * Ingot/crystal item for each material.
 * Consolidated from: ItemTungIngot, ItemHarmuraIngot, ItemSkinkiumCrystal, etc.
 */
public class ParameterizedIngot extends Item {

    private final MaterialDefinition material;

    public ParameterizedIngot(MaterialDefinition material) {
        this.material = material;
        this.setUnlocalizedName(material.id().replace("bicbiome:", "") + "_ingot");
        this.setMaxStackSize(64);
    }

    public MaterialDefinition getMaterial() {
        return material;
    }
}
