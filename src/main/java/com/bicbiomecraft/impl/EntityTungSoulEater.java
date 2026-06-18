package com.bicbiomecraft.impl;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class EntityTungSoulEater extends EntityEvilMob {
    public static EntityType<EntityTungSoulEater> TYPE;
    private static final EntityDataAccessor<Byte> DW_CHARGE = SynchedEntityData.defineId(EntityTungSoulEater.class, EntityDataSerializers.BYTE);
    private int attackTimer = 0, attackCooldown = 0;
    private double targetX, targetY, targetZ;
    private int waypointChangeTicks = 0;

    public EntityTungSoulEater(EntityType<? extends Monster> type, Level world) {
        super(type, world);
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 64.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { super.defineSynchedData(builder); builder.define(DW_CHARGE, (byte) 0); }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 50.0D).add(Attributes.MOVEMENT_SPEED, 0.8D).add(Attributes.FOLLOW_RANGE, 64.0D);
    }
    @Override public void aiStep() {
        super.aiStep(); if (this.level().isClientSide) return;
        if (--waypointChangeTicks <= 0) { waypointChangeTicks = 20 + this.random.nextInt(10);
            targetX=this.getX()+(this.random.nextFloat()*2F-1F)*16F; targetY=this.getY()+(this.random.nextFloat()*2F-1F)*16F;
            targetZ=this.getZ()+(this.random.nextFloat()*2F-1F)*16F; targetY=Math.max(32.0D, Math.min(targetY, 200.0D)); }
        double dx=targetX-this.getX(),dy=targetY-this.getY(),dz=targetZ-this.getZ(),dist=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if (dist > 1.0D) this.setDeltaMovement(this.getDeltaMovement().add((dx/dist)*0.1D,(dy/dist)*0.1D,(dz/dist)*0.1D));
        this.setDeltaMovement(this.getDeltaMovement().scale(0.8D));
        LivingEntity target=this.getTarget();
        if (target==null) target=this.level().getNearestPlayer(this.getX(),this.getY(),this.getZ(),64.0D,true);
        if (attackCooldown>0) { attackCooldown--; setChargeState(false); return; }
        if (target!=null && this.distanceToSqr(target)<=64.0D*64.0D) { attackTimer++;
            if (attackTimer>=10) setChargeState(true);
            if (attackTimer>=20) { fireAtTarget(target); attackTimer=0; attackCooldown=40; setChargeState(false); }
        } else { attackTimer=0; setChargeState(false); }
    }
    @Override public void travel(Vec3 v) { this.fallDistance=0.0F; this.move(MoverType.SELF, this.getDeltaMovement()); }
    private void fireAtTarget(LivingEntity target) {
        double dx=target.getX()-this.getX(),dy=target.getBoundingBox().minY+(target.getBbHeight()/2F)-(this.getY()+(this.getBbHeight()/2F)),dz=target.getZ()-this.getZ();
        double speed=Math.sqrt(dx*dx+dy*dy+dz*dz);
        LargeFireball fireball = new LargeFireball(this.level(), this, new Vec3(dx/speed, dy/speed, dz/speed), 1);
        fireball.setPos(this.getX()+(dx/speed), this.getY()+(this.getBbHeight()/2F)+1.0D, this.getZ()+(dz/speed));
        this.level().addFreshEntity(fireball);
        this.playSound(SoundEvents.GHAST_SHOOT, 1.0F, this.random.nextFloat()*0.2F+0.85F);
    }
    private void setChargeState(boolean c) { this.entityData.set(DW_CHARGE,(byte)(c?1:0)); }
    public boolean isCharging() { return this.entityData.get(DW_CHARGE)==1; }
    @Override public boolean hurt(DamageSource source, float amount) { if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) return false; return super.hurt(source, amount); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.GHAST_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource src) { return SoundEvents.GHAST_SCREAM; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.GHAST_DEATH; }
    @Override protected float getSoundVolume() { return 5.0F; }
    @Override public boolean removeWhenFarAway(double d) { return true; }
    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putInt("AttackTimer",attackTimer); tag.putInt("AttackCooldown",attackCooldown); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); attackTimer=tag.getInt("AttackTimer"); attackCooldown=tag.getInt("AttackCooldown"); }
}
