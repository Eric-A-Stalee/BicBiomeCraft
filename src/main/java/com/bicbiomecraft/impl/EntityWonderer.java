package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.merchant.villager.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/**
 * Wonderer -- disguised hostile. Migrated to 1.16.5 official mappings.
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
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, PlayerEntity.class, true));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, VillagerEntity.class, false));
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MonsterEntity.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 20.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.22D)
            .add(Attributes.ATTACK_DAMAGE, 7.0D)
            .add(Attributes.FOLLOW_RANGE, 5.0D);
    }

    @Override
    public boolean doHurtTarget(net.minecraft.entity.Entity target) {
        float damage = 7.0F + this.random.nextInt(15);
        boolean hit = target.hurt(DamageSource.mobAttack(this), damage);
        if (hit) {
            target.push(
                -Math.sin(this.yRot * (float)Math.PI / 180.0F) * 0.5F,
                0.1D,
                 Math.cos(this.yRot * (float)Math.PI / 180.0F) * 0.5F);
        }
        return hit;
    }

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return null; }
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(DamageSource src) { return net.minecraft.util.SoundEvents.IRON_GOLEM_HURT; }
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.util.SoundEvents.IRON_GOLEM_DEATH; }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) { super.addAdditionalSaveData(tag); }
    @Override
    public void readAdditionalSaveData(CompoundNBT tag) { super.readAdditionalSaveData(tag); }
}
