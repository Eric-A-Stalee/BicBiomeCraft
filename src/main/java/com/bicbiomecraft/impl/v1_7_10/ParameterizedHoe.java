package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.ItemHoe;
import net.minecraftforge.common.util.EnumHelper;

/**
 * One hoe class for all 8 materials.
 * Consolidated from: ItemHarmuraHoe, ItemSkinkiumHoe, etc.
 */
public class ParameterizedHoe extends ItemHoe {

    private final MaterialDefinition material;

    public ParameterizedHoe(MaterialDefinition material) {
        super(EnumHelper.addToolMaterial(
            material.id() + "_hoe",
            material.harvestLevel(),
            material.durability(),
            material.miningSpeed(),
            material.attackDamage(),
            material.enchantability()
        ));
        this.material = material;
        this.setUnlocalizedName(material.id().replace("bicbiome:", "") + "_hoe");
    }
}
