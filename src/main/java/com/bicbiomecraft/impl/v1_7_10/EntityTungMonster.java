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
 * Tung Monster — flying hostile mob.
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
        // Flying mobs don't use standard ground navigation.
        // NoClip lets the entity move freely through the air.
        this.noClip = false;
        this.isImmuneToFire = false;

        // AI tasks (registered in constructor per 1.7.10 pattern)
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.0D, false));
        this.tasks.addTask(5, new EntityAIWander(this, 1.0D));
        this.tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(7, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));

        // Equip Tung Sword
        net.minecraft.item.Item sword = ModItems.get("tung_sword");
        if (sword != null) {
            this.setCurrentItemOrArmor(0, new ItemStack(sword));
        }
    }

    // -------------------------------------------------------------------------
    // Attributes
    // -------------------------------------------------------------------------

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(50.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.0D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(6.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(40.0D);
    }

    // Required in 1.7.10 to enable the EntityAI task system
    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    // -------------------------------------------------------------------------
    // Sunlight combustion
    // -------------------------------------------------------------------------

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        if (!this.worldObj.isRemote && this.worldObj.isDaytime()) {
            float brightness = this.getBrightness(1.0F);
            // Check sky exposure — same pattern used by zombies/skeletons.
            if (brightness > 0.5F
                    && this.rand.nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F
                    && this.worldObj.canBlockSeeTheSky(
                            (int) this.posX,
                            (int) (this.posY + this.height),
                            (int) this.posZ)) {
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
            this.dropItem(Items.arrow, arrows);
        }
    }

    @Override
    protected net.minecraft.item.Item getDropItem() {
        net.minecraft.item.Item chops = ModItems.get("tung_chops");
        return chops != null ? chops : Items.rotten_flesh;
    }

    // -------------------------------------------------------------------------
    // Sounds (ghast ambient/hurt, zombie death)
    // -------------------------------------------------------------------------

    @Override
    protected String getLivingSound() {
        return "mob.ghast.moan";
    }

    @Override
    protected String getHurtSound() {
        return "mob.ghast.scream";
    }

    @Override
    protected String getDeathSound() {
        return "mob.zombiedeath";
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
