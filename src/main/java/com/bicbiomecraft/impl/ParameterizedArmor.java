package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;

/**
 * Armor item for NeoForge 1.21.1.
 *
 * Migrated from 1.20.1:
 * - ArmorMaterial is now a record, not an interface
 * - ArmorItem constructor takes Holder<ArmorMaterial>
 * - Armor textures are defined by ArmorMaterial.Layer, not getArmorTexture()
 */
public class ParameterizedArmor extends ArmorItem {
    private final MaterialDefinition material;
    private static final ArmorItem.Type[] TYPE_MAP = {
        ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS
    };

    public ParameterizedArmor(MaterialDefinition material, int armorSlot) {
        super(BicArmorMaterial.getOrCreate(material), TYPE_MAP[armorSlot], new Item.Properties()
            .durability(BicArmorMaterial.getDurability(material, TYPE_MAP[armorSlot])));
        this.material = material;
    }

    public MaterialDefinition getMaterialDefinition() {
        return material;
    }
}
