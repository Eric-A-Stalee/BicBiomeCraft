package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.world.World;

/**
 * Abstract base class for BicBiomeCraft hostile mobs.
 * Ported from V7.0's EntityEvilMob (tungmod2.common.EntityEvilMob).
 *
 * Adds two behaviors beyond vanilla MonsterEntity:
 * 1. Accelerated despawn in bright areas (noActionTime += 2 when brightness > 0.5)
 * 2. Pathfinding preference for darker areas
 *
 * Extended by: EntityTungMonster, EntityTungSoulEater
 * NOT extended by: EntityWonderer (disguised passive, shouldn't despawn in light),
 *                  EntityNinja (friendly mob, uses EntityGoodMob pattern)
 *
 * 1.16.5 mappings:
 * - livingTick() -> aiStep()
 * - idleTime -> noActionTime
 * - setPathPriority() -> setPathfindingMalus()
 * - getBlockPathWeight() -> getWalkTargetValue()
 * - getLight() -> getMaxLocalRawBrightness()
 */
public abstract class EntityEvilMob extends MonsterEntity {

    protected EntityEvilMob(EntityType<? extends MonsterEntity> type, World world) {
        super(type, world);
        this.setPathfindingMalus(PathNodeType.DANGER_FIRE, 0.0F);
    }

    @Override
    public void aiStep() {
        // V7.0 EntityEvilMob.c(): accelerate despawn counter in bright areas
        float brightness = this.getBrightness();
        if (brightness > 0.5F) {
            this.noActionTime += 2;
        }
        super.aiStep();
    }

    @Override
    public float getWalkTargetValue(net.minecraft.util.math.BlockPos pos,
                                     net.minecraft.world.IWorldReader world) {
        // V7.0 EntityEvilMob.a(int,int,int): prefers darker areas
        return 0.5F - world.getMaxLocalRawBrightness(pos) / 15.0F;
    }
}
