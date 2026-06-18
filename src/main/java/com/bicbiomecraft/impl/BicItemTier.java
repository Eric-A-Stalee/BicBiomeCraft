package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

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
    public TagKey<Block> getIncorrectBlocksForDrops() {
        // Map harvest level to the appropriate incorrect-blocks tag
        // 0=wood, 1=stone, 2=iron, 3=diamond, 4+=netherite
        return switch (material.harvestLevel()) {
            case 0 -> BlockTags.INCORRECT_FOR_WOODEN_TOOL;
            case 1 -> BlockTags.INCORRECT_FOR_STONE_TOOL;
            case 2 -> BlockTags.INCORRECT_FOR_IRON_TOOL;
            case 3 -> BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
            default -> BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
        };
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
