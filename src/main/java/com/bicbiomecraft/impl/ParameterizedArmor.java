package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.IArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;

/**
 * One armor class for all materials and slots.
 * Migrated to 1.13.2: IArmorMaterial replaces EnumHelper.addArmorMaterial().
 */
public class ParameterizedArmor extends ArmorItem {

    private final MaterialDefinition material;
    private static final String[] SLOT_NAMES = {"helmet", "chestplate", "leggings", "boots"};

    /** Maps slot index (0=head,1=chest,2=legs,3=feet) to EquipmentSlotType. */
    private static final EquipmentSlotType[] SLOT_MAP = {
        EquipmentSlotType.HEAD, EquipmentSlotType.CHEST,
        EquipmentSlotType.LEGS, EquipmentSlotType.FEET
    };

    private static final Map<String, IArmorMaterial> ARMOR_MATERIAL_CACHE = new HashMap<String, IArmorMaterial>();

    public ParameterizedArmor(MaterialDefinition material, int armorSlot) {
        super(getOrCreateMaterial(material), SLOT_MAP[armorSlot], new Item.Properties());
        this.material = material;
    }

    private static IArmorMaterial getOrCreateMaterial(MaterialDefinition mat) {
        IArmorMaterial cached = ARMOR_MATERIAL_CACHE.get(mat.id());
        if (cached != null) {
            return cached;
        }
        IArmorMaterial created = new BicArmorMaterial(mat);
        ARMOR_MATERIAL_CACHE.put(mat.id(), created);
        return created;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlotType slot, String type) {
        String baseName = material.id().replace("bicbiome:", "");
        if (slot == EquipmentSlotType.LEGS) {
            return "bicbiomecraft:textures/armor/" + baseName + "_2.png";
        }
        return "bicbiomecraft:textures/armor/" + baseName + "_1.png";
    }
}
