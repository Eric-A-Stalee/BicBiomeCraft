package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.world.World;

/**
 * Custom fireball fired by EntityTungBoss.
 *
 * Extends FireballEntity so it reuses vanilla ghast-ball movement,
 * collision, and rendering.  The only override is a larger explosion radius
 * to make the boss feel threatening.
 *
 * Explosion strength: 3 (matches vanilla ghast = 1, charged creeper = 6).
 *
 * Migrated to 1.14.4:
 * - FireballEntity(World) constructor removed
 * - Use EntityType-based constructor
 */
public class EntityTungFireball extends FireballEntity {

    public EntityTungFireball(EntityType<? extends FireballEntity> type, World world) {
        super(type, world);
    }

    public EntityTungFireball(World world, LivingEntity shooter,
                              double accelX, double accelY, double accelZ) {
        super(world, shooter, accelX, accelY, accelZ);
        // Boost explosion power over vanilla ghast fireballs.
        this.explosionPower = 3;
    }

    // -------------------------------------------------------------------------
    // Nothing else to override -- vanilla FireballEntity handles flight,
    // impact and explosion.  Renderer sees FireballEntity so it renders
    // as a ghast fireball unless a custom renderer is registered.
    // -------------------------------------------------------------------------
}
