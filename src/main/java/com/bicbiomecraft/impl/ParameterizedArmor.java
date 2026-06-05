package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ParameterizedArmor extends ArmorItem {
    private final MaterialDefinition material;
    private static final EquipmentSlot[] SLOT_MAP = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Map<String, ArmorMaterial> ARMOR_MATERIAL_CACHE = new HashMap<>();

    public ParameterizedArmor(MaterialDefinition material, int armorSlot) {
        super(getOrCreateMaterial(material), SLOT_MAP[armorSlot], new Item.Properties());
        this.material = material;
    }
    private static ArmorMaterial getOrCreateMaterial(MaterialDefinition mat) {
        ArmorMaterial cached = ARMOR_MATERIAL_CACHE.get(mat.id());
        if (cached != null) return cached;
        ArmorMaterial created = new BicArmorMaterial(mat);
        ARMOR_MATERIAL_CACHE.put(mat.id(), created);
        return created;
    }
    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        String baseName = material.id().replace("bicbiome:", "");
        if (slot == EquipmentSlot.LEGS) return "bicbiomecraft:textures/armor/" + baseName + "_2.png";
        return "bicbiomecraft:textures/armor/" + baseName + "_1.png";
    }
}
