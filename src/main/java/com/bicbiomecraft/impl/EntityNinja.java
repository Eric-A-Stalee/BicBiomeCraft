package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.World;

/**
 * Ninja -- friendly mob that hunts hostile mobs.
 * Migrated to 1.13.2: EntityType parameter, registerAttributes.
 */
public class EntityNinja extends MonsterEntity {

    public static EntityType<EntityNinja> TYPE;

    public EntityNinja(EntityType<? extends MonsterEntity> type, World world) {
        super(type, world);
        this.goalSelector.addGoal(0, new SwimGoal(this));
        this.goalSelector.addGoal(1, new AvoidEntityGoal(this, PlayerEntity.class, 6.0F, 1.0D, 1.2D));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomWalkingGoal(this, 1.0D));
        this.goalSelector.addGoal(5, new LookAtGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.addGoal(6, new LookRandomlyGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal(this, ZombieEntity.class, true));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, SkeletonEntity.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal(this, EndermanEntity.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal(this, CreeperEntity.class, true));

        net.minecraft.item.Item sword = ModItems.get("tung_sword");
        if (sword != null) {
            this.setItemStackToSlot(net.minecraft.inventory.EquipmentSlotType.MAINHAND, new ItemStack(sword));
        }
    }

    @Override
    protected void registerAttributes() {
        super.registerAttributes();
        this.getAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(50.0D);
        this.getAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(1.0D);
        this.getAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(8.0D);
        this.getAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(30.0D);
    }

    // TODO: Convert drops to loot table

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return net.minecraft.util.SoundEvents.ENTITY_GHAST_AMBIENT; }
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource src) { return net.minecraft.util.SoundEvents.ENTITY_GHAST_SCREAM; }
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.util.SoundEvents.ENTITY_ZOMBIE_DEATH; }

    @Override
    public boolean canDespawn(double distanceToClosestPlayer) { return false; }

    @Override
    public void writeAdditional(CompoundNBT tag) { super.writeAdditional(tag); }
    @Override
    public void readAdditional(CompoundNBT tag) { super.readAdditional(tag); }
}
