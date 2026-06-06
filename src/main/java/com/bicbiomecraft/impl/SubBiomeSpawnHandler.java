package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.passive.EntityMooshroom;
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
        if (!(iworld instanceof World)) return;
        World world = (World) iworld;
        int x = MathHelper.floor(event.getX());
        int z = MathHelper.floor(event.getZ());

        // Only apply zone filtering within our biomes
        Biome biome = world.getBiome(new net.minecraft.util.math.BlockPos(x, 0, z));
        if (!(biome instanceof ParameterizedBiome)) {
            return;
        }

        // Use ZoneStorage for zone resolution (flood-fill coherent).
        // getOrAssignZone will flood-fill if not yet stored, guaranteeing coherence.
        ParameterizedBiome pb = (ParameterizedBiome) biome;
        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        ZoneStorage storage = ZoneStorage.get(world);
        if (storage == null) return; // MapStorage not yet ready
        ZoneType zone = storage.getOrAssignZone(world, chunkX, chunkZ, pb.getDefinition().type());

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
            } else if (event.getEntity() instanceof EntityGhast && zone == ZoneType.NETHER_HYBRID) {
                event.setResult(Event.Result.DENY);
            }
            return;
        }

        // Mooshrooms: only allowed in MUSHROOM and MUSHROOM_HYBRID zones
        // (they are added to the creature spawn list for all zone-variation biomes,
        // but must be filtered here so they don't appear in non-mushroom zones)
        if (event.getEntity() instanceof EntityMooshroom) {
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
        return entity instanceof EntityPigZombie
            || entity instanceof EntityMagmaCube
            || entity instanceof EntityGhast;
    }

    /**
     * Returns true if the entity is any hostile mob (monsters).
     * Used to suppress all hostile spawns in peaceful zones (pure CRYSTAL, MUSHROOM).
     */
    private static boolean isHostileMob(net.minecraft.entity.Entity entity) {
        return entity instanceof net.minecraft.entity.monster.EntityMob
            || entity instanceof EntityGhast
            || entity instanceof EntityMagmaCube
            || entity instanceof net.minecraft.entity.monster.EntitySlime;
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

        if (!(event.getEntity() instanceof EntityMooshroom)) {
            return;
        }

        int x = MathHelper.floor(event.getEntity().posX);
        int z = MathHelper.floor(event.getEntity().posZ);

        Biome biome = event.getWorld().getBiome(new net.minecraft.util.math.BlockPos(x, 0, z));
        if (!(biome instanceof ParameterizedBiome)) {
            return;
        }

        ParameterizedBiome pb = (ParameterizedBiome) biome;
        if (!pb.isZoneVariationEnabled()) {
            return;
        }

        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        ZoneStorage storage = ZoneStorage.get(event.getWorld());
        if (storage == null) return; // MapStorage not yet ready
        ZoneType zone = storage.getOrAssignZone(event.getWorld(), chunkX, chunkZ, pb.getDefinition().type());

        if (!zone.spawnsMooshrooms()) {
            event.setCanceled(true);
        }
    }
}
