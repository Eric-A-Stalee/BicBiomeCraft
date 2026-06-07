package com.bicbiomecraft.impl;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;

/**
 * Tung Soul Eater -- flying hostile that shoots ghast-style fireballs.
 * Migrated to 1.16.5 official mappings.
 */
public class EntityTungSoulEater extends EntityEvilMob {

    public static EntityType<EntityTungSoulEater> TYPE;

    private static final DataParameter<Byte> DW_CHARGE =
        EntityDataManager.defineId(EntityTungSoulEater.class, DataSerializers.BYTE);

    private int attackTimer = 0;
    private int attackCooldown = 0;
    private double targetX, targetY, targetZ;
    private int waypointChangeTicks = 0;

    public EntityTungSoulEater(EntityType<? extends MonsterEntity> type, World world) {
        super(type, world);
        this.goalSelector.addGoal(7, new LookAtGoal(this, PlayerEntity.class, 64.0F));
        this.goalSelector.addGoal(8, new LookRandomlyGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DW_CHARGE, Byte.valueOf((byte) 0));
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MonsterEntity.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 50.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.8D)
            .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level.isClientSide) return;

        if (--waypointChangeTicks <= 0) {
            waypointChangeTicks = 20 + this.random.nextInt(10);
            targetX = this.getX() + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetY = this.getY() + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetZ = this.getZ() + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetY = Math.max(32.0D, Math.min(targetY, 200.0D));
        }

        double dx = targetX - this.getX();
        double dy = targetY - this.getY();
        double dz = targetZ - this.getZ();
        double dist = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > 1.0D) {
            this.setDeltaMovement(this.getDeltaMovement().add((dx / dist) * 0.1D, (dy / dist) * 0.1D, (dz / dist) * 0.1D));
        }
        this.setDeltaMovement(this.getDeltaMovement().scale(0.8D));

        LivingEntity target = this.getTarget();
        if (target == null) {
            target = this.level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 64.0D, null);
        }

        if (attackCooldown > 0) { attackCooldown--; setChargeState(false); return; }

        if (target != null && this.distanceToSqr(target) <= 64.0D * 64.0D) {
            attackTimer++;
            if (attackTimer >= 10) setChargeState(true);
            if (attackTimer >= 20) {
                fireAtTarget(target);
                attackTimer = 0;
                attackCooldown = 40;
                setChargeState(false);
            }
        } else {
            attackTimer = 0;
            setChargeState(false);
        }
    }

    @Override
    public void travel(Vector3d travelVec) {
        this.fallDistance = 0.0F;
        this.move(net.minecraft.entity.MoverType.SELF, this.getDeltaMovement());
    }

    private void fireAtTarget(LivingEntity target) {
        double dx = target.getX() - this.getX();
        double dy = target.getBoundingBox().minY + (double)(target.getBbHeight() / 2.0F) - (this.getY() + (double)(this.getBbHeight() / 2.0F));
        double dz = target.getZ() - this.getZ();
        double speed = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        FireballEntity fireball = new FireballEntity(this.level, this, dx / speed, dy / speed, dz / speed);
        fireball.setPos(
            this.getX() + (dx / speed),
            this.getY() + (double)(this.getBbHeight() / 2.0F) + 1.0D,
            this.getZ() + (dz / speed));
        this.level.addFreshEntity(fireball);
        this.playSound(net.minecraft.util.SoundEvents.GHAST_SHOOT, 1.0F, this.random.nextFloat() * 0.2F + 0.85F);
    }

    private void setChargeState(boolean charging) {
        this.entityData.set(DW_CHARGE, Byte.valueOf((byte)(charging ? 1 : 0)));
    }

    public boolean isCharging() {
        return this.entityData.get(DW_CHARGE).byteValue() == 1;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.isFire()) return false;
        return super.hurt(source, amount);
    }

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return net.minecraft.util.SoundEvents.GHAST_AMBIENT; }
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(DamageSource src) { return net.minecraft.util.SoundEvents.GHAST_SCREAM; }
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.util.SoundEvents.GHAST_DEATH; }
    @Override
    protected float getSoundVolume() { return 5.0F; }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) { return true; }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("AttackTimer", this.attackTimer);
        tag.putInt("AttackCooldown", this.attackCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        this.attackTimer = tag.getInt("AttackTimer");
        this.attackCooldown = tag.getInt("AttackCooldown");
    }
}
