package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/**
 * Wonderer -- disguised hostile. Migrated to 1.13.2.
 */
public class EntityWonderer extends EntityMob {

    public static EntityType<EntityWonderer> TYPE;

    public EntityWonderer(World world) {
        super(TYPE, world);
        this.tasks.addTask(1, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.0D, false));
        this.tasks.addTask(4, new EntityAIWander(this, 0.22D));
        this.tasks.addTask(5, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(6, new EntityAILookIdle(this));
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, true));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityVillager.class, false));
    }

    @Override
    protected void registerAttributes() {
        super.registerAttributes();
        this.getAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(20.0D);
        this.getAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.22D);
        this.getAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(7.0D);
        this.getAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(5.0D);
    }

    @Override
    public boolean attackEntityAsMob(net.minecraft.entity.Entity target) {
        float damage = 7.0F + this.rand.nextInt(15);
        boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        if (hit) {
            target.addVelocity(
                -Math.sin(this.rotationYaw * (float)Math.PI / 180.0F) * 0.5F,
                0.1D,
                 Math.cos(this.rotationYaw * (float)Math.PI / 180.0F) * 0.5F);
        }
        return hit;
    }

    // TODO: Convert drops to loot table

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() { return null; }
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(DamageSource src) { return net.minecraft.init.SoundEvents.ENTITY_IRON_GOLEM_HURT; }
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() { return net.minecraft.init.SoundEvents.ENTITY_IRON_GOLEM_DEATH; }

    @Override
    public boolean canDespawn() { return false; }

    @Override
    public void writeAdditional(NBTTagCompound tag) { super.writeAdditional(tag); }
    @Override
    public void readAdditional(NBTTagCompound tag) { super.readAdditional(tag); }
}
