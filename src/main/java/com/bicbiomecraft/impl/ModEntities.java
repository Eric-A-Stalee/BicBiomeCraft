package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;

/**
 * Registers all mod entities for Forge 1.14.4.
 *
 * Migrated from 1.13.2:
 * - EntityType.Builder.create(Class, factory) -> create(factory, EntityClassification)
 * - .tracker() -> .setTrackingRange().setUpdateInterval().setShouldReceiveVelocityUpdates()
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
    @SuppressWarnings("unchecked")
    public static void registerAll(IForgeRegistry<EntityType<?>> registry) {
        // --- Hostile mobs ---
        TUNG_MONSTER = (EntityType<EntityTungMonster>) EntityType.Builder
            .create(EntityTungMonster::new, EntityClassification.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .build("tung_monster");
        TUNG_MONSTER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_monster"));
        EntityTungMonster.TYPE = TUNG_MONSTER;

        TUNG_SOUL_EATER = (EntityType<EntityTungSoulEater>) EntityType.Builder
            .create(EntityTungSoulEater::new, EntityClassification.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .immuneToFire()
            .build("tung_soul_eater");
        TUNG_SOUL_EATER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_soul_eater"));
        EntityTungSoulEater.TYPE = TUNG_SOUL_EATER;

        // --- Boss (no natural spawn -- summoned only) ---
        TUNG_BOSS = (EntityType<EntityTungBoss>) EntityType.Builder
            .create(EntityTungBoss::new, EntityClassification.MONSTER)
            .setTrackingRange(160).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .immuneToFire()
            .build("tung_boss");
        TUNG_BOSS.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_boss"));
        EntityTungBoss.TYPE = TUNG_BOSS;

        // --- Disguised hostile ---
        WONDERER = (EntityType<EntityWonderer>) EntityType.Builder
            .create(EntityWonderer::new, EntityClassification.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .build("wonderer");
        WONDERER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "wonderer"));
        EntityWonderer.TYPE = WONDERER;

        // --- Friendly ---
        NINJA = (EntityType<EntityNinja>) EntityType.Builder
            .create(EntityNinja::new, EntityClassification.CREATURE)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .build("ninja");
        NINJA.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "ninja"));
        EntityNinja.TYPE = NINJA;

        // --- Turret (single type, variant via TurretDefinition NBT) ---
        TUNG_TURRET = (EntityType<EntityTungTurret>) EntityType.Builder
            .<EntityTungTurret>create((type, world) -> new EntityTungTurret(type, world), EntityClassification.MISC)
            .setTrackingRange(64).setUpdateInterval(20).setShouldReceiveVelocityUpdates(false)
            .build("tung_turret");
        TUNG_TURRET.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_turret"));
        EntityTungTurret.TYPE = TUNG_TURRET;

        // --- Projectiles ---
        TUNG_FIREBALL = (EntityType<EntityTungFireball>) EntityType.Builder
            .<EntityTungFireball>create(EntityTungFireball::new, EntityClassification.MISC)
            .setTrackingRange(64).setUpdateInterval(10).setShouldReceiveVelocityUpdates(true)
            .build("tung_fireball");
        TUNG_FIREBALL.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_fireball"));

        PARAMETERIZED_PROJECTILE = (EntityType<ParameterizedProjectile>) (EntityType<?>) EntityType.Builder
            .<ParameterizedProjectile>create(ParameterizedProjectile::new, EntityClassification.MISC)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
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
