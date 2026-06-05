package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.IItemTier;
import net.minecraft.item.crafting.Ingredient;

/**
 * IItemTier implementation backed by MaterialDefinition data.
 *
 * Migrated to 1.16.5 official mappings:
 * - getRepairMaterial() -> getRepairIngredient()
 */
public class BicItemTier implements IItemTier {

    private final MaterialDefinition material;

    public BicItemTier(MaterialDefinition material) {
        this.material = material;
    }

    @Override
    public int getUses() {
        return material.durability();
    }

    @Override
    public float getSpeed() {
        return material.miningSpeed();
    }

    @Override
    public float getAttackDamageBonus() {
        return material.attackDamage();
    }

    @Override
    public int getLevel() {
        return material.harvestLevel();
    }

    @Override
    public int getEnchantmentValue() {
        return material.enchantability();
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.EMPTY;
    }
}
