package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/**
 * Ninja — friendly mob that hunts hostile mobs.
 *
 * Consolidated from: EntityNinja (V7.0)
 * Stats: 50 HP, 8 attack, 1.0 speed.
 * AI: wander, look idle, avoid players (friendly), attacks zombies/skeletons/endermen/creepers.
 * Tempted by NinjaEmblem item (TODO: requires NinjaEmblem item class).
 * Held item: Tung Sword.
 * Does NOT despawn.
 */
public class EntityNinja extends EntityMob {

    public EntityNinja(World world) {
        super(world);
        this.setSize(0.6F, 1.8F);

        // AI tasks (registered in constructor per 1.7.10 pattern)
        this.tasks.addTask(0, new EntityAISwimming(this));
        // Avoid the player so it doesn't look threatening.
        this.tasks.addTask(1, new EntityAIAvoidEntity(this, EntityPlayer.class, 6.0F, 1.0D, 1.2D));
        // Attack specific hostile mobs on collide.
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.0D, false));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.0D, false));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.0D, false));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.0D, false));
        // TODO: add EntityAITempt once NinjaEmblem item class exists:
        //   this.tasks.addTask(3, new EntityAITempt(this, 1.0D, NinjaEmblem.ninjaEmblem, false));
        this.tasks.addTask(4, new EntityAIWander(this, 1.0D));
        this.tasks.addTask(5, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(6, new EntityAILookIdle(this));

        // Target hostile mobs within 30 blocks.
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityZombie.class, true));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntitySkeleton.class, true));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget(this, EntityEnderman.class, true));
        this.targetTasks.addTask(4, new EntityAINearestAttackableTarget(this, EntityCreeper.class, true));

        // Equip Tung Sword
        net.minecraft.item.Item sword = ModItems.get("tung_sword");
        if (sword != null) {
            this.setItemStackToSlot(net.minecraft.inventory.EntityEquipmentSlot.MAINHAND, new ItemStack(sword));
        }
    }

    // -------------------------------------------------------------------------
    // Attributes
    // -------------------------------------------------------------------------

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(50.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(1.0D);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(8.0D);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(30.0D);
    }


    // -------------------------------------------------------------------------
    // Drops
    // -------------------------------------------------------------------------

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        net.minecraft.item.Item chops = ModItems.get("tung_chops");
        if (chops != null) {
            this.dropItem(chops, 1 + this.rand.nextInt(2));
        }
    }

    @Override
    protected net.minecraft.item.Item getDropItem() {
        net.minecraft.item.Item chops = ModItems.get("tung_chops");
        return chops != null ? chops : net.minecraft.init.Items.ROTTEN_FLESH;
    }

    // -------------------------------------------------------------------------
    // Sounds (ghast — same as TungMonster definition)
    // -------------------------------------------------------------------------

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() {
        return net.minecraft.init.SoundEvents.ENTITY_GHAST_AMBIENT;
    }

    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource damageSourceIn) {
        return net.minecraft.init.SoundEvents.ENTITY_GHAST_SCREAM;
    }

    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() {
        return net.minecraft.init.SoundEvents.ENTITY_ZOMBIE_DEATH;
    }

    // -------------------------------------------------------------------------
    // Does NOT despawn
    // -------------------------------------------------------------------------

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
    }
}
