package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.IArmorMaterial;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.SoundEvent;

/**
 * IArmorMaterial implementation backed by MaterialDefinition data.
 * Replaces EnumHelper.addArmorMaterial() which was removed in 1.13.
 */
public class BicArmorMaterial implements IArmorMaterial {

    private final MaterialDefinition material;
    private final String name;
    private static final int[] DURABILITY_BY_SLOT = {13, 15, 16, 11};

    public BicArmorMaterial(MaterialDefinition material) {
        this.material = material;
        this.name = "bicbiomecraft:" + material.id().replace("bicbiome:", "");
    }

    @Override
    public int getDurability(EntityEquipmentSlot slot) {
        MaterialDefinition.ArmorStats stats = material.armorStats();
        return DURABILITY_BY_SLOT[slot.getIndex()] * (stats.durability() / 15);
    }

    @Override
    public int getDamageReductionAmount(EntityEquipmentSlot slot) {
        MaterialDefinition.ArmorStats stats = material.armorStats();
        switch (slot) {
            case FEET:  return stats.boots();
            case LEGS:  return stats.leggings();
            case CHEST: return stats.chestplate();
            case HEAD:  return stats.helmet();
            default:    return 0;
        }
    }

    @Override
    public int getEnchantability() {
        return material.armorStats().enchantability();
    }

    @Override
    public SoundEvent getSoundEvent() {
        return SoundEvents.ITEM_ARMOR_EQUIP_IRON;
    }

    @Override
    public Ingredient getRepairMaterial() {
        return Ingredient.EMPTY;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public float getToughness() {
        return 0.0F;
    }
}
