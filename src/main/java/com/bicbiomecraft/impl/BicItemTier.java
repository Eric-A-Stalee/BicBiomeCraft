package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.IItemTier;
import net.minecraft.item.crafting.Ingredient;

/**
 * IItemTier implementation backed by MaterialDefinition data.
 * Replaces EnumHelper.addToolMaterial() which was removed in 1.13.
 */
public class BicItemTier implements IItemTier {

    private final MaterialDefinition material;

    public BicItemTier(MaterialDefinition material) {
        this.material = material;
    }

    @Override
    public int getMaxUses() {
        return material.durability();
    }

    @Override
    public float getEfficiency() {
        return material.miningSpeed();
    }

    @Override
    public float getAttackDamage() {
        return material.attackDamage();
    }

    @Override
    public int getHarvestLevel() {
        return material.harvestLevel();
    }

    @Override
    public int getEnchantability() {
        return material.enchantability();
    }

    @Override
    public Ingredient getRepairMaterial() {
        return Ingredient.EMPTY;
    }
}
