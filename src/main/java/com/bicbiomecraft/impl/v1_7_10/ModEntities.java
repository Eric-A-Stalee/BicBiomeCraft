package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TurretDefinition;
import com.bicbiomecraft.data.TurretDefinitions;
import cpw.mods.fml.common.registry.EntityRegistry;

/**
 * Registers all mod entities for Forge 1.7.10.
 *
 * Consolidated from: 44 individual Entity* classes in the original
 * PoisenFox-1.7.10 source (mobs, turrets, projectiles).
 *
 * Entity IDs are allocated sequentially from {@link #FIRST_ENTITY_ID}.
 * The ordering is stable — do not reorder without updating world saves.
 *
 * Registration pattern (Forge 1.7.10):
 *   EntityRegistry.registerModEntity — registers the class with FML's
 *     entity network system (trackingRange, updateFreq, sendVelocityUpdates).
 *
 * Natural spawn weights are declared in BiomeDefinitions (monsterSpawns /
 * creatureSpawns lists) and applied by ParameterizedBiome at biome
 * registration time.  Spawn weights follow vanilla conventions:
 *   100 = very common (cow), 10 = uncommon (wolf), 1 = very rare.
 *   min/maxGroupCount controls pack size.
 */
public class ModEntities {

    /** First entity network ID assigned by this mod.
     *  64 gives a safety margin above vanilla entity IDs. */
    public static final int FIRST_ENTITY_ID = 64;

    private static int nextId = FIRST_ENTITY_ID;

    // -------------------------------------------------------------------------

    public static void registerAll() {
        registerMobs();
        registerTurrets();
        registerProjectiles();
    }

    // -------------------------------------------------------------------------
    // Mob entities
    // -------------------------------------------------------------------------

    private static void registerMobs() {
        // --- Hostile flying mobs ---
        EntityRegistry.registerModEntity(
                EntityTungMonster.class,
                "TungMonster",
                nextId++,
                BicBiomeCraft.instance,
                64,   // trackingRange (blocks)
                3,    // updateFrequency (ticks)
                true  // sendVelocityUpdates
        );

        EntityRegistry.registerModEntity(
                EntityTungSoulEater.class,
                "TungSoulEater",
                nextId++,
                BicBiomeCraft.instance,
                64, 3, true
        );

        // --- Boss (no spawn — summoned only via LegendaryForbiddenArrow) ---
        EntityRegistry.registerModEntity(
                EntityTungBoss.class,
                "TungBoss",
                nextId++,
                BicBiomeCraft.instance,
                160, 3, true
        );

        // --- Disguised hostile ---
        EntityRegistry.registerModEntity(
                EntityWonderer.class,
                "Wonderer",
                nextId++,
                BicBiomeCraft.instance,
                64, 3, true
        );

        // --- Friendly ---
        EntityRegistry.registerModEntity(
                EntityNinja.class,
                "Ninja",
                nextId++,
                BicBiomeCraft.instance,
                64, 3, true
        );
    }

    // -------------------------------------------------------------------------
    // Turret entities (one class, 12 definition variants)
    // -------------------------------------------------------------------------

    private static void registerTurrets() {
        // All 12 turret variants share EntityTungTurret.class.
        // They are differentiated at spawn time by which TurretDefinition is
        // passed to the constructor; the entity name encodes the variant.
        for (TurretDefinition def : TurretDefinitions.ALL) {
            // Strip the "bicbiome:" namespace prefix for the entity name.
            String name = def.id().contains(":") ? def.id().split(":")[1] : def.id();
            EntityRegistry.registerModEntity(
                    EntityTungTurret.class,
                    name,
                    nextId++,
                    BicBiomeCraft.instance,
                    64, 20, false  // low update frequency — turrets are stationary
            );
        }
    }

    // -------------------------------------------------------------------------
    // Projectile entities
    // -------------------------------------------------------------------------

    private static void registerProjectiles() {
        EntityRegistry.registerModEntity(
                EntityTungFireball.class,
                "TungFireball",
                nextId++,
                BicBiomeCraft.instance,
                64, 10, true
        );

        // TODO: register ParameterizedProjectile for the remaining 14 projectile
        //   types once that class is implemented:
        //   EntityRegistry.registerModEntity(ParameterizedProjectile.class,
        //       "parameterized_projectile", nextId++,
        //       BicBiomeCraft.instance, 64, 3, true);
    }

}
