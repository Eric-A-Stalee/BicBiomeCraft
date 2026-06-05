package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.sounds.SoundEvent;

public class BicArmorMaterial implements ArmorMaterial {
    private final MaterialDefinition material;
    private final String name;
    private static final int[] DURABILITY_BY_SLOT = {13, 15, 16, 11};

    public BicArmorMaterial(MaterialDefinition material) {
        this.material = material;
        this.name = "bicbiomecraft:" + material.id().replace("bicbiome:", "");
    }

    @Override public int getDurabilityForSlot(EquipmentSlot slot) {
        return DURABILITY_BY_SLOT[slot.getIndex()] * (material.armorStats().durability() / 15);
    }
    @Override public int getDefenseForSlot(EquipmentSlot slot) {
        MaterialDefinition.ArmorStats stats = material.armorStats();
        switch (slot) {
            case FEET:  return stats.boots();
            case LEGS:  return stats.leggings();
            case CHEST: return stats.chestplate();
            case HEAD:  return stats.helmet();
            default:    return 0;
        }
    }
    @Override public int getEnchantmentValue() { return material.armorStats().enchantability(); }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_IRON; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    @Override public String getName() { return name; }
    @Override public float getToughness() { return 0.0F; }
    @Override public float getKnockbackResistance() { return 0.0F; }
}
