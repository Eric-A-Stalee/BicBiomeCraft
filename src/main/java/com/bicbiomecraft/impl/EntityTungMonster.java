package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.World;

/**
 * Tung Monster -- ground hostile mob.
 * Migrated to 1.13.2: EntityType parameter, registerAttributes, loot tables.
 */
public class EntityTungMonster extends EntityEvilMob {

    public static EntityType<EntityTungMonster> TYPE;

    public EntityTungMonster(EntityType<? extends MonsterEntity> type, World world) {
        super(type, world);
        // isImmuneToFire is now set in EntityType.Builder

        this.goalSelector.addGoal(0, new SwimGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomWalkingGoal(this, 1.0D));
        this.goalSelector.addGoal(6, new LookAtGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.addGoal(7, new LookRandomlyGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal(this, PlayerEntity.class, true));

        net.minecraft.item.Item sword = ModItems.get("tung_sword");
        if (sword != null) {
            this.setItemStackToSlot(net.minecraft.inventory.EquipmentSlotType.MAINHAND, new ItemStack(sword));
        }
    }

    @Override
    protected void registerAttributes() {
        super.registerAttributes();
        this.getAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(50.0D);
        this.getAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(1.0D);
        this.getAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(6.0D);
        this.getAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(40.0D);
    }

    @Override
    public void livingTick() {
        super.livingTick();
        if (!this.world.isRemote && this.world.isDaytime()) {
            float brightness = this.getBrightness();
            if (brightness > 0.5F
                    && this.rand.nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F
                    && this.world.canBlockSeeSky(new net.minecraft.util.math.BlockPos(
                            (int) this.getPosX(), (int) (this.getPosY() + this.getHeight()), (int) this.getPosZ()))) {
                this.setFire(8);
            }
        }
    }

    // TODO: Convert drops to loot table (data/bicbiomecraft/loot_tables/entities/)

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() {
        return net.minecraft.util.SoundEvents.ENTITY_GHAST_AMBIENT;
    }

    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource src) {
        return net.minecraft.util.SoundEvents.ENTITY_GHAST_SCREAM;
    }

    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() {
        return net.minecraft.util.SoundEvents.ENTITY_ZOMBIE_DEATH;
    }

    @Override
    protected float getSoundVolume() { return 1.0F; }

    @Override
    public boolean canDespawn(double distanceToClosestPlayer) { return true; }

    @Override
    public void writeAdditional(CompoundNBT tag) { super.writeAdditional(tag); }

    @Override
    public void readAdditional(CompoundNBT tag) { super.readAdditional(tag); }
}
