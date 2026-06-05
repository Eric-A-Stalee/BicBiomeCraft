package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.StaffDefinition;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.Items;
import net.minecraft.util.SoundEvents;
import net.minecraft.item.UseAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.ArrowNockEvent;

/**
 * One staff class for all 12 staff weapons.
 *
 * Migrated to 1.13.2:
 * - Item constructor requires Item.Properties
 * - maxStackSize set via Properties
 * - setMaxDamage via Properties
 * - capabilities -> isCreativeMode access changed
 * - clearMatchingItems removed -- use consume/shrink
 * - getMaxItemUseDuration -> getUseDuration
 * - getItemUseAction -> getUseAction
 * - itemRand -> random
 */
public class ParameterizedStaff extends Item {

    private final StaffDefinition definition;

    public ParameterizedStaff(StaffDefinition definition) {
        super(buildProperties(definition));
        this.definition = definition;
    }

    private static Item.Properties buildProperties(StaffDefinition definition) {
        Item.Properties props = new Item.Properties()
            .group(ItemGroup.COMBAT)
            .maxStackSize(1);
        if (definition.maxDurability() > 0) {
            props = props.defaultMaxDamage(definition.maxDurability());
        }
        return props;
    }

    // -------------------------------------------------------------------------
    // Bow mechanics
    // -------------------------------------------------------------------------

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world,
                                                     PlayerEntity player, Hand hand) {
        ItemStack stack = player.getHeldItem(hand);
        boolean hasAmmo = player.isCreative()
                || player.inventory.hasItemStack(new ItemStack(Items.COAL));

        ArrowNockEvent event = new ArrowNockEvent(player, stack, hand, world, hasAmmo);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return event.getAction();
        }

        if (hasAmmo) {
            player.setActiveHand(hand);
            return new ActionResult<ItemStack>(ActionResultType.SUCCESS, stack);
        }
        return new ActionResult<ItemStack>(ActionResultType.FAIL, stack);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world,
                                      LivingEntity entityLiving, int timeLeft) {
        if (!(entityLiving instanceof PlayerEntity)) return;
        PlayerEntity player = (PlayerEntity) entityLiving;

        int chargeTime = this.getUseDuration(stack) - timeLeft;

        boolean hasAmmo = player.isCreative()
                || player.inventory.hasItemStack(new ItemStack(Items.COAL));
        ArrowLooseEvent event = new ArrowLooseEvent(player, stack, world, chargeTime, hasAmmo);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return;
        }
        chargeTime = event.getCharge();

        boolean infiniteAmmo = player.isCreative()
                || EnchantmentHelper.getEnchantmentLevel(Enchantments.INFINITY, stack) > 0;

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
            int power = EnchantmentHelper.getEnchantmentLevel(Enchantments.POWER, stack);
            if (power > 0) {
                arrow.setDamage(arrow.getDamage() + power * 0.5D + 0.5D);
            }
            int punch = EnchantmentHelper.getEnchantmentLevel(Enchantments.PUNCH, stack);
            if (punch > 0) {
                arrow.setKnockbackStrength(punch);
            }
            if (EnchantmentHelper.getEnchantmentLevel(Enchantments.FLAME, stack) > 0) {
                arrow.setFire(100);
            }
            world.addEntity(arrow);
        }

        stack.damageItem(1, player, (p) -> p.sendBreakAnimation(net.minecraft.util.Hand.MAIN_HAND));
        world.playSound(null, player.getPosX(), player.getPosY(), player.getPosZ(),
                SoundEvents.ENTITY_ARROW_SHOOT,
                SoundCategory.PLAYERS, 1.0F,
                1.0F / (new java.util.Random().nextFloat() * 0.4F + 1.2F) + charge * 0.5F);

        if (!infiniteAmmo) {
            // Consume one coal from inventory
            for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
                ItemStack slot = player.inventory.getStackInSlot(i);
                if (slot.getItem() == Items.COAL) {
                    slot.shrink(1);
                    break;
                }
            }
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
