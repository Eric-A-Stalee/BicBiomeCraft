package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TurretDefinition;
import com.bicbiomecraft.data.TurretDefinitions;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.List;

/**
 * Parameterized turret entity — one class covers all 12 turret variants.
 *
 * Consolidated from: EntityTurret, EntityTurret2, EntityTurret3,
 *                    EntityExplosiveTurret×3, EntityFireTurret×3,
 *                    EntityGlassTurret×3  (V7.0 — 12 classes total).
 *
 * Each variant is distinguished by the TurretDefinition passed to the
 * constructor at registration and spawn time.
 *
 * Behaviour:
 *   - Stationary: no wander AI, zero movement speed.
 *   - Targets hostile mobs within {@code def.targetRange()} blocks.
 *   - Fires a projectile every {@code def.fireRateTicks()} ticks.
 *   - Health determined by tier (6/14/24 HP from definition).
 *   - Does NOT despawn.
 *
 * Projectile type dispatch:
 *   NORMAL    → EntityArrow (vanilla)
 *   FIRE      → EntityArrow with fire
 *   EXPLOSIVE → EntityArrow with fire (EntityExplosiveBullet TODO)
 *   GLASS     → EntityArrow (EntityGlassiumArrow TODO)
 *
 * Full projectile classes (EntityNormalBullet, EntityExplosiveBullet, etc.)
 * are separate TODO items; using EntityArrow as a placeholder keeps this
 * compilable today.
 */
public class EntityTungTurret extends EntityMob {

    /** The definition that drives this turret instance's behaviour. */
    private TurretDefinition definition;

    private int fireCooldown = 0;

    public EntityTungTurret(World world, TurretDefinition definition) {
        super(world);
        this.definition = definition;
        // Turret hitbox: 1×1×1 block-ish
        this.setSize(0.9F, 1.8F);
        // No AI tasks — targeting handled manually in onLivingUpdate
    }

    /**
     * No-arg constructor required by EntityRegistry.registerModEntity.
     * Uses NORMAL_T1 as a safe default; replaced by the parameterized
     * constructor in all real spawn paths.
     */
    public EntityTungTurret(World world) {
        this(world, TurretDefinitions.NORMAL_T1);
    }

    // -------------------------------------------------------------------------
    // Attributes
    // -------------------------------------------------------------------------

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH)
                .setBaseValue(definition.health());
        // Turrets are stationary.
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE)
                .setBaseValue(definition.targetRange());
        // High knockback resistance so they can't be pushed.
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
    }


    // -------------------------------------------------------------------------
    // Targeting + firing
    // -------------------------------------------------------------------------

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        if (this.world.isRemote) {
            return;
        }

        // Count down cooldown.
        if (fireCooldown > 0) {
            fireCooldown--;
            return;
        }

        // Find the nearest hostile mob within range.
        EntityLivingBase target = findNearestHostile();
        if (target == null) {
            return;
        }

        // Face the target.
        double dx = target.posX - this.posX;
        double dy = target.posY + target.getEyeHeight() - (this.posY + this.getEyeHeight());
        double dz = target.posZ - this.posZ;
        this.rotationYaw = (float)(Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        this.rotationPitch = (float)(-(Math.atan2(dy, MathHelper.sqrt(dx*dx + dz*dz)) * 180.0D / Math.PI));

        // Fire.
        fireAt(target, dx, dy, dz);
        fireCooldown = definition.fireRateTicks();
    }

    @SuppressWarnings("unchecked")
    private EntityLivingBase findNearestHostile() {
        double range = definition.targetRange();
        List<EntityLivingBase> candidates = this.world.getEntitiesWithinAABB(
                EntityLivingBase.class,
                this.getEntityBoundingBox().expand(range, range, range));

        EntityLivingBase nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (EntityLivingBase entity : candidates) {
            // Target hostile mobs; skip players, turrets and friendly entities.
            if (entity == this) continue;
            if (entity instanceof EntityPlayer) continue;
            if (entity instanceof EntityTungTurret) continue;
            if (entity instanceof EntityNinja) continue;
            if (!(entity instanceof net.minecraft.entity.monster.EntityMob)) continue;
            // Skip dead entities.
            if (entity.isDead) continue;
            // Require line-of-sight.
            if (!this.getEntitySenses().canSee(entity)) continue;

            double dist = this.getDistanceSq(entity);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = entity;
            }
        }
        return nearest;
    }

    private void fireAt(EntityLivingBase target, double dx, double dy, double dz) {
        // TODO: replace with EntityNormalBullet / EntityExplosiveBullet / etc.
        //       once those projectile classes are implemented.
        EntityArrow arrow = new net.minecraft.entity.projectile.EntityTippedArrow(this.world);
        arrow.setPosition(this.posX, this.posY + this.getEyeHeight(), this.posZ);

        double speed = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        arrow.motionX = (dx / speed) * 1.6D;
        arrow.motionY = (dy / speed) * 1.6D + 0.2D;
        arrow.motionZ = (dz / speed) * 1.6D;

        // Apply fire to arrow for fire turrets.
        if (definition.type() == TurretDefinition.TurretType.FIRE) {
            arrow.setFire(100);
        }

        this.world.spawnEntity(arrow);
        this.playSound(net.minecraft.init.SoundEvents.ENTITY_ARROW_SHOOT, 1.0F, 1.0F / (this.rand.nextFloat() * 0.4F + 0.8F));
    }

    // -------------------------------------------------------------------------
    // Drops: none (turrets are placed structures)
    // -------------------------------------------------------------------------

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        // No drops — turrets are crafted blocks, not mob loot.
    }

    @Override
    protected net.minecraft.item.Item getDropItem() {
        return null;
    }

    // -------------------------------------------------------------------------
    // Sounds: none by default
    // -------------------------------------------------------------------------

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return null; }

    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource damageSourceIn) { return net.minecraft.init.SoundEvents.UI_BUTTON_CLICK; }

    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.init.SoundEvents.ENTITY_ITEM_BREAK; }

    // -------------------------------------------------------------------------
    // Does NOT despawn
    // -------------------------------------------------------------------------

    @Override
    protected boolean canDespawn() {
        return false;
    }

    // -------------------------------------------------------------------------
    // NBT: persist the definition tier so saves/loads work.
    // -------------------------------------------------------------------------

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setString("TurretDefId", definition.id());
        tag.setInteger("FireCooldown", fireCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.fireCooldown = tag.getInteger("FireCooldown");

        // Restore the correct definition from saved NBT.
        // The no-arg constructor defaults to NORMAL_T1, so we must
        // overwrite it with the actual variant that was saved.
        if (tag.hasKey("TurretDefId")) {
            TurretDefinition restored = TurretDefinitions.byId(tag.getString("TurretDefId"));
            if (restored != null) {
                this.definition = restored;
            }
        }

        // Re-apply definition-driven attributes — applyEntityAttributes()
        // already ran with the default definition before NBT was read.
        // super.readEntityFromNBT() already restored health from NBT based on
        // the OLD max health.  We must capture that value before changing max.
        float savedHealth = this.getHealth();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH)
                .setBaseValue(definition.health());
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE)
                .setBaseValue(definition.targetRange());
        // Restore the saved health so damage state is preserved.
        // Clamp to new max in case saved health exceeds it.
        this.setHealth(Math.min(savedHealth, this.getMaxHealth()));
    }

    // -------------------------------------------------------------------------
    // Accessor
    // -------------------------------------------------------------------------

    public TurretDefinition getDefinition() {
        return definition;
    }
}
