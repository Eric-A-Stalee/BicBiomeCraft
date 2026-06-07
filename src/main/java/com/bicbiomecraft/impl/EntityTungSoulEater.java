package com.bicbiomecraft.impl;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * Tung Soul Eater -- flying hostile that shoots ghast-style fireballs.
 * Migrated to 1.13.2: EntityType parameter, registerAttributes.
 */
public class EntityTungSoulEater extends EntityEvilMob {

    public static EntityType<EntityTungSoulEater> TYPE;

    private static final DataParameter<Byte> DW_CHARGE =
        EntityDataManager.createKey(EntityTungSoulEater.class, DataSerializers.BYTE);

    private int attackTimer = 0;
    private int attackCooldown = 0;
    private double targetX, targetY, targetZ;
    private int waypointChangeTicks = 0;

    public EntityTungSoulEater(EntityType<? extends MonsterEntity> type, World world) {
        super(type, world);
        // isImmuneToFire is now set in EntityType.Builder
        this.goalSelector.addGoal(7, new LookAtGoal(this, PlayerEntity.class, 64.0F));
        this.goalSelector.addGoal(8, new LookRandomlyGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal(this, PlayerEntity.class, true));
    }

    @Override
    protected void registerData() {
        super.registerData();
        this.dataManager.register(DW_CHARGE, Byte.valueOf((byte) 0));
    }

    @Override
    protected void registerAttributes() {
        super.registerAttributes();
        this.getAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(50.0D);
        this.getAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.8D);
        this.getAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(64.0D);
    }

    @Override
    public void livingTick() {
        super.livingTick();
        if (this.world.isRemote) return;

        if (--waypointChangeTicks <= 0) {
            waypointChangeTicks = 20 + this.rand.nextInt(10);
            targetX = this.getPosX() + (this.rand.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetY = this.getPosY() + (this.rand.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetZ = this.getPosZ() + (this.rand.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetY = Math.max(32.0D, Math.min(targetY, 200.0D));
        }

        double dx = targetX - this.getPosX();
        double dy = targetY - this.getPosY();
        double dz = targetZ - this.getPosZ();
        double dist = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > 1.0D) {
            this.setMotion(this.getMotion().add((dx / dist) * 0.1D, (dy / dist) * 0.1D, (dz / dist) * 0.1D));
        }
        this.setMotion(this.getMotion().scale(0.8D));

        LivingEntity target = this.getAttackTarget();
        if (target == null) {
            target = this.world.getClosestPlayer(this.getPosX(), this.getPosY(), this.getPosZ(), 64.0D, null);
        }

        // Face the target so the head/body rotates toward the player
        if (target != null) {
            this.getLookController().setLookPositionWithEntity(target, 30.0F, 30.0F);
        }

        if (attackCooldown > 0) { attackCooldown--; setChargeState(false); return; }

        if (target != null && this.getDistanceSq(target) <= 64.0D * 64.0D) {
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
    public void travel(net.minecraft.util.math.Vec3d travelVec) {
        this.fallDistance = 0.0F;
        this.move(net.minecraft.entity.MoverType.SELF, this.getMotion());
    }

    private void fireAtTarget(LivingEntity target) {
        double dx = target.getPosX() - this.getPosX();
        double dy = target.getBoundingBox().minY + (double)(target.getHeight() / 2.0F) - (this.getPosY() + (double)(this.getHeight() / 2.0F));
        double dz = target.getPosZ() - this.getPosZ();
        double speed = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        FireballEntity fireball = new FireballEntity(this.world, this, dx / speed, dy / speed, dz / speed);
        fireball.setPosition(
            this.getPosX() + (dx / speed),
            this.getPosY() + (double)(this.getHeight() / 2.0F) + 1.0D,
            this.getPosZ() + (dz / speed));
        this.world.addEntity(fireball);
        this.playSound(net.minecraft.util.SoundEvents.ENTITY_GHAST_SHOOT, 1.0F, this.rand.nextFloat() * 0.2F + 0.85F);
    }

    private void setChargeState(boolean charging) {
        this.dataManager.set(DW_CHARGE, Byte.valueOf((byte)(charging ? 1 : 0)));
    }

    public boolean isCharging() {
        return this.dataManager.get(DW_CHARGE).byteValue() == 1;
    }

    // TODO: Convert drops to loot table

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return net.minecraft.util.SoundEvents.ENTITY_GHAST_AMBIENT; }
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(DamageSource src) { return net.minecraft.util.SoundEvents.ENTITY_GHAST_SCREAM; }
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.util.SoundEvents.ENTITY_GHAST_DEATH; }
    @Override
    protected float getSoundVolume() { return 5.0F; }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.isFireDamage()) return false;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean canDespawn(double distanceToClosestPlayer) { return true; }

    @Override
    public void writeAdditional(CompoundNBT tag) {
        super.writeAdditional(tag);
        tag.putInt("AttackTimer", this.attackTimer);
        tag.putInt("AttackCooldown", this.attackCooldown);
    }

    @Override
    public void readAdditional(CompoundNBT tag) {
        super.readAdditional(tag);
        this.attackTimer = tag.getInt("AttackTimer");
        this.attackCooldown = tag.getInt("AttackCooldown");
    }
}
