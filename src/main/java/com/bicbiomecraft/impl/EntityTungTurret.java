package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TurretDefinition;
import com.bicbiomecraft.data.TurretDefinitions;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.List;

/**
 * Parameterized turret entity.
 * Migrated to 1.16.5 official mappings.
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

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MonsterEntity.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 6.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.0D)
            .add(Attributes.FOLLOW_RANGE, 32.0D)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level.isClientSide) return;
        if (fireCooldown > 0) { fireCooldown--; return; }

        LivingEntity target = findNearestHostile();
        if (target == null) return;

        double dx = target.getX() - this.getX();
        double dy = target.getY() + target.getEyeHeight() - (this.getY() + this.getEyeHeight());
        double dz = target.getZ() - this.getZ();
        this.yRot = (float)(Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        this.xRot = (float)(-(Math.atan2(dy, MathHelper.sqrt(dx*dx + dz*dz)) * 180.0D / Math.PI));

        fireAt(target, dx, dy, dz);
        fireCooldown = definition.fireRateTicks();
    }

    @SuppressWarnings("unchecked")
    private LivingEntity findNearestHostile() {
        double range = definition.targetRange();
        List<LivingEntity> candidates = this.level.getEntitiesOfClass(
                LivingEntity.class,
                this.getBoundingBox().inflate(range, range, range));

        LivingEntity nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (LivingEntity entity : candidates) {
            if (entity == this || entity instanceof PlayerEntity || entity instanceof EntityTungTurret || entity instanceof EntityNinja) continue;
            if (!(entity instanceof net.minecraft.entity.monster.MonsterEntity)) continue;
            if (!entity.isAlive()) continue;
            if (!this.getSensing().canSee(entity)) continue;
            double dist = this.distanceToSqr(entity);
            if (dist < nearestDist) { nearestDist = dist; nearest = entity; }
        }
        return nearest;
    }

    private void fireAt(LivingEntity target, double dx, double dy, double dz) {
        net.minecraft.entity.projectile.ArrowEntity arrow = new net.minecraft.entity.projectile.ArrowEntity(this.level, this);
        double speed = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        arrow.setDeltaMovement((dx / speed) * 1.6D, (dy / speed) * 1.6D + 0.2D, (dz / speed) * 1.6D);
        if (definition.type() == TurretDefinition.TurretType.FIRE) arrow.setSecondsOnFire(100);
        this.level.addFreshEntity(arrow);
        this.playSound(net.minecraft.util.SoundEvents.ARROW_SHOOT, 1.0F, 1.0F / (this.random.nextFloat() * 0.4F + 0.8F));
    }

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return null; }
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource src) { return net.minecraft.util.SoundEvents.UI_BUTTON_CLICK; }
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.util.SoundEvents.ITEM_BREAK; }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("TurretDefId", definition.id());
        tag.putInt("FireCooldown", fireCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        this.fireCooldown = tag.getInt("FireCooldown");
        if (tag.contains("TurretDefId")) {
            TurretDefinition restored = TurretDefinitions.byId(tag.getString("TurretDefId"));
            if (restored != null) this.definition = restored;
        }
        float savedHealth = this.getHealth();
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(definition.health());
        this.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(definition.targetRange());
        this.setHealth(Math.min(savedHealth, this.getMaxHealth()));
    }

    public TurretDefinition getDefinition() { return definition; }
}
