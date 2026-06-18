package com.bicbiomecraft.impl;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.Level;

public class EntityTungFireball extends LargeFireball {
    public EntityTungFireball(EntityType<? extends LargeFireball> type, Level world) { super(type, world); }
    public EntityTungFireball(Level world, LivingEntity shooter, double accelX, double accelY, double accelZ) {
        super(world, shooter, new net.minecraft.world.phys.Vec3(accelX, accelY, accelZ), 3);
    }
}
