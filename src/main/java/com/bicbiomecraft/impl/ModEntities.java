package com.bicbiomecraft.impl;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

/**
 * Entity registration for Fabric 1.20.1.
 * Uses Registry.register() + FabricDefaultAttributeRegistry instead of Forge events.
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
    public static void registerAll() {
        TUNG_MONSTER = register("tung_monster",
            (EntityType<EntityTungMonster>) EntityType.Builder.of(EntityTungMonster::new, MobCategory.MONSTER)
                .clientTrackingRange(64).updateInterval(3)                .build("tung_monster"));
        EntityTungMonster.TYPE = TUNG_MONSTER;

        TUNG_SOUL_EATER = register("tung_soul_eater",
            (EntityType<EntityTungSoulEater>) EntityType.Builder.of(EntityTungSoulEater::new, MobCategory.MONSTER)
                .clientTrackingRange(64).updateInterval(3)                .fireImmune().build("tung_soul_eater"));
        EntityTungSoulEater.TYPE = TUNG_SOUL_EATER;

        TUNG_BOSS = register("tung_boss",
            (EntityType<EntityTungBoss>) EntityType.Builder.of(EntityTungBoss::new, MobCategory.MONSTER)
                .clientTrackingRange(160).updateInterval(3)                .fireImmune().build("tung_boss"));
        EntityTungBoss.TYPE = TUNG_BOSS;

        WONDERER = register("wonderer",
            (EntityType<EntityWonderer>) EntityType.Builder.of(EntityWonderer::new, MobCategory.MONSTER)
                .clientTrackingRange(64).updateInterval(3)                .build("wonderer"));
        EntityWonderer.TYPE = WONDERER;

        NINJA = register("ninja",
            (EntityType<EntityNinja>) EntityType.Builder.of(EntityNinja::new, MobCategory.CREATURE)
                .clientTrackingRange(64).updateInterval(3)                .build("ninja"));
        EntityNinja.TYPE = NINJA;

        TUNG_TURRET = register("tung_turret",
            (EntityType<EntityTungTurret>) EntityType.Builder.<EntityTungTurret>of(
                    (type, world) -> new EntityTungTurret(type, world), MobCategory.MISC)
                .clientTrackingRange(64).updateInterval(20)                .build("tung_turret"));
        EntityTungTurret.TYPE = TUNG_TURRET;

        TUNG_FIREBALL = register("tung_fireball",
            (EntityType<EntityTungFireball>) EntityType.Builder.<EntityTungFireball>of(
                    EntityTungFireball::new, MobCategory.MISC)
                .clientTrackingRange(64).updateInterval(10)                .build("tung_fireball"));

        PARAMETERIZED_PROJECTILE = register("parameterized_projectile",
            (EntityType<ParameterizedProjectile>) (EntityType<?>) EntityType.Builder.<ParameterizedProjectile>of(
                    ParameterizedProjectile::new, MobCategory.MISC)
                .clientTrackingRange(64).updateInterval(3)                .build("parameterized_projectile"));
        ParameterizedProjectile.TYPE = PARAMETERIZED_PROJECTILE;

        System.out.println("[BicBiomeCraft] Entity registration complete: 8 entity types.");
    }

    public static void registerAttributes() {
        FabricDefaultAttributeRegistry.register(TUNG_MONSTER, EntityTungMonster.createAttributes());
        FabricDefaultAttributeRegistry.register(TUNG_SOUL_EATER, EntityTungSoulEater.createAttributes());
        FabricDefaultAttributeRegistry.register(TUNG_BOSS, EntityTungBoss.createAttributes());
        FabricDefaultAttributeRegistry.register(WONDERER, EntityWonderer.createAttributes());
        FabricDefaultAttributeRegistry.register(NINJA, EntityNinja.createAttributes());
        FabricDefaultAttributeRegistry.register(TUNG_TURRET, EntityTungTurret.createAttributes());
        System.out.println("[BicBiomeCraft] Entity attributes registered via FabricDefaultAttributeRegistry.");
    }

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(
            String name, EntityType<T> type) {
        return Registry.register(BuiltInRegistries.ENTITY_TYPE,
            new ResourceLocation(BicBiomeCraftMod.MODID, name), type);
    }
}
