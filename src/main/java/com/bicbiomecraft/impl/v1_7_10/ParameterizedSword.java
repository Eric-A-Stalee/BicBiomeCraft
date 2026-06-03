package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.SpecialEffect;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.common.util.EnumHelper;

/**
 * One sword class that handles all 8 material variants.
 * Consolidated from: ItemHarmuraSword, ItemSkinkiumSword, ItemWakadewiaSword,
 *   ItemBicBoiniumSword, ItemWhlopromoreSword, ItemCrevburaSword, ItemPenoiumSword, ItemTungSword
 */
public class ParameterizedSword extends ItemSword {

    private final MaterialDefinition material;

    public ParameterizedSword(MaterialDefinition material) {
        super(EnumHelper.addToolMaterial(
            material.id(),
            material.harvestLevel(),
            material.durability(),
            material.miningSpeed(),
            material.attackDamage(),
            material.enchantability()
        ));
        this.material = material;
        String baseName = material.id().replace("bicbiome:", "");
        this.setUnlocalizedName(baseName + "_sword");
        // Texture: e.g. "bicbiomecraft:harmurasword" -> assets/bicbiomecraft/textures/items/harmurasword.png
        this.setTextureName("bicbiomecraft:" + baseName + "sword");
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
                target.addPotionEffect(new PotionEffect(Potion.wither.id, 100, 1));
                break;
            default:
                break;
        }
    }
}
