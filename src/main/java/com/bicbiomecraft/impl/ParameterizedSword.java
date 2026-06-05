package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.SpecialEffect;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.potion.Potion;
import net.minecraft.potion.EffectInstance;

/**
 * One sword class that handles all 8 material variants.
 * Migrated to 1.13.2: IItemTier replaces EnumHelper.addToolMaterial().
 */
public class ParameterizedSword extends SwordItem {

    private final MaterialDefinition material;

    public ParameterizedSword(MaterialDefinition material) {
        super(new BicItemTier(material), 3, -2.4F, new Item.Properties());
        this.material = material;
    }

    @Override
    public boolean hitEntity(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hitEntity(stack, target, attacker);
        applyWeaponEffect(target);
        return result;
    }

    private void applyWeaponEffect(LivingEntity target) {
        switch (material.weaponEffect()) {
            case FIRE:
                target.setFire(5);
                break;
            case WITHER:
                target.addPotionEffect(new EffectInstance(net.minecraft.potion.Effects.WITHER, 100, 1));
                break;
            default:
                break;
        }
    }
}
