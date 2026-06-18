package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TurretDefinition;
import com.bicbiomecraft.data.TurretDefinitions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import java.util.List;

public class EntityTungTurret extends Monster {
    public static EntityType<EntityTungTurret> TYPE;
    private TurretDefinition definition;
    private int fireCooldown = 0;
    public EntityTungTurret(EntityType<? extends Monster> type, Level world) { super(type, world); this.definition = TurretDefinitions.NORMAL_T1; }
    public EntityTungTurret(Level world, TurretDefinition definition) { super(TYPE, world); this.definition = definition != null ? definition : TurretDefinitions.NORMAL_T1; }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 6.0D).add(Attributes.MOVEMENT_SPEED, 0.0D).add(Attributes.FOLLOW_RANGE, 32.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }
    @Override public void aiStep() {
        super.aiStep(); if (this.level().isClientSide) return;
        if (fireCooldown > 0) { fireCooldown--; return; }
        LivingEntity target = findNearestHostile();
        if (target == null) return;
        double dx=target.getX()-this.getX(),dy=target.getY()+target.getEyeHeight()-(this.getY()+this.getEyeHeight()),dz=target.getZ()-this.getZ();
        this.setYRot((float)(Math.atan2(dz,dx)*180.0D/Math.PI)-90.0F);
        this.setXRot((float)(-(Math.atan2(dy,Math.sqrt(dx*dx+dz*dz))*180.0D/Math.PI)));
        fireAt(target,dx,dy,dz); fireCooldown = definition.fireRateTicks();
    }
    private LivingEntity findNearestHostile() {
        double range = definition.targetRange();
        List<LivingEntity> candidates = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(range, range, range));
        LivingEntity nearest = null; double nearestDist = Double.MAX_VALUE;
        for (LivingEntity entity : candidates) {
            if (entity==this||entity instanceof Player||entity instanceof EntityTungTurret||entity instanceof EntityNinja) continue;
            if (!(entity instanceof Monster)) continue;
            if (!entity.isAlive()||!this.getSensing().hasLineOfSight(entity)) continue;
            double dist=this.distanceToSqr(entity); if (dist<nearestDist) { nearestDist=dist; nearest=entity; }
        }
        return nearest;
    }
    private void fireAt(LivingEntity target, double dx, double dy, double dz) {
        Arrow arrow = new Arrow(this.level(), this, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
        double speed = Math.sqrt(dx*dx+dy*dy+dz*dz);
        arrow.setDeltaMovement((dx/speed)*1.6D,(dy/speed)*1.6D+0.2D,(dz/speed)*1.6D);
        if (definition.type() == TurretDefinition.TurretType.FIRE) arrow.igniteForSeconds(100);
        this.level().addFreshEntity(arrow);
        this.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F/(this.random.nextFloat()*0.4F+0.8F));
    }
    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource src) { return SoundEvents.UI_BUTTON_CLICK.value(); }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.GENERIC_EXPLODE.value(); }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putString("TurretDefId",definition.id()); tag.putInt("FireCooldown",fireCooldown); }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag); this.fireCooldown=tag.getInt("FireCooldown");
        if (tag.contains("TurretDefId")) { TurretDefinition r=TurretDefinitions.byId(tag.getString("TurretDefId")); if (r!=null) this.definition=r; }
        float sh=this.getHealth(); this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(definition.health());
        this.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(definition.targetRange()); this.setHealth(Math.min(sh,this.getMaxHealth()));
    }
    public TurretDefinition getDefinition() { return definition; }
}
