package com.bicbiomecraft.impl;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;

/**
 * Abstract base class for BicBiomeCraft hostile mobs.
 * Ported from V7.0's EntityEvilMob (tungmod2.common.EntityEvilMob).
 *
 * Adds two behaviors beyond vanilla Monster:
 * 1. Accelerated despawn in bright areas (noActionTime += 2 when brightness > 0.5)
 * 2. Pathfinding preference for darker areas
 *
 * Extended by: EntityTungMonster, EntityTungSoulEater
 * NOT extended by: EntityWonderer (disguised passive, shouldn't despawn in light),
 *                  EntityNinja (friendly mob, uses EntityGoodMob pattern)
 *
 * 1.18.2 mappings (same as 1.16.5 official mappings):
 * - aiStep(), noActionTime, setPathfindingMalus(), getWalkTargetValue(),
 *   getMaxLocalRawBrightness() all unchanged from 1.16.5
 * - PathNodeType -> BlockPathTypes (1.17+ rename)
 */
public abstract class EntityEvilMob extends Monster {

    protected EntityEvilMob(EntityType<? extends Monster> type, Level world) {
        super(type, world);
        this.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 0.0F);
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
    public float getWalkTargetValue(BlockPos pos, LevelReader world) {
        // V7.0 EntityEvilMob.a(int,int,int): prefers darker areas
        return 0.5F - world.getMaxLocalRawBrightness(pos) / 15.0F;
    }
}
