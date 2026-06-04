package com.bicbiomecraft.impl.v1_7_10;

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
 * Wonderer — disguised hostile.  Looks passive but targets players and villagers.
 *
 * Consolidated from: EntityWonderer (V7.0)
 * Stats: 20 HP, 7–21 damage (min 7, uses random 7+rand.nextInt(15) on hit), 0.22 speed.
 * AI: wanders and looks idle (appears passive), attacks when player gets within
 *      5 blocks or when hit from any range. Retaliates via EntityAIHurtByTarget.
 * Targets: players (within 5 blocks) AND villagers.
 * Sounds: iron golem hurt/death.
 * Drops: iron ingot, red flower.
 * Does NOT despawn.
 *
 * The 7–21 damage range is applied in attackEntityAsMob by overriding
 * SharedMonsterAttributes.attackDamage with a per-hit random value.
 */
public class EntityWonderer extends EntityMob {

    public EntityWonderer(World world) {
        super(world);
        this.setSize(0.6F, 1.8F);

        this.tasks.addTask(1, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.0D, false));
        this.tasks.addTask(3, new EntityAIAttackOnCollide(this, EntityVillager.class, 1.0D, false));
        this.tasks.addTask(4, new EntityAIWander(this, 0.22D));
        this.tasks.addTask(5, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(6, new EntityAILookIdle(this));

        // Retaliate when hit from any range — this is the primary aggro trigger.
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, false));
        // Only notice players/villagers within followRange (5 blocks) — the surprise.
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityVillager.class, 0, false));
    }

    // -------------------------------------------------------------------------
    // Attributes
    // -------------------------------------------------------------------------

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.22D);
        // Base attack — overridden per-hit to produce the 7–21 range.
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(7.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(5.0D);
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.0D);
    }

    // Required in 1.7.10 to enable the EntityAI task system
    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    // -------------------------------------------------------------------------
    // Custom attack: 7–21 damage + knockback
    // -------------------------------------------------------------------------

    @Override
    public boolean attackEntityAsMob(net.minecraft.entity.Entity target) {
        // Randomise damage in range 7–21.
        float damage = 7.0F + this.rand.nextInt(15);
        boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        if (hit) {
            // Apply knockback
            float knockback = 1.0F;
            target.addVelocity(
                -Math.sin(this.rotationYaw * (float)Math.PI / 180.0F) * knockback * 0.5F,
                0.1D,
                 Math.cos(this.rotationYaw * (float)Math.PI / 180.0F) * knockback * 0.5F);
        }
        return hit;
    }

    // -------------------------------------------------------------------------
    // Drops
    // -------------------------------------------------------------------------

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        // Iron ingot
        int ingotCount = 1 + this.rand.nextInt(2) + this.rand.nextInt(1 + looting);
        this.dropItem(Items.iron_ingot, ingotCount);
        // Red flower (rose) — dropped as an ItemStack from the block's item form.
        if (this.rand.nextInt(3) == 0) {
            // net.minecraft.item.Item.getItemFromBlock resolves Block → Item in 1.7.10.
            net.minecraft.item.Item redFlowerItem = net.minecraft.item.Item.getItemFromBlock(Blocks.red_flower);
            if (redFlowerItem != null) {
                this.dropItem(redFlowerItem, 1);
            }
        }
    }

    @Override
    protected net.minecraft.item.Item getDropItem() {
        return Items.iron_ingot;
    }

    // -------------------------------------------------------------------------
    // Sounds (iron golem)
    // -------------------------------------------------------------------------

    @Override
    protected String getLivingSound() {
        return null;  // iron golems have no ambient sound
    }

    @Override
    protected String getHurtSound() {
        return "mob.irongolem.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.irongolem.death";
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
