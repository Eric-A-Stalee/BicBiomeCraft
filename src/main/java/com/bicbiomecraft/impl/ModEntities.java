package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.registries.IForgeRegistry;

/**
 * Registers all mod entities for Forge 1.13.2.
 *
 * Consolidated from: 44 individual Entity* classes in the original
 * PoisenFox-1.7.10 source (mobs, turrets, projectiles).
 *
 * Registration pattern (Forge 1.13.2):
 *   EntityType.Builder.create(Class, World->new Entity(World))
 *     .tracker(trackingRange, updateFreq, sendVelocity)
 *     .build(registryName)
 *   then register via RegistryEvent.Register<EntityType<?>>
 *
 * Natural spawn weights are declared in BiomeDefinitions (monsterSpawns /
 * creatureSpawns lists) and applied by ParameterizedBiome at biome
 * registration time.
 */
public class ModEntities {

    // -------------------------------------------------------------------------
    // EntityType fields -- set during registerAll(), referenced by entity
    // classes for their super() calls.
    // -------------------------------------------------------------------------

    public static EntityType<EntityTungMonster> TUNG_MONSTER;
    public static EntityType<EntityTungSoulEater> TUNG_SOUL_EATER;
    public static EntityType<EntityTungBoss> TUNG_BOSS;
    public static EntityType<EntityWonderer> WONDERER;
    public static EntityType<EntityNinja> NINJA;
    public static EntityType<EntityTungTurret> TUNG_TURRET;
    public static EntityType<EntityTungFireball> TUNG_FIREBALL;
    public static EntityType<ParameterizedProjectile> PARAMETERIZED_PROJECTILE;

    // -------------------------------------------------------------------------

    /**
     * Called from RegistrationHandler on RegistryEvent.Register<EntityType<?>>
     */
    public static void registerAll(IForgeRegistry<EntityType<?>> registry) {
        // --- Hostile mobs ---
        TUNG_MONSTER = EntityType.Builder
            .create(EntityTungMonster.class, EntityTungMonster::new)
            .tracker(64, 3, true)
            .build("tung_monster");
        TUNG_MONSTER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_monster"));
        EntityTungMonster.TYPE = TUNG_MONSTER;

        TUNG_SOUL_EATER = EntityType.Builder
            .create(EntityTungSoulEater.class, EntityTungSoulEater::new)
            .tracker(64, 3, true)
            .build("tung_soul_eater");
        TUNG_SOUL_EATER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_soul_eater"));
        EntityTungSoulEater.TYPE = TUNG_SOUL_EATER;

        // --- Boss (no natural spawn -- summoned only) ---
        TUNG_BOSS = EntityType.Builder
            .create(EntityTungBoss.class, EntityTungBoss::new)
            .tracker(160, 3, true)
            .build("tung_boss");
        TUNG_BOSS.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_boss"));
        EntityTungBoss.TYPE = TUNG_BOSS;

        // --- Disguised hostile ---
        WONDERER = EntityType.Builder
            .create(EntityWonderer.class, EntityWonderer::new)
            .tracker(64, 3, true)
            .build("wonderer");
        WONDERER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "wonderer"));
        EntityWonderer.TYPE = WONDERER;

        // --- Friendly ---
        NINJA = EntityType.Builder
            .create(EntityNinja.class, EntityNinja::new)
            .tracker(64, 3, true)
            .build("ninja");
        NINJA.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "ninja"));
        EntityNinja.TYPE = NINJA;

        // --- Turret (single type, variant via TurretDefinition NBT) ---
        TUNG_TURRET = EntityType.Builder
            .create(EntityTungTurret.class, (world) -> new EntityTungTurret(world, null))
            .tracker(64, 20, false)
            .build("tung_turret");
        TUNG_TURRET.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_turret"));
        EntityTungTurret.TYPE = TUNG_TURRET;

        // --- Projectiles ---
        TUNG_FIREBALL = EntityType.Builder
            .create(EntityTungFireball.class, EntityTungFireball::new)
            .tracker(64, 10, true)
            .build("tung_fireball");
        TUNG_FIREBALL.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_fireball"));

        PARAMETERIZED_PROJECTILE = EntityType.Builder
            .create(ParameterizedProjectile.class, ParameterizedProjectile::new)
            .tracker(64, 3, true)
            .build("parameterized_projectile");
        PARAMETERIZED_PROJECTILE.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "parameterized_projectile"));
        ParameterizedProjectile.TYPE = PARAMETERIZED_PROJECTILE;

        // Register all
        registry.registerAll(
            TUNG_MONSTER,
            TUNG_SOUL_EATER,
            TUNG_BOSS,
            WONDERER,
            NINJA,
            TUNG_TURRET,
            TUNG_FIREBALL,
            PARAMETERIZED_PROJECTILE
        );

        System.out.println("[BicBiomeCraft] Entity registration complete: 8 entity types.");
    }
}
