package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.World;

/**
 * Tung Monster -- ground hostile mob.
 *
 * Migrated to 1.16.5:
 * - SharedMonsterAttributes -> Attributes
 * - registerAttributes() -> static createAttributes() + GlobalEntityTypeAttributes.put()
 * - livingTick() -> aiStep()
 * - this.world -> this.level
 * - this.rand -> this.random
 * - getPosX/Y/Z() -> getX/Y/Z()
 * - getHeight() -> getBbHeight()
 * - setItemStackToSlot() -> setItemSlot()
 * - canBlockSeeSky() -> canSeeSky()
 */
public class EntityTungMonster extends EntityEvilMob {

    public static EntityType<EntityTungMonster> TYPE;

    public EntityTungMonster(EntityType<? extends MonsterEntity> type, World world) {
        super(type, world);

        this.goalSelector.addGoal(0, new SwimGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomWalkingGoal(this, 1.0D));
        this.goalSelector.addGoal(6, new LookAtGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.addGoal(7, new LookRandomlyGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, PlayerEntity.class, true));

        net.minecraft.item.Item sword = ModItems.get("tung_sword");
        if (sword != null) {
            this.setItemSlot(net.minecraft.inventory.EquipmentSlotType.MAINHAND, new ItemStack(sword));
        }
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MonsterEntity.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 50.0D)
            .add(Attributes.MOVEMENT_SPEED, 1.0D)
            .add(Attributes.ATTACK_DAMAGE, 6.0D)
            .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level.isClientSide && this.level.isDay()) {
            float brightness = this.getBrightness();
            if (brightness > 0.5F
                    && this.random.nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F
                    && this.level.canSeeSky(new net.minecraft.util.math.BlockPos(
                            (int) this.getX(), (int) (this.getY() + this.getBbHeight()), (int) this.getZ()))) {
                this.setSecondsOnFire(8);
            }
        }
    }

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() {
        return net.minecraft.util.SoundEvents.GHAST_AMBIENT;
    }

    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource src) {
        return net.minecraft.util.SoundEvents.GHAST_SCREAM;
    }

    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() {
        return net.minecraft.util.SoundEvents.ZOMBIE_DEATH;
    }

    @Override
    protected float getSoundVolume() { return 1.0F; }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) { return true; }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) { super.addAdditionalSaveData(tag); }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) { super.readAdditionalSaveData(tag); }
}
