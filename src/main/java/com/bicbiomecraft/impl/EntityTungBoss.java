package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;

/**
 * Tung Boss -- 5000 HP flying boss.
 * Migrated to 1.13.2: EntityType parameter, registerAttributes.
 */
public class EntityTungBoss extends EntityMob {

    public static EntityType<EntityTungBoss> TYPE;

    private static final DataParameter<Byte> DW_CHARGE =
        EntityDataManager.createKey(EntityTungBoss.class, DataSerializers.BYTE);

    private final BossInfoServer bossInfo =
        new BossInfoServer(new TextComponentString("Tung Boss"), BossInfo.Color.RED, BossInfo.Overlay.PROGRESS);

    private int attackTimer = 0;
    private int attackCooldown = 0;
    private double targetX, targetY, targetZ;
    private int waypointChangeTicks = 0;

    public EntityTungBoss(World world) {
        super(TYPE, world);
        this.isImmuneToFire = true;
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, true));
    }

    @Override
    protected void registerData() {
        super.registerData();
        this.dataManager.register(DW_CHARGE, Byte.valueOf((byte) 0));
    }

    @Override
    protected void registerAttributes() {
        super.registerAttributes();
        this.getAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(5000.0D);
        this.getAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.8D);
        this.getAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(64.0D);
        this.getAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
    }

    @Override
    public void livingTick() {
        super.livingTick();
        this.bossInfo.setPercent(this.getHealth() / this.getMaxHealth());
        if (this.world.isRemote) return;

        if (--waypointChangeTicks <= 0) {
            waypointChangeTicks = 20 + this.rand.nextInt(10);
            targetX = this.posX + (this.rand.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetY = this.posY + (this.rand.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetZ = this.posZ + (this.rand.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetY = Math.max(32.0D, Math.min(targetY, 200.0D));
        }

        double dx = targetX - this.posX;
        double dy = targetY - this.posY;
        double dz = targetZ - this.posZ;
        double dist = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > 1.0D) {
            this.motionX += (dx / dist) * 0.1D;
            this.motionY += (dy / dist) * 0.1D;
            this.motionZ += (dz / dist) * 0.1D;
        }
        this.motionX *= 0.8D;
        this.motionY *= 0.8D;
        this.motionZ *= 0.8D;

        EntityLivingBase target = this.getAttackTarget();
        if (target == null) target = this.world.getClosestPlayer(this.posX, this.posY, this.posZ, 64.0D, null);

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
    public void travel(float strafe, float vertical, float forward) {
        this.fallDistance = 0.0F;
        this.move(net.minecraft.entity.MoverType.SELF, this.motionX, this.motionY, this.motionZ);
    }

    private void fireAtTarget(EntityLivingBase target) {
        double dx = target.posX - this.posX;
        double dy = target.getBoundingBox().minY + (double)(target.height / 2.0F) - (this.posY + (double)(this.height / 2.0F));
        double dz = target.posZ - this.posZ;
        double speed = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        EntityTungFireball fireball = new EntityTungFireball(this.world, this, dx / speed, dy / speed, dz / speed);
        fireball.posX = this.posX + (dx / speed);
        fireball.posY = this.posY + (double)(this.height / 2.0F) + 1.0D;
        fireball.posZ = this.posZ + (dz / speed);
        this.world.spawnEntity(fireball);
        this.playSound(net.minecraft.init.SoundEvents.ENTITY_GHAST_SHOOT, 10.0F, this.rand.nextFloat() * 0.2F + 0.85F);
    }

    private void setChargeState(boolean charging) {
        this.dataManager.set(DW_CHARGE, Byte.valueOf((byte)(charging ? 1 : 0)));
    }

    public boolean isCharging() {
        return this.dataManager.get(DW_CHARGE).byteValue() == 1;
    }

    @Override
    public void addTrackingPlayer(EntityPlayerMP player) {
        super.addTrackingPlayer(player);
        this.bossInfo.addPlayer(player);
    }

    @Override
    public void removeTrackingPlayer(EntityPlayerMP player) {
        super.removeTrackingPlayer(player);
        this.bossInfo.removePlayer(player);
    }

    // TODO: Convert drops to loot table

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return net.minecraft.init.SoundEvents.ENTITY_GHAST_AMBIENT; }
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource src) { return net.minecraft.init.SoundEvents.ENTITY_GHAST_SCREAM; }
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.init.SoundEvents.ENTITY_GHAST_DEATH; }
    @Override
    protected float getSoundVolume() { return 10.0F; }

    @Override
    public boolean canDespawn() { return false; }

    @Override
    public void writeAdditional(NBTTagCompound tag) {
        super.writeAdditional(tag);
        tag.setInt("AttackTimer", this.attackTimer);
        tag.setInt("AttackCooldown", this.attackCooldown);
    }

    @Override
    public void readAdditional(NBTTagCompound tag) {
        super.readAdditional(tag);
        this.attackTimer = tag.getInt("AttackTimer");
        this.attackCooldown = tag.getInt("AttackCooldown");
    }
}
