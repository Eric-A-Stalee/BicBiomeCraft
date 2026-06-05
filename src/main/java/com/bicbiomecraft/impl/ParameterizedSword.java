package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.potion.EffectInstance;

/**
 * One sword class for all 8 material variants.
 * Migrated to 1.16.5: hitEntity() -> hurtEnemy(), addPotionEffect() -> addEffect()
 */
public class ParameterizedSword extends SwordItem {

    private final MaterialDefinition material;

    public ParameterizedSword(MaterialDefinition material) {
        super(new BicItemTier(material), 3, -2.4F, new Item.Properties());
        this.material = material;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        applyWeaponEffect(target);
        return result;
    }

    private void applyWeaponEffect(LivingEntity target) {
        switch (material.weaponEffect()) {
            case FIRE:
                target.setSecondsOnFire(5);
                break;
            case WITHER:
                target.addEffect(new EffectInstance(net.minecraft.potion.Effects.WITHER, 100, 1));
                break;
            default:
                break;
        }
    }
}
