package com.bicbiomecraft.impl;

import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.IForgeRegistry;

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
    public static void registerAll(IForgeRegistry<EntityType<?>> registry) {
        TUNG_MONSTER = (EntityType<EntityTungMonster>) EntityType.Builder.of(EntityTungMonster::new, MobCategory.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).build("tung_monster");
        TUNG_MONSTER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_monster"));
        EntityTungMonster.TYPE = TUNG_MONSTER;

        TUNG_SOUL_EATER = (EntityType<EntityTungSoulEater>) EntityType.Builder.of(EntityTungSoulEater::new, MobCategory.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).fireImmune().build("tung_soul_eater");
        TUNG_SOUL_EATER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_soul_eater"));
        EntityTungSoulEater.TYPE = TUNG_SOUL_EATER;

        TUNG_BOSS = (EntityType<EntityTungBoss>) EntityType.Builder.of(EntityTungBoss::new, MobCategory.MONSTER)
            .setTrackingRange(160).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).fireImmune().build("tung_boss");
        TUNG_BOSS.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_boss"));
        EntityTungBoss.TYPE = TUNG_BOSS;

        WONDERER = (EntityType<EntityWonderer>) EntityType.Builder.of(EntityWonderer::new, MobCategory.MONSTER)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).build("wonderer");
        WONDERER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "wonderer"));
        EntityWonderer.TYPE = WONDERER;

        NINJA = (EntityType<EntityNinja>) EntityType.Builder.of(EntityNinja::new, MobCategory.CREATURE)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).build("ninja");
        NINJA.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "ninja"));
        EntityNinja.TYPE = NINJA;

        TUNG_TURRET = (EntityType<EntityTungTurret>) EntityType.Builder.<EntityTungTurret>of((type, world) -> new EntityTungTurret(type, world), MobCategory.MISC)
            .setTrackingRange(64).setUpdateInterval(20).setShouldReceiveVelocityUpdates(false).build("tung_turret");
        TUNG_TURRET.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_turret"));
        EntityTungTurret.TYPE = TUNG_TURRET;

        TUNG_FIREBALL = (EntityType<EntityTungFireball>) EntityType.Builder.<EntityTungFireball>of(EntityTungFireball::new, MobCategory.MISC)
            .setTrackingRange(64).setUpdateInterval(10).setShouldReceiveVelocityUpdates(true).build("tung_fireball");
        TUNG_FIREBALL.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "tung_fireball"));

        PARAMETERIZED_PROJECTILE = (EntityType<ParameterizedProjectile>) (EntityType<?>) EntityType.Builder.<ParameterizedProjectile>of(ParameterizedProjectile::new, MobCategory.MISC)
            .setTrackingRange(64).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).build("parameterized_projectile");
        PARAMETERIZED_PROJECTILE.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "parameterized_projectile"));
        ParameterizedProjectile.TYPE = PARAMETERIZED_PROJECTILE;

        registry.registerAll(TUNG_MONSTER, TUNG_SOUL_EATER, TUNG_BOSS, WONDERER, NINJA, TUNG_TURRET, TUNG_FIREBALL, PARAMETERIZED_PROJECTILE);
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
