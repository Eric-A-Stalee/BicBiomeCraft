package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TurretDefinition;
import com.bicbiomecraft.data.TurretDefinitions;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.List;

/**
 * Parameterized turret entity.
 * Migrated to 1.13.2: EntityType parameter, registerAttributes.
 */
public class EntityTungTurret extends MonsterEntity {

    public static EntityType<EntityTungTurret> TYPE;

    private TurretDefinition definition;
    private int fireCooldown = 0;

    public EntityTungTurret(EntityType<? extends MonsterEntity> type, World world) {
        super(type, world);
        this.definition = TurretDefinitions.NORMAL_T1;
    }

    public EntityTungTurret(World world, TurretDefinition definition) {
        super(TYPE, world);
        this.definition = definition != null ? definition : TurretDefinitions.NORMAL_T1;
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

        LivingEntity target = findNearestHostile();
        if (target == null) return;

        double dx = target.getPosX() - this.getPosX();
        double dy = target.getPosY() + target.getEyeHeight() - (this.getPosY() + this.getEyeHeight());
        double dz = target.getPosZ() - this.getPosZ();
        this.rotationYaw = (float)(Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        this.rotationPitch = (float)(-(Math.atan2(dy, MathHelper.sqrt(dx*dx + dz*dz)) * 180.0D / Math.PI));

        fireAt(target, dx, dy, dz);
        fireCooldown = definition.fireRateTicks();
    }

    @SuppressWarnings("unchecked")
    private LivingEntity findNearestHostile() {
        double range = definition.targetRange();
        List<LivingEntity> candidates = this.world.getEntitiesWithinAABB(
                LivingEntity.class,
                this.getBoundingBox().grow(range, range, range));

        LivingEntity nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (LivingEntity entity : candidates) {
            if (entity == this || entity instanceof PlayerEntity || entity instanceof EntityTungTurret || entity instanceof EntityNinja) continue;
            if (!(entity instanceof net.minecraft.entity.monster.MonsterEntity)) continue;
            if (!entity.isAlive()) continue;
            if (!this.getEntitySenses().canSee(entity)) continue;
            double dist = this.getDistanceSq(entity);
            if (dist < nearestDist) { nearestDist = dist; nearest = entity; }
        }
        return nearest;
    }

    private void fireAt(LivingEntity target, double dx, double dy, double dz) {
        net.minecraft.entity.projectile.ArrowEntity arrow = new net.minecraft.entity.projectile.ArrowEntity(this.world, this);
        double speed = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        arrow.setMotion((dx / speed) * 1.6D, (dy / speed) * 1.6D + 0.2D, (dz / speed) * 1.6D);
        if (definition.type() == TurretDefinition.TurretType.FIRE) arrow.setFire(100);
        this.world.addEntity(arrow);
        this.playSound(net.minecraft.util.SoundEvents.ENTITY_ARROW_SHOOT, 1.0F, 1.0F / (this.rand.nextFloat() * 0.4F + 0.8F));
    }

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return null; }
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource src) { return net.minecraft.util.SoundEvents.UI_BUTTON_CLICK; }
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.util.SoundEvents.ENTITY_ITEM_BREAK; }

    @Override
    public boolean canDespawn(double distanceToClosestPlayer) { return false; }

    @Override
    public void writeAdditional(CompoundNBT tag) {
        super.writeAdditional(tag);
        tag.putString("TurretDefId", definition.id());
        tag.putInt("FireCooldown", fireCooldown);
    }

    @Override
    public void readAdditional(CompoundNBT tag) {
        super.readAdditional(tag);
        this.fireCooldown = tag.getInt("FireCooldown");
        if (tag.contains("TurretDefId")) {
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
