package com.bicbiomecraft.impl;

import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.attributes.GlobalEntityTypeAttributes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;

/**
 * Registers all mod entities for Forge 1.16.5.
 *
 * Migrated from 1.15.2:
 * - EntityType.Builder.create() -> EntityType.Builder.of()
 * - immuneToFire() -> fireImmune()
 * - Attribute registration now via GlobalEntityTypeAttributes.put() in commonSetup
 */
public class ModEntities {

    public static EntityType<EntityTungMonster> TUNG_MONSTER;
    public static EntityType<EntityTungSoulEater> TUNG_SOUL_EATER;
    public static EntityType<EntityTungBoss> TUNG_BOSS;
    public static EntityType<EntityWonderer> WONDERER;
    public static EntityType<EntityNinja> NINJA;
    public static EntityType<EntityTungTurret> TUNG_TURRET;
    public static EntityType<EntityTungFireball> TUNG_FIREBALL;
    public static EntityType<ParameterizedProjectile> PARAMETERIZED_PROJECTILE;

    /**
     * Called from RegistrationHandler on RegistryEvent.Register<EntityType<?>>
     */
    @SuppressWarnings("unchecked")
    public static void registerAll(IForgeRegistry<EntityType<?>> registry) {
        TUNG_MONSTER = (EntityType<EntityTungMonster>) EntityType.Builder
            .of(EntityTungMonster::new, EntityClassification.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .build("tung_monster");
        TUNG_MONSTER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_monster"));
        EntityTungMonster.TYPE = TUNG_MONSTER;

        TUNG_SOUL_EATER = (EntityType<EntityTungSoulEater>) EntityType.Builder
            .of(EntityTungSoulEater::new, EntityClassification.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .fireImmune()
            .build("tung_soul_eater");
        TUNG_SOUL_EATER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_soul_eater"));
        EntityTungSoulEater.TYPE = TUNG_SOUL_EATER;

        TUNG_BOSS = (EntityType<EntityTungBoss>) EntityType.Builder
            .of(EntityTungBoss::new, EntityClassification.MONSTER)
            .setTrackingRange(160).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .fireImmune()
            .build("tung_boss");
        TUNG_BOSS.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_boss"));
        EntityTungBoss.TYPE = TUNG_BOSS;

        WONDERER = (EntityType<EntityWonderer>) EntityType.Builder
            .of(EntityWonderer::new, EntityClassification.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .build("wonderer");
        WONDERER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "wonderer"));
        EntityWonderer.TYPE = WONDERER;

        NINJA = (EntityType<EntityNinja>) EntityType.Builder
            .of(EntityNinja::new, EntityClassification.CREATURE)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .build("ninja");
        NINJA.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "ninja"));
        EntityNinja.TYPE = NINJA;

        TUNG_TURRET = (EntityType<EntityTungTurret>) EntityType.Builder
            .<EntityTungTurret>of((type, world) -> new EntityTungTurret(type, world), EntityClassification.MISC)
            .setTrackingRange(64).setUpdateInterval(20).setShouldReceiveVelocityUpdates(false)
            .build("tung_turret");
        TUNG_TURRET.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_turret"));
        EntityTungTurret.TYPE = TUNG_TURRET;

        TUNG_FIREBALL = (EntityType<EntityTungFireball>) EntityType.Builder
            .<EntityTungFireball>of(EntityTungFireball::new, EntityClassification.MISC)
            .setTrackingRange(64).setUpdateInterval(10).setShouldReceiveVelocityUpdates(true)
            .build("tung_fireball");
        TUNG_FIREBALL.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_fireball"));

        PARAMETERIZED_PROJECTILE = (EntityType<ParameterizedProjectile>) (EntityType<?>) EntityType.Builder
            .<ParameterizedProjectile>of(ParameterizedProjectile::new, EntityClassification.MISC)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true)
            .build("parameterized_projectile");
        PARAMETERIZED_PROJECTILE.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "parameterized_projectile"));
        ParameterizedProjectile.TYPE = PARAMETERIZED_PROJECTILE;

        registry.registerAll(
            TUNG_MONSTER, TUNG_SOUL_EATER, TUNG_BOSS, WONDERER, NINJA,
            TUNG_TURRET, TUNG_FIREBALL, PARAMETERIZED_PROJECTILE
        );

        System.out.println("[BicBiomeCraft] Entity registration complete: 8 entity types.");
    }

    /**
     * Called from BicBiomeCraft.commonSetup() after entities are registered.
     * In 1.16.5, entity attributes are registered via GlobalEntityTypeAttributes.put().
     */
    @SuppressWarnings("deprecation")
    public static void registerAttributes() {
        GlobalEntityTypeAttributes.put(TUNG_MONSTER, EntityTungMonster.createAttributes().build());
        GlobalEntityTypeAttributes.put(TUNG_SOUL_EATER, EntityTungSoulEater.createAttributes().build());
        GlobalEntityTypeAttributes.put(TUNG_BOSS, EntityTungBoss.createAttributes().build());
        GlobalEntityTypeAttributes.put(WONDERER, EntityWonderer.createAttributes().build());
        GlobalEntityTypeAttributes.put(NINJA, EntityNinja.createAttributes().build());
        GlobalEntityTypeAttributes.put(TUNG_TURRET, EntityTungTurret.createAttributes().build());
        System.out.println("[BicBiomeCraft] Entity attributes registered via GlobalEntityTypeAttributes.");
    }
}
