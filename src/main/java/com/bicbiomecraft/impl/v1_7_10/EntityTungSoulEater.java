package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * Tung Soul Eater — flying hostile that shoots ghast-style fireballs.
 *
 * Consolidated from: EntityTungSoulEater (V7.0)
 * Stats: 50 HP, no melee, 0.8 speed.
 * Attack: fires vanilla EntityLargeFireball when a player is within 64 blocks.
 * Charge phase = 10 ticks, fire at tick 20, 40-tick cooldown.
 * Texture swaps between idle and charging (dataWatcher byte 17).
 * Flying movement: random waypoints inside a 16-block cube each tick.
 */
public class EntityTungSoulEater extends EntityMob {

    // DataParameter for charge state (0=idle, 1=charging/firing)
    private static final DataParameter<Byte> DW_CHARGE =
        EntityDataManager.createKey(EntityTungSoulEater.class, DataSerializers.BYTE);

    /** Ticks counted since last attack began.  -1 = on cooldown. */
    private int attackTimer = 0;
    /** Remaining cooldown ticks after a shot. */
    private int attackCooldown = 0;

    // Flying AI waypoint target
    private double targetX, targetY, targetZ;
    private int waypointChangeTicks = 0;

    public EntityTungSoulEater(World world) {
        super(world);
        this.setSize(4.0F, 4.0F);
        this.isImmuneToFire = true;

        // Target tasks only — movement is handled manually in onLivingUpdate.
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, true));
    }

    // -------------------------------------------------------------------------
    // Init
    // -------------------------------------------------------------------------

    @Override
    protected void entityInit() {
        super.entityInit();
        // Byte: 0 = idle, 1 = charging
        this.dataManager.register(DW_CHARGE, Byte.valueOf((byte) 0));
    }

    // -------------------------------------------------------------------------
    // Attributes
    // -------------------------------------------------------------------------

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(50.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.8D);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(64.0D);
    }


    // -------------------------------------------------------------------------
    // Flying movement + attack logic
    // -------------------------------------------------------------------------

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        if (this.world.isRemote) {
            return;
        }

        // --- Floating movement: random waypoint inside 16-block cube ---
        if (--waypointChangeTicks <= 0) {
            waypointChangeTicks = 20 + this.rand.nextInt(10);
            targetX = this.posX + (this.rand.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetY = this.posY + (this.rand.nextFloat() * 2.0F - 1.0F) * 16.0F;
            targetZ = this.posZ + (this.rand.nextFloat() * 2.0F - 1.0F) * 16.0F;
            // Clamp Y so the entity doesn't sink underground or escape too high.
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
        // Apply drag so the entity doesn't accelerate unboundedly.
        this.motionX *= 0.8D;
        this.motionY *= 0.8D;
        this.motionZ *= 0.8D;

        // --- Attack logic ---
        EntityLivingBase target = this.getAttackTarget();
        if (target == null) {
            // Also scan for nearest player if formal target not set
            target = this.world.getClosestPlayerToEntity(this, 64.0D);
        }

        if (attackCooldown > 0) {
            attackCooldown--;
            setChargeState(false);
            return;
        }

        if (target != null && this.getDistanceSq(target) <= 64.0D * 64.0D) {
            attackTimer++;

            if (attackTimer >= 10) {
                setChargeState(true);  // swap to charging texture
            }

            if (attackTimer >= 20) {
                // Fire a large fireball toward the target.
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
        // Flying mob — no gravity, no ground friction.
        // Movement is handled by motionX/Y/Z set in onLivingUpdate.
        this.fallDistance = 0.0F;
        this.move(net.minecraft.entity.MoverType.SELF, this.motionX, this.motionY, this.motionZ);
    }

    private void fireAtTarget(EntityLivingBase target) {
        double dx = target.posX - this.posX;
        double dy = target.getEntityBoundingBox().minY + (double)(target.height / 2.0F) - (this.posY + (double)(this.height / 2.0F));
        double dz = target.posZ - this.posZ;
        double speed = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);

        EntityLargeFireball fireball = new EntityLargeFireball(
                this.world, this,
                dx / speed, dy / speed, dz / speed);
        fireball.posX = this.posX + (dx / speed);
        fireball.posY = this.posY + (double)(this.height / 2.0F) + 1.0D;
        fireball.posZ = this.posZ + (dz / speed);
        this.world.spawnEntity(fireball);
        this.playSound(net.minecraft.init.SoundEvents.ENTITY_GHAST_SHOOT, 1.0F, this.rand.nextFloat() * 0.2F + 0.85F);
    }

    // -------------------------------------------------------------------------
    // Charge state (texture swap)
    // -------------------------------------------------------------------------

    private void setChargeState(boolean charging) {
        this.dataManager.set(DW_CHARGE, Byte.valueOf((byte)(charging ? 1 : 0)));
    }

    /** Client-side helper for the renderer to choose the right texture. */
    public boolean isCharging() {
        return this.dataManager.get(DW_CHARGE).byteValue() == 1;
    }

    // -------------------------------------------------------------------------
    // Drops
    // -------------------------------------------------------------------------

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        net.minecraft.item.Item chops = ModItems.get("tung_chops");
        if (chops != null) {
            this.dropItem(chops, 1 + this.rand.nextInt(2));
        }
        if (recentlyHit) {
            this.dropItem(Items.ARROW, 1 + this.rand.nextInt(1 + looting));
        }
    }

    @Override
    protected net.minecraft.item.Item getDropItem() {
        net.minecraft.item.Item chops = ModItems.get("tung_chops");
        return chops != null ? chops : Items.ROTTEN_FLESH;
    }

    // -------------------------------------------------------------------------
    // Sounds
    // -------------------------------------------------------------------------

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() {
        return net.minecraft.init.SoundEvents.ENTITY_GHAST_AMBIENT;
    }

    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource damageSourceIn) {
        return net.minecraft.init.SoundEvents.ENTITY_GHAST_SCREAM;
    }

    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() {
        return net.minecraft.init.SoundEvents.ENTITY_GHAST_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 5.0F;
    }

    // -------------------------------------------------------------------------
    // Misc
    // -------------------------------------------------------------------------

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        // Immune to fire.
        if (source.isFireDamage()) return false;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected boolean canDespawn() {
        return true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("AttackTimer", this.attackTimer);
        tag.setInteger("AttackCooldown", this.attackCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.attackTimer = tag.getInteger("AttackTimer");
        this.attackCooldown = tag.getInteger("AttackCooldown");
    }
}
