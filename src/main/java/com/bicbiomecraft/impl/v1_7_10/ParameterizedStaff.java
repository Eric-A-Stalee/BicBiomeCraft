package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.StaffDefinition;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.ArrowNockEvent;

/**
 * One staff class for all 12 staff weapons.
 * Consolidated from: BongikaStaff, WarsongBongikaStaff, FirerarStaff,
 *   WarsongFirerarStaff, GlassiumStaff, TeleporiumStaff, ForbiddenStaff, etc.
 *
 * Uses bow mechanics: hold right-click to charge, release to fire.
 * Consumes coal as ammo (matching BongikaStaff in the reference).
 */
public class ParameterizedStaff extends Item {

    private final StaffDefinition definition;

    public ParameterizedStaff(StaffDefinition definition) {
        this.definition = definition;
        this.maxStackSize = 1;
        if (definition.maxDurability() > 0) {
            this.setMaxDamage(definition.maxDurability());
        }
        String name = definition.id().replace("bicbiome:", "");
        this.setUnlocalizedName(name);
        // Texture: strip underscores to match file naming convention
        // e.g. "bongika_staff" -> "bicbiomecraft:bongikastaff"
        // e.g. "firerar_staff" -> "bicbiomecraft:firerarstaff"
    }

    // -------------------------------------------------------------------------
    // Bow mechanics
    // -------------------------------------------------------------------------

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.BOW;
    }

    /**
     * Begin charging when right-clicked, provided the player has coal as ammo
     * or is in creative mode — matching BongikaStaff.onItemRightClick().
     */
    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        ArrowNockEvent event = new ArrowNockEvent(player, stack);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return event.result;
        }

        if (player.capabilities.isCreativeMode || player.inventory.hasItemStack(new net.minecraft.item.ItemStack(Items.coal))) {
            player.setItemInUse(stack, this.getMaxItemUseDuration(stack));
        }

        return stack;
    }

    /**
     * Fire the projectile on release.
     * Charge calculation and enchantment bonuses mirror BongikaStaff.onPlayerStoppedUsing().
     */
    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        int chargeTime = this.getMaxItemUseDuration(stack) - timeLeft;

        ArrowLooseEvent event = new ArrowLooseEvent(player, stack, chargeTime);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return;
        }
        chargeTime = event.charge;

        boolean infiniteAmmo = player.capabilities.isCreativeMode
                || EnchantmentHelper.getEnchantmentLevel(Enchantment.infinity.effectId, stack) > 0;

        if (!infiniteAmmo && !player.inventory.hasItemStack(new net.minecraft.item.ItemStack(Items.coal))) {
            return;
        }

        float charge = (float) chargeTime / 20.0F;
        charge = (charge * charge + charge * 2.0F) / 3.0F;

        if ((double) charge < 0.1D) {
            return;
        }
        if (charge > 1.0F) {
            charge = 1.0F;
        }

        if (!world.isRemote) {
            com.bicbiomecraft.data.ProjectileDefinition projDef = null;
            for (com.bicbiomecraft.data.ProjectileDefinition pd
                    : com.bicbiomecraft.data.ProjectileDefinitions.ALL) {
                if (pd.id().equals(definition.projectileId())) {
                    projDef = pd;
                    break;
                }
            }
            ParameterizedProjectile arrow = new ParameterizedProjectile(
                    world, player, charge * 2.0F, projDef);
            if (charge == 1.0F) {
                arrow.setIsCritical(true);
            }
            int power = EnchantmentHelper.getEnchantmentLevel(
                    Enchantment.power.effectId, stack);
            if (power > 0) {
                arrow.setDamage(arrow.getDamage() + power * 0.5D + 0.5D);
            }
            int punch = EnchantmentHelper.getEnchantmentLevel(
                    Enchantment.punch.effectId, stack);
            if (punch > 0) {
                arrow.setKnockbackStrength(punch);
            }
            if (EnchantmentHelper.getEnchantmentLevel(
                    Enchantment.flame.effectId, stack) > 0) {
                arrow.setFire(100);
            }
            world.spawnEntityInWorld(arrow);
        }

        stack.damageItem(1, player);
        world.playSoundAtEntity(player, "random.bow", 1.0F,
                1.0F / (itemRand.nextFloat() * 0.4F + 1.2F) + charge * 0.5F);

        if (!infiniteAmmo) {
            player.inventory.clearMatchingItems(Items.coal, -1, 1, null);
        }
    }

    // -------------------------------------------------------------------------

    @Override
    public int getItemEnchantability() {
        return 1;
    }

    public StaffDefinition getDefinition() {
        return definition;
    }
}
