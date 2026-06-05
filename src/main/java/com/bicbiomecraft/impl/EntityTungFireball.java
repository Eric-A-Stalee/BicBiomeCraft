package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.world.World;

/**
 * Custom fireball fired by EntityTungBoss.
 * Migrated to 1.16.5 official mappings.
 */
public class EntityTungFireball extends FireballEntity {

    public EntityTungFireball(EntityType<? extends FireballEntity> type, World world) {
        super(type, world);
    }

    public EntityTungFireball(World world, LivingEntity shooter,
                              double accelX, double accelY, double accelZ) {
        super(world, shooter, accelX, accelY, accelZ);
        this.explosionPower = 3;
    }
}
