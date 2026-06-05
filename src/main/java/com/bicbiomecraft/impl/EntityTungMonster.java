package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/**
 * Tung Monster -- ground hostile mob.
 * Migrated to 1.13.2: EntityType parameter, registerAttributes, loot tables.
 */
public class EntityTungMonster extends EntityMob {

    public static EntityType<EntityTungMonster> TYPE;

    public EntityTungMonster(World world) {
        super(TYPE, world);
        this.isImmuneToFire = false;

        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.0D, false));
        this.tasks.addTask(5, new EntityAIWander(this, 1.0D));
        this.tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(7, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, true));

        net.minecraft.item.Item sword = ModItems.get("tung_sword");
        if (sword != null) {
            this.setItemStackToSlot(net.minecraft.inventory.EntityEquipmentSlot.MAINHAND, new ItemStack(sword));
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
                    && this.world.canSeeSky(new net.minecraft.util.math.BlockPos(
                            (int) this.posX, (int) (this.posY + this.height), (int) this.posZ))) {
                this.setFire(8);
            }
        }
    }

    // TODO: Convert drops to loot table (data/bicbiomecraft/loot_tables/entities/)

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() {
        return net.minecraft.init.SoundEvents.ENTITY_GHAST_AMBIENT;
    }

    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource src) {
        return net.minecraft.init.SoundEvents.ENTITY_GHAST_SCREAM;
    }

    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() {
        return net.minecraft.init.SoundEvents.ENTITY_ZOMBIE_DEATH;
    }

    @Override
    protected float getSoundVolume() { return 1.0F; }

    @Override
    public boolean canDespawn() { return true; }

    @Override
    public void writeAdditional(NBTTagCompound tag) { super.writeAdditional(tag); }

    @Override
    public void readAdditional(NBTTagCompound tag) { super.readAdditional(tag); }
}
