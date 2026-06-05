package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Tier implementation backed by MaterialDefinition data.
 * Migrated to 1.18.2: IItemTier -> Tier
 */
public class BicItemTier implements Tier {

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
