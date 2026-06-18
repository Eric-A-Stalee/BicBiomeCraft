package com.bicbiomecraft.impl;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Entity registration for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - setRegistryName() removed -> RegisterEvent.RegisterHelper.register(ResourceLocation, T)
 * - IForgeRegistry -> RegisterEvent.RegisterHelper
 * - registerAll() removed -> individual register() calls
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

    @SuppressWarnings("unchecked")
    public static void registerAll(RegisterEvent.RegisterHelper<EntityType<?>> helper) {
        TUNG_MONSTER = (EntityType<EntityTungMonster>) EntityType.Builder.of(EntityTungMonster::new, MobCategory.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).build("tung_monster");
        EntityTungMonster.TYPE = TUNG_MONSTER;
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "tung_monster"), TUNG_MONSTER);

        TUNG_SOUL_EATER = (EntityType<EntityTungSoulEater>) EntityType.Builder.of(EntityTungSoulEater::new, MobCategory.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).fireImmune().build("tung_soul_eater");
        EntityTungSoulEater.TYPE = TUNG_SOUL_EATER;
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "tung_soul_eater"), TUNG_SOUL_EATER);

        TUNG_BOSS = (EntityType<EntityTungBoss>) EntityType.Builder.of(EntityTungBoss::new, MobCategory.MONSTER)
            .setTrackingRange(160).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).fireImmune().build("tung_boss");
        EntityTungBoss.TYPE = TUNG_BOSS;
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "tung_boss"), TUNG_BOSS);

        WONDERER = (EntityType<EntityWonderer>) EntityType.Builder.of(EntityWonderer::new, MobCategory.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).build("wonderer");
        EntityWonderer.TYPE = WONDERER;
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "wonderer"), WONDERER);

        NINJA = (EntityType<EntityNinja>) EntityType.Builder.of(EntityNinja::new, MobCategory.CREATURE)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).build("ninja");
        EntityNinja.TYPE = NINJA;
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "ninja"), NINJA);

        TUNG_TURRET = (EntityType<EntityTungTurret>) EntityType.Builder.<EntityTungTurret>of((type, world) -> new EntityTungTurret(type, world), MobCategory.MISC)
            .setTrackingRange(64).setUpdateInterval(20).setShouldReceiveVelocityUpdates(false).build("tung_turret");
        EntityTungTurret.TYPE = TUNG_TURRET;
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "tung_turret"), TUNG_TURRET);

        TUNG_FIREBALL = (EntityType<EntityTungFireball>) EntityType.Builder.<EntityTungFireball>of(EntityTungFireball::new, MobCategory.MISC)
            .setTrackingRange(64).setUpdateInterval(10).setShouldReceiveVelocityUpdates(true).build("tung_fireball");
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "tung_fireball"), TUNG_FIREBALL);

        PARAMETERIZED_PROJECTILE = (EntityType<ParameterizedProjectile>) (EntityType<?>) EntityType.Builder.<ParameterizedProjectile>of(ParameterizedProjectile::new, MobCategory.MISC)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).build("parameterized_projectile");
        ParameterizedProjectile.TYPE = PARAMETERIZED_PROJECTILE;
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "parameterized_projectile"), PARAMETERIZED_PROJECTILE);

        System.out.println("[BicBiomeCraft] Entity registration complete: 8 entity types.");
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(TUNG_MONSTER, EntityTungMonster.createAttributes().build());
        event.put(TUNG_SOUL_EATER, EntityTungSoulEater.createAttributes().build());
        event.put(TUNG_BOSS, EntityTungBoss.createAttributes().build());
        event.put(WONDERER, EntityWonderer.createAttributes().build());
        event.put(NINJA, EntityNinja.createAttributes().build());
        event.put(TUNG_TURRET, EntityTungTurret.createAttributes().build());
    }
}
