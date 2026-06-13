package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.sounds.SoundEvent;

/**
 * ArmorMaterial for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - getDurabilityForSlot(EquipmentSlot) -> getDurabilityForType(ArmorItem.Type)
 * - getDefenseForSlot(EquipmentSlot) -> getDefenseForType(ArmorItem.Type)
 * - ArmorItem constructor now takes ArmorItem.Type instead of EquipmentSlot
 */
public class BicArmorMaterial implements ArmorMaterial {
    private final MaterialDefinition material;
    private final String name;
    private static final int[] DURABILITY_BY_TYPE = {11, 16, 15, 13}; // BOOTS, LEGGINGS, CHESTPLATE, HELMET

    public BicArmorMaterial(MaterialDefinition material) {
        this.material = material;
        this.name = "bicbiomecraft:" + material.id().replace("bicbiome:", "");
    }

    @Override public int getDurabilityForType(ArmorItem.Type type) {
        return DURABILITY_BY_TYPE[type.ordinal()] * (material.armorStats().durability() / 15);
    }
    @Override public int getDefenseForType(ArmorItem.Type type) {
        MaterialDefinition.ArmorStats stats = material.armorStats();
        switch (type) {
            case BOOTS:      return stats.boots();
            case LEGGINGS:   return stats.leggings();
            case CHESTPLATE: return stats.chestplate();
            case HELMET:     return stats.helmet();
            default:         return 0;
        }
    }
    @Override public int getEnchantmentValue() { return material.armorStats().enchantability(); }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_IRON; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    @Override public String getName() { return name; }
    @Override public float getToughness() { return 0.0F; }
    @Override public float getKnockbackResistance() { return 0.0F; }
}
