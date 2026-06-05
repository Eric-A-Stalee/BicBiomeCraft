package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.util.SoundEvents;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.IArmorMaterial;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.SoundEvent;

/**
 * IArmorMaterial implementation backed by MaterialDefinition data.
 *
 * Migrated to 1.16.5 official mappings:
 * - getDurability() -> getDurabilityForSlot()
 * - getDamageReductionAmount() -> getDefenseForSlot()
 * - getEnchantability() -> getEnchantmentValue()
 * - getSoundEvent() -> getEquipSound()
 * - getRepairMaterial() -> getRepairIngredient()
 * - Added getKnockbackResistance() (new in 1.16)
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
    public int getDurabilityForSlot(EquipmentSlotType slot) {
        MaterialDefinition.ArmorStats stats = material.armorStats();
        return DURABILITY_BY_SLOT[slot.getIndex()] * (stats.durability() / 15);
    }

    @Override
    public int getDefenseForSlot(EquipmentSlotType slot) {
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
    public int getEnchantmentValue() {
        return material.armorStats().enchantability();
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_IRON;
    }

    @Override
    public Ingredient getRepairIngredient() {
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

    @Override
    public float getKnockbackResistance() {
        return 0.0F;
    }
}
