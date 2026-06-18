package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class ParameterizedSword extends SwordItem {
    private final MaterialDefinition material;
    public ParameterizedSword(MaterialDefinition material) {
        super(new BicItemTier(material), new Item.Properties().attributes(SwordItem.createAttributes(new BicItemTier(material), 3, -2.4F)));
        this.material = material;
    }
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        switch (material.weaponEffect()) {
            case FIRE: target.igniteForSeconds(5); break;
            case WITHER: target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1)); break;
            default: break;
        }
        return result;
    }
}
