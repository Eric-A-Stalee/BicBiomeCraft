package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.StaffDefinition;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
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
     * or is in creative mode.
     */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world,
                                                     EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        boolean hasAmmo = player.capabilities.isCreativeMode
                || player.inventory.hasItemStack(new ItemStack(Items.COAL));

        ArrowNockEvent event = new ArrowNockEvent(player, stack, hand, world, hasAmmo);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return event.getAction();
        }

        if (hasAmmo) {
            player.setActiveHand(hand);
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
        }
        return new ActionResult<ItemStack>(EnumActionResult.FAIL, stack);
    }

    /**
     * Fire the projectile on release.
     */
    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world,
                                      EntityLivingBase entityLiving, int timeLeft) {
        if (!(entityLiving instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) entityLiving;

        int chargeTime = this.getMaxItemUseDuration(stack) - timeLeft;

        boolean hasAmmo = player.capabilities.isCreativeMode
                || player.inventory.hasItemStack(new ItemStack(Items.COAL));
        ArrowLooseEvent event = new ArrowLooseEvent(player, stack, world, chargeTime, hasAmmo);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return;
        }
        chargeTime = event.getCharge();

        boolean infiniteAmmo = player.capabilities.isCreativeMode
                || EnchantmentHelper.getEnchantmentLevel(
                        net.minecraft.init.Enchantments.INFINITY, stack) > 0;

        if (!infiniteAmmo && !player.inventory.hasItemStack(new ItemStack(Items.COAL))) {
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
                    net.minecraft.init.Enchantments.POWER, stack);
            if (power > 0) {
                arrow.setDamage(arrow.getDamage() + power * 0.5D + 0.5D);
            }
            int punch = EnchantmentHelper.getEnchantmentLevel(
                    net.minecraft.init.Enchantments.PUNCH, stack);
            if (punch > 0) {
                arrow.setKnockbackStrength(punch);
            }
            if (EnchantmentHelper.getEnchantmentLevel(
                    net.minecraft.init.Enchantments.FLAME, stack) > 0) {
                arrow.setFire(100);
            }
            world.spawnEntity(arrow);
        }

        stack.damageItem(1, player);
        world.playSound(null, player.posX, player.posY, player.posZ,
                net.minecraft.init.SoundEvents.ENTITY_ARROW_SHOOT,
                net.minecraft.util.SoundCategory.PLAYERS, 1.0F,
                1.0F / (itemRand.nextFloat() * 0.4F + 1.2F) + charge * 0.5F);

        if (!infiniteAmmo) {
            player.inventory.clearMatchingItems(Items.COAL, -1, 1, null);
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
