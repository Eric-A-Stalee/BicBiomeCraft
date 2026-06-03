package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityPigZombie;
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
 * - Nether mobs (Ghast, Blaze, ZombiePigman, MagmaCube) are only allowed in NETHER zones
 * - CRYSTAL zones: all hostile mob spawns denied (peaceful crystalline zone)
 * - MUSHROOM zones: all hostile mob spawns denied (like vanilla mushroom island)
 * - Normal overworld mobs spawn freely in all other zones (including NETHER zones for variety)
 * - BicBiomeCraft's own mobs (TungMonster, TungSoulEater) always spawn in any zone
 *   (except CRYSTAL and MUSHROOM which suppress ALL hostiles)
 *
 * For this to work, the biome's spawnableMonsterList includes BOTH normal AND nether mobs.
 * The vanilla spawner considers them all as candidates, and this handler filters by position.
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

        ZoneType zone = ZoneResolver.getZone(world.getSeed(), x, z);

        // CRYSTAL and MUSHROOM zones: deny ALL hostile mob spawns
        if (zone.suppressesHostileMobs() && isHostileMob(event.entity)) {
            event.setResult(Event.Result.DENY);
            return;
        }

        // Nether mobs: only allowed in NETHER zones
        if (isNetherMob(event.entity)) {
            if (!zone.spawnsNetherMobs()) {
                event.setResult(Event.Result.DENY);
            }
        }
        // Normal mobs and BicBiomeCraft mobs: allow everywhere (default behavior)
    }

    /**
     * Returns true if the entity is a nether-type mob that should only spawn in NETHER zones.
     */
    private static boolean isNetherMob(net.minecraft.entity.Entity entity) {
        return entity instanceof EntityGhast
            || entity instanceof EntityBlaze
            || entity instanceof EntityPigZombie
            || entity instanceof EntityMagmaCube;
    }

    /**
     * Returns true if the entity is any hostile mob (monsters).
     * Used to suppress all hostile spawns in peaceful zones (CRYSTAL, MUSHROOM).
     */
    private static boolean isHostileMob(net.minecraft.entity.Entity entity) {
        return entity instanceof net.minecraft.entity.monster.EntityMob
            || entity instanceof EntityGhast
            || entity instanceof EntityMagmaCube
            || entity instanceof net.minecraft.entity.monster.EntitySlime;
    }
}
