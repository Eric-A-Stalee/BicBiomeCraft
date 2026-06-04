package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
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
public class EntityTungBoss extends EntityMob implements net.minecraft.entity.boss.IBossDisplayData {

    private static final int DW_CHARGE = 17;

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
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
    }

    // -------------------------------------------------------------------------
    // Init
    // -------------------------------------------------------------------------

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_CHARGE, (byte) 0);
    }

    // -------------------------------------------------------------------------
    // Attributes
    // -------------------------------------------------------------------------

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(5000.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.8D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64.0D);
        // Boss has no melee; knockback resistance so it's not pushed around.
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D);
    }

    // Required in 1.7.10 to enable the EntityAI task system
    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    // -------------------------------------------------------------------------
    // Flying movement + attack logic (same as SoulEater)
    // -------------------------------------------------------------------------

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        net.minecraft.entity.boss.BossStatus.setBossStatus(this, true);

        if (this.worldObj.isRemote) {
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
        double dist = MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz);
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
            target = this.worldObj.getClosestPlayerToEntity(this, 64.0D);
        }

        if (attackCooldown > 0) {
            attackCooldown--;
            setChargeState(false);
            return;
        }

        if (target != null && this.getDistanceSqToEntity(target) <= 64.0D * 64.0D) {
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
    public void moveEntityWithHeading(float strafe, float forward) {
        // Flying mob — no gravity, no ground friction.
        // Movement is handled by motionX/Y/Z set in onLivingUpdate.
        this.fallDistance = 0.0F;
        this.moveEntity(this.motionX, this.motionY, this.motionZ);
    }

    private void fireAtTarget(EntityLivingBase target) {
        double dx = target.posX - this.posX;
        double dy = target.boundingBox.minY + (double)(target.height / 2.0F)
                    - (this.posY + (double)(this.height / 2.0F));
        double dz = target.posZ - this.posZ;
        double speed = MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz);

        EntityTungFireball fireball = new EntityTungFireball(
                this.worldObj, this,
                dx / speed, dy / speed, dz / speed);
        fireball.posX = this.posX + (dx / speed);
        fireball.posY = this.posY + (double)(this.height / 2.0F) + 1.0D;
        fireball.posZ = this.posZ + (dz / speed);
        this.worldObj.spawnEntityInWorld(fireball);
        this.playSound("mob.ghast.fireball", 10.0F, this.rand.nextFloat() * 0.2F + 0.85F);
    }

    // -------------------------------------------------------------------------
    // Charge state
    // -------------------------------------------------------------------------

    private void setChargeState(boolean charging) {
        this.dataWatcher.updateObject(DW_CHARGE, (byte)(charging ? 1 : 0));
    }

    public boolean isCharging() {
        return this.dataWatcher.getWatchableObjectByte(DW_CHARGE) == 1;
    }

    // -------------------------------------------------------------------------
    // IBossDisplayData
    // -------------------------------------------------------------------------

    @Override
    public net.minecraft.util.IChatComponent func_145748_c_() {
        if (this.hasCustomNameTag()) {
            return new net.minecraft.util.ChatComponentText(this.getCustomNameTag());
        }
        return new net.minecraft.util.ChatComponentText("Tung Boss");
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
            this.dropItem(Items.diamond, 1 + this.rand.nextInt(2));
        }
    }

    @Override
    protected net.minecraft.item.Item getDropItem() {
        net.minecraft.item.Item ingot = ModItems.get("tung_ingot");
        return ingot != null ? ingot : Items.diamond;
    }

    // -------------------------------------------------------------------------
    // Sounds
    // -------------------------------------------------------------------------

    @Override
    protected String getLivingSound() {
        return "mob.ghast.moan";
    }

    @Override
    protected String getHurtSound() {
        return "mob.ghast.scream";
    }

    @Override
    protected String getDeathSound() {
        return "mob.ghast.death";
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
