package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/**
 * Tung Monster — ground hostile mob.
 *
 * Consolidated from: EntityTungMonster (V7.0)
 * Stats: 50 HP, 6 attack, burns in sunlight, drops TungChops + arrows.
 * Sounds: ghast moan/scream, zombie death.
 * Held item: Tung Sword.
 */
public class EntityTungMonster extends EntityMob {

    public EntityTungMonster(World world) {
        super(world);
        this.setSize(0.6F, 1.8F);
        this.isImmuneToFire = false;

        // AI tasks (registered in constructor per 1.7.10 pattern)
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.0D, false));
        this.tasks.addTask(5, new EntityAIWander(this, 1.0D));
        this.tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(7, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, true));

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
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(6.0D);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(40.0D);
    }


    // -------------------------------------------------------------------------
    // Sunlight combustion
    // -------------------------------------------------------------------------

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        if (!this.world.isRemote && this.world.isDaytime()) {
            float brightness = this.getBrightness();
            // Check sky exposure — same pattern used by zombies/skeletons.
            if (brightness > 0.5F
                    && this.rand.nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F
                    && this.world.canSeeSky(new net.minecraft.util.math.BlockPos(
                            (int) this.posX,
                            (int) (this.posY + this.height),
                            (int) this.posZ))) {
                this.setFire(8);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Drops
    // -------------------------------------------------------------------------

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        // Drop TungChops
        net.minecraft.item.Item chops = ModItems.get("tung_chops");
        if (chops != null) {
            int count = 1 + this.rand.nextInt(3) + this.rand.nextInt(1 + looting);
            this.dropItem(chops, count);
        }
        // Drop arrows
        if (recentlyHit || this.rand.nextInt(3) == 0) {
            int arrows = 1 + this.rand.nextInt(2);
            this.dropItem(Items.ARROW, arrows);
        }
    }

    @Override
    protected net.minecraft.item.Item getDropItem() {
        net.minecraft.item.Item chops = ModItems.get("tung_chops");
        return chops != null ? chops : Items.ROTTEN_FLESH;
    }

    // -------------------------------------------------------------------------
    // Sounds (ghast ambient/hurt, zombie death)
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

    @Override
    protected float getSoundVolume() {
        return 1.0F;
    }

    // -------------------------------------------------------------------------
    // NBT
    // -------------------------------------------------------------------------

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
    }

    // -------------------------------------------------------------------------
    // Misc overrides
    // -------------------------------------------------------------------------

    /** Despawns like a normal hostile unless prevented by definition. */
    @Override
    protected boolean canDespawn() {
        return true;
    }
}
