package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TurretDefinition;
import com.bicbiomecraft.data.TurretDefinitions;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.List;

/**
 * Parameterized turret entity.
 * Migrated to 1.13.2: EntityType parameter, registerAttributes.
 */
public class EntityTungTurret extends EntityMob {

    public static EntityType<EntityTungTurret> TYPE;

    private TurretDefinition definition;
    private int fireCooldown = 0;

    public EntityTungTurret(World world, TurretDefinition definition) {
        super(TYPE, world);
        this.definition = definition;
    }

    public EntityTungTurret(World world) {
        this(world, TurretDefinitions.NORMAL_T1);
    }

    @Override
    protected void registerAttributes() {
        super.registerAttributes();
        this.getAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(definition != null ? definition.health() : 6.0D);
        this.getAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        this.getAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(definition != null ? definition.targetRange() : 32.0D);
        this.getAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
    }

    @Override
    public void livingTick() {
        super.livingTick();
        if (this.world.isRemote) return;
        if (fireCooldown > 0) { fireCooldown--; return; }

        EntityLivingBase target = findNearestHostile();
        if (target == null) return;

        double dx = target.posX - this.posX;
        double dy = target.posY + target.getEyeHeight() - (this.posY + this.getEyeHeight());
        double dz = target.posZ - this.posZ;
        this.rotationYaw = (float)(Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        this.rotationPitch = (float)(-(Math.atan2(dy, MathHelper.sqrt(dx*dx + dz*dz)) * 180.0D / Math.PI));

        fireAt(target, dx, dy, dz);
        fireCooldown = definition.fireRateTicks();
    }

    @SuppressWarnings("unchecked")
    private EntityLivingBase findNearestHostile() {
        double range = definition.targetRange();
        List<EntityLivingBase> candidates = this.world.getEntitiesWithinAABB(
                EntityLivingBase.class,
                this.getBoundingBox().grow(range, range, range));

        EntityLivingBase nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (EntityLivingBase entity : candidates) {
            if (entity == this || entity instanceof EntityPlayer || entity instanceof EntityTungTurret || entity instanceof EntityNinja) continue;
            if (!(entity instanceof net.minecraft.entity.monster.EntityMob)) continue;
            if (!entity.isAlive()) continue;
            if (!this.getEntitySenses().canSee(entity)) continue;
            double dist = this.getDistanceSq(entity);
            if (dist < nearestDist) { nearestDist = dist; nearest = entity; }
        }
        return nearest;
    }

    private void fireAt(EntityLivingBase target, double dx, double dy, double dz) {
        EntityArrow arrow = new net.minecraft.entity.projectile.EntityTippedArrow(this.world);
        arrow.setPosition(this.posX, this.posY + this.getEyeHeight(), this.posZ);
        double speed = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        arrow.motionX = (dx / speed) * 1.6D;
        arrow.motionY = (dy / speed) * 1.6D + 0.2D;
        arrow.motionZ = (dz / speed) * 1.6D;
        if (definition.type() == TurretDefinition.TurretType.FIRE) arrow.setFire(100);
        this.world.spawnEntity(arrow);
        this.playSound(net.minecraft.init.SoundEvents.ENTITY_ARROW_SHOOT, 1.0F, 1.0F / (this.rand.nextFloat() * 0.4F + 0.8F));
    }

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return null; }
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource src) { return net.minecraft.init.SoundEvents.UI_BUTTON_CLICK; }
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.init.SoundEvents.ENTITY_ITEM_BREAK; }

    @Override
    public boolean canDespawn() { return false; }

    @Override
    public void writeAdditional(NBTTagCompound tag) {
        super.writeAdditional(tag);
        tag.setString("TurretDefId", definition.id());
        tag.setInt("FireCooldown", fireCooldown);
    }

    @Override
    public void readAdditional(NBTTagCompound tag) {
        super.readAdditional(tag);
        this.fireCooldown = tag.getInt("FireCooldown");
        if (tag.hasKey("TurretDefId")) {
            TurretDefinition restored = TurretDefinitions.byId(tag.getString("TurretDefId"));
            if (restored != null) this.definition = restored;
        }
        float savedHealth = this.getHealth();
        this.getAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(definition.health());
        this.getAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(definition.targetRange());
        this.setHealth(Math.min(savedHealth, this.getMaxHealth()));
    }

    public TurretDefinition getDefinition() { return definition; }
}
