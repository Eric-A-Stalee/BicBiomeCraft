package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/**
 * Custom fireball fired by EntityTungBoss.
 *
 * Extends EntityLargeFireball so it reuses vanilla ghast-ball movement,
 * collision, and rendering.  The only override is a larger explosion radius
 * to make the boss feel threatening.
 *
 * Explosion strength: 3 (matches vanilla ghast = 1, charged creeper = 6).
 */
public class EntityTungFireball extends EntityLargeFireball {

    public EntityTungFireball(World world) {
        super(world);
    }

    public EntityTungFireball(World world, EntityLivingBase shooter,
                              double accelX, double accelY, double accelZ) {
        super(world, shooter, accelX, accelY, accelZ);
        // Boost explosion power over vanilla ghast fireballs.
        // field_92057_e is the SRG name for explosionPower in 1.7.10
        this.explosionPower = 3;
    }

    // -------------------------------------------------------------------------
    // Nothing else to override — vanilla EntityLargeFireball handles flight,
    // impact and explosion.  Renderer sees EntityLargeFireball so it renders
    // as a ghast fireball unless a custom renderer is registered.
    // -------------------------------------------------------------------------
}
