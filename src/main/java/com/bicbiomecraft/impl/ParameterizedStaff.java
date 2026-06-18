package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.StaffDefinition;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.ArrowNockEvent;

public class ParameterizedStaff extends Item {
    private final StaffDefinition definition;
    public ParameterizedStaff(StaffDefinition definition) { super(buildProperties(definition)); this.definition=definition; }
    private static Item.Properties buildProperties(StaffDefinition definition) {
        Item.Properties props=new Item.Properties().stacksTo(1);
        if (definition.maxDurability()>0) props=props.durability(definition.maxDurability());
        return props;
    }
    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
    @Override public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack stack=player.getItemInHand(hand);
        boolean hasAmmo=player.getAbilities().instabuild||player.getInventory().contains(new ItemStack(Items.COAL));
        ArrowNockEvent event=new ArrowNockEvent(player,stack,hand,world,hasAmmo);
        NeoForge.EVENT_BUS.post(event);
        if (event.isCanceled()) return event.getAction();
        if (hasAmmo) { player.startUsingItem(hand); return new InteractionResultHolder<>(InteractionResult.SUCCESS,stack); }
        return new InteractionResultHolder<>(InteractionResult.FAIL,stack);
    }

    /** Resolve an enchantment ResourceKey to a Holder via the level's registry access. */
    private static int getEnchantLevel(Level world, ResourceKey<Enchantment> key, ItemStack stack) {
        if (world.registryAccess() == null) return 0;
        return world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(key)
            .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack))
            .orElse(0);
    }

    @Override public void releaseUsing(ItemStack stack, Level world, LivingEntity entityLiving, int timeLeft) {
        if (!(entityLiving instanceof Player)) return;
        Player player=(Player)entityLiving;
        int chargeTime=this.getUseDuration(stack, entityLiving)-timeLeft;
        boolean hasAmmo=player.getAbilities().instabuild||player.getInventory().contains(new ItemStack(Items.COAL));
        ArrowLooseEvent event=new ArrowLooseEvent(player,stack,world,chargeTime,hasAmmo);
        NeoForge.EVENT_BUS.post(event); if (event.isCanceled()) return; chargeTime=event.getCharge();
        boolean infiniteAmmo=player.getAbilities().instabuild||getEnchantLevel(world, Enchantments.INFINITY, stack)>0;
        if (!infiniteAmmo && !player.getInventory().contains(new ItemStack(Items.COAL))) return;
        float charge=(float)chargeTime/20.0F; charge=(charge*charge+charge*2.0F)/3.0F;
        if (charge<0.1D) return; if (charge>1.0F) charge=1.0F;
        if (!world.isClientSide) {
            com.bicbiomecraft.data.ProjectileDefinition projDef=null;
            for (com.bicbiomecraft.data.ProjectileDefinition pd:com.bicbiomecraft.data.ProjectileDefinitions.ALL)
                if (pd.id().equals(definition.projectileId())) { projDef=pd; break; }
            ParameterizedProjectile arrow=new ParameterizedProjectile(world,player,charge*2.0F,projDef);
            if (charge==1.0F) arrow.setCritArrow(true);
            int power=getEnchantLevel(world, Enchantments.POWER, stack);
            if (power>0) arrow.setBaseDamage(arrow.getBaseDamage()+power*0.5D+0.5D);
            // TODO: Arrow.setKnockback() removed in 1.21; punch enchant knockback is now handled internally
            // int punch=getEnchantLevel(world, Enchantments.PUNCH, stack);
            // if (punch>0) arrow.setKnockback(punch);
            if (getEnchantLevel(world, Enchantments.FLAME, stack)>0) arrow.igniteForSeconds(100);
            world.addFreshEntity(arrow);
        }
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F/(new java.util.Random().nextFloat()*0.4F+1.2F)+charge*0.5F);
        if (!infiniteAmmo) {
            for (int i=0;i<player.getInventory().getContainerSize();i++) {
                ItemStack slot=player.getInventory().getItem(i);
                if (slot.getItem()==Items.COAL) { slot.shrink(1); break; }
            }
        }
    }
    @Override public int getEnchantmentValue() { return 1; }
    public StaffDefinition getDefinition() { return definition; }
}
