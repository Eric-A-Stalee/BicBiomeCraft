package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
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
        if (event.entity == null || event.world == null) {
            return;
        }

        World world = event.world;
        int x = MathHelper.floor_double(event.x);
        int z = MathHelper.floor_double(event.z);

        // Only apply zone filtering within our biomes
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        if (!(biome instanceof ParameterizedBiome)) {
            return;
        }

        // Use ZoneStorage for zone resolution (flood-fill coherent).
        // Falls back to Voronoi if storage is not yet populated for this chunk.
        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        ZoneStorage storage = ZoneStorage.get(world);
        ZoneType storedZone = storage.getZone(chunkX, chunkZ);
        ZoneType zone;
        if (storedZone != null) {
            zone = storedZone;
        } else {
            // Fallback: chunk not yet generated, use Voronoi
            zone = ZoneResolver.getZone(world.getSeed(), x, z);
        }

        // Pure CRYSTAL and MUSHROOM zones: deny ALL hostile mob spawns (peaceful)
        if (zone.suppressesHostileMobs() && isHostileMob(event.entity)) {
            event.setResult(Event.Result.DENY);
            return;
        }

        // Nether mobs: only allowed in zones that spawn nether mobs
        // (pure NETHER and NETHER_HYBRID)
        if (isNetherMob(event.entity)) {
            if (!zone.spawnsNetherMobs()) {
                event.setResult(Event.Result.DENY);
            }
            // In NETHER_HYBRID, nether mobs are allowed alongside overworld mobs
            return;
        }

        // Normal overworld hostile mobs in pure NETHER zones: deny
        // (pure NETHER should feel like the nether — no overworld hostiles)
        // NETHER_HYBRID allows both populations
        if (zone == ZoneType.NETHER && isHostileMob(event.entity) && !isBicBiomeMob(event.entity)) {
            event.setResult(Event.Result.DENY);
            return;
        }

        // Mooshrooms: only allowed in MUSHROOM and MUSHROOM_HYBRID zones
        // (they are added to the creature spawn list for all zone-variation biomes,
        // but must be filtered here so they don't appear in non-mushroom zones)
        if (event.entity instanceof EntityMooshroom) {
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

    /**
     * Returns true if the entity is a nether-type mob that should only spawn in nether zones.
     */
    private static boolean isNetherMob(net.minecraft.entity.Entity entity) {
        return entity instanceof EntityGhast
            || entity instanceof EntityBlaze
            || entity instanceof EntityPigZombie
            || entity instanceof EntityMagmaCube;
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
     * Returns true if the entity is a BicBiomeCraft mod mob.
     * These always spawn regardless of zone (except in pure peaceful zones).
     */
    private static boolean isBicBiomeMob(net.minecraft.entity.Entity entity) {
        return entity instanceof EntityTungMonster
            || entity instanceof EntityTungSoulEater;
    }
}
