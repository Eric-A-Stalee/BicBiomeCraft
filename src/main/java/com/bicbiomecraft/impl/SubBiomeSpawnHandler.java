package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Spawn filtering for Fabric 1.20.1.
 *
 * Replaces Forge's MobSpawnEvent.FinalizeSpawn + EntityJoinLevelEvent.
 * Uses ServerEntityEvents.ENTITY_LOAD to check and cancel spawns of
 * hostile mobs in peaceful zones, nether mobs outside nether zones,
 * and mooshrooms outside mushroom zones.
 *
 * NOTE: This is a simplified port. Forge's setSpawnCancelled() prevents
 * the mob from ever being added to the world. Fabric's ENTITY_LOAD fires
 * after the entity is created but we can discard it. For perfect parity,
 * a Mixin on Mob.checkSpawnRules would be needed.
 */
public class SubBiomeSpawnHandler {

    private static ParameterizedBiome lookupPB(Holder<Biome> holder) {
        var keyOpt = holder.unwrapKey();
        return keyOpt.isPresent() ? ParameterizedBiome.getByKey(keyOpt.get()) : null;
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!(world instanceof ServerLevel)) return;
            if (!shouldFilter(entity)) return;

            int x = Mth.floor(entity.getX());
            int z = Mth.floor(entity.getZ());
            ParameterizedBiome pb = lookupPB(world.getBiome(new BlockPos(x, 64, z)));
            if (pb == null) return;

            int cx = x >> 4, cz = z >> 4;
            ZoneStorage storage = ZoneStorage.get(world);
            ZoneType zone = storage.getOrAssignZone(world, cx, cz, pb.getDefinition().type());

            if (zone.suppressesHostileMobs() && isHostileMob(entity)) {
                entity.discard();
                return;
            }
            if (isNetherMob(entity)) {
                if (!zone.spawnsNetherMobs()) {
                    entity.discard();
                } else if (entity instanceof Ghast && zone == ZoneType.NETHER_HYBRID) {
                    entity.discard();
                }
                return;
            }
            if (entity instanceof MushroomCow && !zone.spawnsMooshrooms()) {
                entity.discard();
            }
        });
    }

    private static boolean shouldFilter(Entity entity) {
        return isHostileMob(entity) || isNetherMob(entity) || entity instanceof MushroomCow;
    }

    private static boolean isNetherMob(Entity entity) {
        return entity instanceof ZombifiedPiglin
            || entity instanceof MagmaCube
            || entity instanceof Ghast;
    }

    private static boolean isHostileMob(Entity entity) {
        return entity instanceof Monster
            || entity instanceof Ghast
            || entity instanceof MagmaCube
            || entity instanceof Slime;
    }
}
