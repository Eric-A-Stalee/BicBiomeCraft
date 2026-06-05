package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.merchant.villager.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/**
 * Wonderer -- disguised hostile. Migrated to 1.13.2.
 */
public class EntityWonderer extends MonsterEntity {

    public static EntityType<EntityWonderer> TYPE;

    public EntityWonderer(EntityType<? extends MonsterEntity> type, World world) {
        super(type, world);
        this.goalSelector.addGoal(1, new SwimGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomWalkingGoal(this, 0.22D));
        this.goalSelector.addGoal(5, new LookAtGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.addGoal(6, new LookRandomlyGoal(this));
        this.targetSelector.addGoal(0, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal(this, PlayerEntity.class, true));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, VillagerEntity.class, false));
    }

    @Override
    protected void registerAttributes() {
        super.registerAttributes();
        this.getAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(20.0D);
        this.getAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.22D);
        this.getAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(7.0D);
        this.getAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(5.0D);
    }

    @Override
    public boolean attackEntityAsMob(net.minecraft.entity.Entity target) {
        float damage = 7.0F + this.rand.nextInt(15);
        boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        if (hit) {
            target.addVelocity(
                -Math.sin(this.rotationYaw * (float)Math.PI / 180.0F) * 0.5F,
                0.1D,
                 Math.cos(this.rotationYaw * (float)Math.PI / 180.0F) * 0.5F);
        }
        return hit;
    }

    // TODO: Convert drops to loot table

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return null; }
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(DamageSource src) { return net.minecraft.util.SoundEvents.ENTITY_IRON_GOLEM_HURT; }
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.util.SoundEvents.ENTITY_IRON_GOLEM_DEATH; }

    @Override
    public boolean canDespawn(double distanceToClosestPlayer) { return false; }

    @Override
    public void writeAdditional(CompoundNBT tag) { super.writeAdditional(tag); }
    @Override
    public void readAdditional(CompoundNBT tag) { super.readAdditional(tag); }
}
