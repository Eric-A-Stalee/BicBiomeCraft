package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;

/**
 * Armor item for Fabric 1.20.1.
 *
 * Forge's getArmorTexture() does not exist in vanilla/Fabric. Armor textures
 * are located by vanilla at textures/models/armor/{materialName}_layer_1.png
 * and _layer_2.png. The BicArmorMaterial.getName() returns the path prefix
 * that vanilla uses to find the texture files.
 */
public class ParameterizedArmor extends ArmorItem {
    private final MaterialDefinition material;
    private static final ArmorItem.Type[] TYPE_MAP = {
        ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS
    };
    private static final Map<String, ArmorMaterial> ARMOR_MATERIAL_CACHE = new HashMap<>();

    public ParameterizedArmor(MaterialDefinition material, int armorSlot) {
        super(getOrCreateMaterial(material), TYPE_MAP[armorSlot], new Item.Properties());
        this.material = material;
    }
    private static ArmorMaterial getOrCreateMaterial(MaterialDefinition mat) {
        ArmorMaterial cached = ARMOR_MATERIAL_CACHE.get(mat.id());
        if (cached != null) return cached;
        ArmorMaterial created = new BicArmorMaterial(mat);
        ARMOR_MATERIAL_CACHE.put(mat.id(), created);
        return created;
    }
    public MaterialDefinition getMaterialDefinition() { return material; }
}
