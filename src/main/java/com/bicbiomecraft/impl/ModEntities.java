package com.bicbiomecraft.impl;

import net.minecraft.util.ResourceLocation;
// EntityRegistry removed in 1.13.2 -- entities use EntityType.Builder

/**
 * Registers all mod entities for Forge 1.11.2.
 *
 * Consolidated from: 44 individual Entity* classes in the original
 * PoisenFox-1.7.10 source (mobs, turrets, projectiles).
 *
 * Entity IDs are allocated sequentially from {@link #FIRST_ENTITY_ID}.
 * The ordering is stable — do not reorder without updating world saves.
 *
 * Registration pattern (Forge 1.11.2):
 *   // TODO: Migrate to EntityType.Builder.create()
        // EntityRegistry.registerModEntity now requires a ResourceLocation as the
 *   first parameter (added in 1.11).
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
        // TODO: Migrate to EntityType.Builder.create()
        // EntityRegistry.registerModEntity(
                new ResourceLocation(BicBiomeCraft.MODID, "tung_monster"),
                EntityTungMonster.class,
                "TungMonster",
                nextId++,
                BicBiomeCraft.instance,
                64,   // trackingRange (blocks)
                3,    // updateFrequency (ticks)
                true  // sendVelocityUpdates
        );

        // TODO: Migrate to EntityType.Builder.create()
        // EntityRegistry.registerModEntity(
                new ResourceLocation(BicBiomeCraft.MODID, "tung_soul_eater"),
                EntityTungSoulEater.class,
                "TungSoulEater",
                nextId++,
                BicBiomeCraft.instance,
                64, 3, true
        );

        // --- Boss (no spawn — summoned only via LegendaryForbiddenArrow) ---
        // TODO: Migrate to EntityType.Builder.create()
        // EntityRegistry.registerModEntity(
                new ResourceLocation(BicBiomeCraft.MODID, "tung_boss"),
                EntityTungBoss.class,
                "TungBoss",
                nextId++,
                BicBiomeCraft.instance,
                160, 3, true
        );

        // --- Disguised hostile ---
        // TODO: Migrate to EntityType.Builder.create()
        // EntityRegistry.registerModEntity(
                new ResourceLocation(BicBiomeCraft.MODID, "wonderer"),
                EntityWonderer.class,
                "Wonderer",
                nextId++,
                BicBiomeCraft.instance,
                64, 3, true
        );

        // --- Friendly ---
        // TODO: Migrate to EntityType.Builder.create()
        // EntityRegistry.registerModEntity(
                new ResourceLocation(BicBiomeCraft.MODID, "ninja"),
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
        // Single registration — Forge's classMap is class->ID, so
        // registering the same class 12 times just overwrites the mapping.
        // Turret variant is determined by TurretDefinition stored in NBT,
        // not by separate entity IDs.
        // TODO: Migrate to EntityType.Builder.create()
        // EntityRegistry.registerModEntity(
                new ResourceLocation(BicBiomeCraft.MODID, "tung_turret"),
                EntityTungTurret.class,
                "TungTurret",
                nextId++,
                BicBiomeCraft.instance,
                64, 20, false  // low update frequency — turrets are stationary
        );
    }

    // -------------------------------------------------------------------------
    // Projectile entities
    // -------------------------------------------------------------------------

    private static void registerProjectiles() {
        // TODO: Migrate to EntityType.Builder.create()
        // EntityRegistry.registerModEntity(
                new ResourceLocation(BicBiomeCraft.MODID, "tung_fireball"),
                EntityTungFireball.class,
                "TungFireball",
                nextId++,
                BicBiomeCraft.instance,
                64, 10, true
        );

        // TODO: register ParameterizedProjectile for the remaining 14 projectile
        //   types once that class is implemented:
        //   // TODO: Migrate to EntityType.Builder.create()
        // EntityRegistry.registerModEntity(
        //       new ResourceLocation(BicBiomeCraft.MODID, "parameterized_projectile"),
        //       ParameterizedProjectile.class,
        //       "parameterized_projectile", nextId++,
        //       BicBiomeCraft.instance, 64, 3, true);
    }

}
