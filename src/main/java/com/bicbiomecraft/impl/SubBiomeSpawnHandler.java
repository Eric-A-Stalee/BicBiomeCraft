package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.entity.monster.GhastEntity;
import net.minecraft.entity.monster.MagmaCubeEntity;
import net.minecraft.entity.monster.ZombifiedPiglinEntity;
import net.minecraft.entity.passive.MooshroomEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;

/**
 * Position-dependent mob spawn filtering based on sub-biome zones.
 * Migrated to 1.16.5:
 * - ZombiePigmanEntity -> ZombifiedPiglinEntity (Nether Update)
 * - isRemote -> isClientSide
 * - getPosX/Z() -> getX/Z()
 */
public class SubBiomeSpawnHandler {

    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getEntity() == null || event.getWorld() == null) return;

        net.minecraft.world.IWorld iworld = event.getWorld();
        if (!(iworld instanceof World)) return;
        World world = (World) iworld;
        int x = MathHelper.floor(event.getX());
        int z = MathHelper.floor(event.getZ());

        Biome biome = world.getBiome(new net.minecraft.util.math.BlockPos(x, 0, z));
        ParameterizedBiome pb = ParameterizedBiome.getByBiome(biome);
        if (pb == null) return;

        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        ZoneStorage storage = ZoneStorage.get(world);
        ZoneType zone = storage.getOrAssignZone(world, chunkX, chunkZ, pb.getDefinition().type());

        if (zone.suppressesHostileMobs() && isHostileMob(event.getEntity())) {
            event.setResult(Event.Result.DENY);
            return;
        }

        if (isNetherMob(event.getEntity())) {
            if (!zone.spawnsNetherMobs()) {
                event.setResult(Event.Result.DENY);
            } else if (event.getEntity() instanceof GhastEntity && zone == ZoneType.NETHER_HYBRID) {
                event.setResult(Event.Result.DENY);
            }
            return;
        }

        if (event.getEntity() instanceof MooshroomEntity) {
            if (!zone.spawnsMooshrooms()) {
                event.setResult(Event.Result.DENY);
            }
            return;
        }
    }

    private static boolean isNetherMob(net.minecraft.entity.Entity entity) {
        return entity instanceof ZombifiedPiglinEntity
            || entity instanceof MagmaCubeEntity
            || entity instanceof GhastEntity;
    }

    private static boolean isHostileMob(net.minecraft.entity.Entity entity) {
        return entity instanceof net.minecraft.entity.monster.MonsterEntity
            || entity instanceof GhastEntity
            || entity instanceof MagmaCubeEntity
            || entity instanceof net.minecraft.entity.monster.SlimeEntity;
    }

    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld() == null || event.getWorld().isClientSide) return;

        if (!(event.getEntity() instanceof MooshroomEntity)) return;

        int x = MathHelper.floor(event.getEntity().getX());
        int z = MathHelper.floor(event.getEntity().getZ());

        Biome biome = event.getWorld().getBiome(new net.minecraft.util.math.BlockPos(x, 0, z));
        ParameterizedBiome pb = ParameterizedBiome.getByBiome(biome);
        if (pb == null) return;
        if (!pb.isZoneVariationEnabled()) return;

        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        ZoneStorage storage = ZoneStorage.get(event.getWorld());
        ZoneType zone = storage.getOrAssignZone(event.getWorld(), chunkX, chunkZ, pb.getDefinition().type());

        if (!zone.spawnsMooshrooms()) {
            event.setCanceled(true);
        }
    }
}
