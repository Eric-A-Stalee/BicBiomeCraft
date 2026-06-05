package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.SpecialEffect;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/**
 * One sword class that handles all 8 material variants.
 * Migrated to 1.13.2: IItemTier replaces EnumHelper.addToolMaterial().
 */
public class ParameterizedSword extends ItemSword {

    private final MaterialDefinition material;

    public ParameterizedSword(MaterialDefinition material) {
        super(new BicItemTier(material), 3, -2.4F, new Item.Properties());
        this.material = material;
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        boolean result = super.hitEntity(stack, target, attacker);
        applyWeaponEffect(target);
        return result;
    }

    private void applyWeaponEffect(EntityLivingBase target) {
        switch (material.weaponEffect()) {
            case FIRE:
                target.setFire(5);
                break;
            case WITHER:
                target.addPotionEffect(new PotionEffect(net.minecraft.init.MobEffects.WITHER, 100, 1));
                break;
            default:
                break;
        }
    }
}
