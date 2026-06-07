package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.entity.monster.GhastEntity;
import net.minecraft.entity.monster.MagmaCubeEntity;
import net.minecraft.entity.monster.ZombiePigmanEntity;
import net.minecraft.entity.passive.MooshroomEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;

/**
 * Position-dependent mob spawn filtering based on sub-biome zones.
 *
 * When mobs attempt to spawn within a ParameterizedBiome, this handler checks
 * the ZoneType at the spawn position and filters accordingly:
 *
 * - Pure NETHER: deny overworld hostile mobs, allow nether mobs
 * - NETHER_HYBRID: allow BOTH overworld and nether mobs (mixed population)
 * - Pure CRYSTAL/MUSHROOM: all hostile mob spawns denied (peaceful zones)
 * - CRYSTAL_HYBRID/MUSHROOM_HYBRID: allow hostile mobs at normal rate (not peaceful)
 * - All other zones: normal overworld spawns, no nether mobs
 *
 * BicBiomeCraft's own mobs (TungMonster, TungSoulEater) always spawn in any zone
 * (except pure CRYSTAL and MUSHROOM which suppress ALL hostiles).
 */
public class SubBiomeSpawnHandler {

    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getEntity() == null || event.getWorld() == null) {
            return;
        }

        net.minecraft.world.IWorld iworld = event.getWorld();
        int x = MathHelper.floor(event.getX());
        int z = MathHelper.floor(event.getZ());

        // Use BiomeProvider to query biome WITHOUT triggering chunk loading.
        // world.getBiome() calls getChunkAt() which deadlocks from worker threads.
        net.minecraft.world.biome.provider.BiomeProvider biomeProvider = ZoneStorage.getCachedBiomeProvider();
        if (biomeProvider == null) return;

        Biome biome = biomeProvider.getBiome(x, z);
        if (!(biome instanceof ParameterizedBiome)) {
            return;
        }

        // Use cached seed + BiomeProvider for zone resolution -- thread-safe.
        ParameterizedBiome pb = (ParameterizedBiome) biome;
        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        ZoneStorage storage = ZoneStorage.get(null);
        if (storage == null) return;
        long worldSeed = ZoneStorage.getCachedWorldSeed();
        ZoneType zone = storage.getOrAssignZone(worldSeed, biomeProvider, chunkX, chunkZ, pb.getDefinition().type());

        // Pure CRYSTAL and MUSHROOM zones: deny ALL hostile mob spawns (peaceful)
        if (zone.suppressesHostileMobs() && isHostileMob(event.getEntity())) {
            event.setResult(Event.Result.DENY);
            return;
        }

        // Nether mobs: pigmen/magma cubes in NETHER + NETHER_HYBRID,
        // ghasts in pure NETHER only (too disruptive for hybrid zones)
        if (isNetherMob(event.getEntity())) {
            if (!zone.spawnsNetherMobs()) {
                event.setResult(Event.Result.DENY);
            } else if (event.getEntity() instanceof GhastEntity && zone == ZoneType.NETHER_HYBRID) {
                event.setResult(Event.Result.DENY);
            }
            return;
        }

        // Mooshrooms: only allowed in MUSHROOM and MUSHROOM_HYBRID zones
        // (they are added to the creature spawn list for all zone-variation biomes,
        // but must be filtered here so they don't appear in non-mushroom zones)
        if (event.getEntity() instanceof MooshroomEntity) {
            if (!zone.spawnsMooshrooms()) {
                event.setResult(Event.Result.DENY);
            }
            return;
        }

        // All other cases: allow (default behavior)
        // - NETHER_HYBRID: both overworld and nether mobs
        // - CRYSTAL_HYBRID/MUSHROOM_HYBRID: normal hostile spawns (not peaceful)
        // - TUNG/PURPLE/WHITE/YELLOW/GLASS: normal overworld spawns
    }

    private static boolean isNetherMob(net.minecraft.entity.Entity entity) {
        return entity instanceof ZombiePigmanEntity
            || entity instanceof MagmaCubeEntity
            || entity instanceof GhastEntity;
    }

    /**
     * Returns true if the entity is any hostile mob (monsters).
     * Used to suppress all hostile spawns in peaceful zones (pure CRYSTAL, MUSHROOM).
     */
    private static boolean isHostileMob(net.minecraft.entity.Entity entity) {
        return entity instanceof net.minecraft.entity.monster.MonsterEntity
            || entity instanceof GhastEntity
            || entity instanceof MagmaCubeEntity
            || entity instanceof net.minecraft.entity.monster.SlimeEntity;
    }

    /**
     * Catches mooshroom spawns that bypass LivingSpawnEvent.CheckSpawn.
     *
     * In Forge 1.7.10, WorldEntitySpawner.performWorldGenSpawning() (which handles
     * initial creature population during chunk generation) does NOT fire
     * LivingSpawnEvent.CheckSpawn. This means mooshrooms added to
     * spawnableCreatureList would spawn in ALL zone-variation biomes during world
     * gen, not just MUSHROOM/MUSHROOM_HYBRID zones.
     *
     * EntityJoinWorldEvent fires for ALL entities being added to the world,
     * including those from performWorldGenSpawning. By cancelling this event
     * for mooshrooms outside mushroom zones, we enforce the zone restriction
     * even for world-gen creature spawns.
     */
    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld() == null || event.getWorld().isRemote) {
            return;
        }

        if (!(event.getEntity() instanceof MooshroomEntity)) {
            return;
        }

        int x = MathHelper.floor(event.getEntity().posX);
        int z = MathHelper.floor(event.getEntity().posZ);

        // Use BiomeProvider to query biome WITHOUT triggering chunk loading.
        net.minecraft.world.biome.provider.BiomeProvider biomeProvider = ZoneStorage.getCachedBiomeProvider();
        if (biomeProvider == null) return;

        Biome biome = biomeProvider.getBiome(x, z);
        if (!(biome instanceof ParameterizedBiome)) {
            return;
        }

        ParameterizedBiome pb = (ParameterizedBiome) biome;
        if (!pb.isZoneVariationEnabled()) {
            return;
        }

        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        ZoneStorage storage = ZoneStorage.get(null);
        if (storage == null) return;
        long worldSeed = ZoneStorage.getCachedWorldSeed();
        ZoneType zone = storage.getOrAssignZone(worldSeed, biomeProvider, chunkX, chunkZ, pb.getDefinition().type());

        if (!zone.spawnsMooshrooms()) {
            event.setCanceled(true);
        }
    }
}
