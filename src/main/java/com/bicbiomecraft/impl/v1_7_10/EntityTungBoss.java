package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.entity.EntityLivingBase;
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
 * Tung Boss — 5000 HP flying boss, fires custom TungFireball.
 *
 * Consolidated from: EntityTung (V7.0)
 * Stats: 5000 HP, 0.8 speed.
 * Attack: fires EntityTungFireball at players within 64 blocks.
 *         Same charge/fire/cooldown timing as SoulEater (10/20/40 ticks).
 * Drops: Tung Sword, Tung Ingot, Diamond (rare).
 * Does NOT naturally spawn (registered without addSpawn).
 */
public class EntityTungBoss extends EntityMob {

    private static final DataParameter<Byte> DW_CHARGE =
        EntityDataManager.createKey(EntityTungBoss.class, DataSerializers.BYTE);

    private final BossInfoServer bossInfo =
        new BossInfoServer(new TextComponentString("Tung Boss"), BossInfo.Color.RED, BossInfo.Overlay.PROGRESS);

    private int attackTimer = 0;
    private int attackCooldown = 0;

    // Flying AI waypoint
    private double targetX, targetY, targetZ;
    private int waypointChangeTicks = 0;

    public EntityTungBoss(World world) {
        super(world);
        this.setSize(4.0F, 4.0F);
        this.isImmuneToFire = true;
        // Note: isImmuneToExplosions does not exist in 1.7.10

        // Target tasks — movement handled manually in onLivingUpdate
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, true));
    }

    // -------------------------------------------------------------------------
    // Init
    // -------------------------------------------------------------------------

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DW_CHARGE, Byte.valueOf((byte) 0));
    }

    // -------------------------------------------------------------------------
    // Attributes
    // -------------------------------------------------------------------------

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(5000.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.8D);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(64.0D);
        // Boss has no melee; knockback resistance so it's not pushed around.
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
    }


    // -------------------------------------------------------------------------
    // Flying movement + attack logic (same as SoulEater)
    // -------------------------------------------------------------------------

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        this.bossInfo.setPercent(this.getHealth() / this.getMaxHealth());

        if (this.world.isRemote) {
            return;
        }

        // --- Flying movement ---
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

        // --- Attack logic ---
        EntityLivingBase target = this.getAttackTarget();
        if (target == null) {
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
                setChargeState(true);
            }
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
        // Flying mob — no gravity, no ground friction.
        // Movement is handled by motionX/Y/Z set in onLivingUpdate.
        this.fallDistance = 0.0F;
        this.move(net.minecraft.entity.MoverType.SELF, this.motionX, this.motionY, this.motionZ);
    }

    private void fireAtTarget(EntityLivingBase target) {
        double dx = target.posX - this.posX;
        double dy = target.getEntityBoundingBox().minY + (double)(target.height / 2.0F)
                    - (this.posY + (double)(this.height / 2.0F));
        double dz = target.posZ - this.posZ;
        double speed = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);

        EntityTungFireball fireball = new EntityTungFireball(
                this.world, this,
                dx / speed, dy / speed, dz / speed);
        fireball.posX = this.posX + (dx / speed);
        fireball.posY = this.posY + (double)(this.height / 2.0F) + 1.0D;
        fireball.posZ = this.posZ + (dz / speed);
        this.world.spawnEntity(fireball);
        this.playSound(net.minecraft.init.SoundEvents.ENTITY_GHAST_SHOOT, 10.0F, this.rand.nextFloat() * 0.2F + 0.85F);
    }

    // -------------------------------------------------------------------------
    // Charge state
    // -------------------------------------------------------------------------

    private void setChargeState(boolean charging) {
        this.dataManager.set(DW_CHARGE, Byte.valueOf((byte)(charging ? 1 : 0)));
    }

    public boolean isCharging() {
        return this.dataManager.get(DW_CHARGE).byteValue() == 1;
    }

    // -------------------------------------------------------------------------
    // Boss bar management
    // -------------------------------------------------------------------------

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

    // -------------------------------------------------------------------------
    // Drops (rare: Tung Sword, Tung Ingot, Diamond)
    // -------------------------------------------------------------------------

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        net.minecraft.item.Item sword = ModItems.get("tung_sword");
        net.minecraft.item.Item ingot = ModItems.get("tung_ingot");

        if (sword != null) {
            this.entityDropItem(new ItemStack(sword), 0.0F);
        }
        if (ingot != null) {
            int ingotCount = 2 + this.rand.nextInt(4 + looting);
            this.dropItem(ingot, ingotCount);
        }
        // Rare diamond drop
        if (recentlyHit && this.rand.nextInt(3) == 0) {
            this.dropItem(Items.DIAMOND, 1 + this.rand.nextInt(2));
        }
    }

    @Override
    protected net.minecraft.item.Item getDropItem() {
        net.minecraft.item.Item ingot = ModItems.get("tung_ingot");
        return ingot != null ? ingot : Items.DIAMOND;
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
        return 10.0F;
    }

    // -------------------------------------------------------------------------
    // Misc
    // -------------------------------------------------------------------------

    /** Boss does NOT naturally despawn. */
    @Override
    protected boolean canDespawn() {
        return false;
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
