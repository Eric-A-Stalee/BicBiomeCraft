package com.bicbiomecraft.impl;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Event-driven registration handler for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - RegistryEvent.Register<T> removed -> RegisterEvent
 * - ColorHandlerEvent -> RegisterColorHandlersEvent
 * - ModelRegistryEvent -> ModelEvent.RegisterGeometryLoaders (early registration)
 * - ModelBakeEvent -> ModelEvent.ModifyBakingResult (bake-time injection, in TintedBlockModelLoader)
 * - setRegistryName() removed -> RegisterEvent.register(key, name, supplier)
 */
public class RegistrationHandler {

    @SubscribeEvent
    public void onRegister(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            ModBlocks.registerAll(helper);
            System.out.println("[BicBiomeCraft] Block registration complete via RegisterEvent.");
        });
        event.register(Registries.ITEM, helper -> {
            ModItems.registerAll(helper);
            System.out.println("[BicBiomeCraft] Item registration complete via RegisterEvent.");
        });
        event.register(Registries.BIOME, helper -> {
            ModBiomes.registerBiomes(helper);
            System.out.println("[BicBiomeCraft] Biome registration complete via RegisterEvent.");
        });
        event.register(Registries.ENTITY_TYPE, helper -> {
            ModEntities.registerAll(helper);
        });
    }

    /**
     * Entity attribute creation event -- replaces GlobalEntityTypeAttributes.put().
     * Fires on the mod event bus before FMLCommonSetupEvent.
     */
    @SubscribeEvent
    public void onAttributeCreation(EntityAttributeCreationEvent event) {
        ModEntities.registerAttributes(event);
        System.out.println("[BicBiomeCraft] Entity attributes registered via EntityAttributeCreationEvent.");
    }

    /**
     * Register custom model layer definitions (e.g. turret model).
     * New in 1.17+: model layers must be registered explicitly.
     */
    @SubscribeEvent
    public void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModelTurret.LAYER_LOCATION, ModelTurret::createBodyLayer);
        System.out.println("[BicBiomeCraft] Model layer definitions registered.");
    }

    @SubscribeEvent
    public void registerModels(ModelEvent.RegisterGeometryLoaders event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerTintedModelLoader();
            ClientProxy.registerModels();
            System.out.println("[BicBiomeCraft] Model registration complete via ModelEvent.");
        }
    }

    @SubscribeEvent
    public void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerBlockColors(event.getBlockColors());
            System.out.println("[BicBiomeCraft] Block color registration complete.");
        }
    }

    @SubscribeEvent
    public void registerItemColors(RegisterColorHandlersEvent.Item event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerItemColors(event.getItemColors());
            System.out.println("[BicBiomeCraft] Item color registration complete.");
        }
    }
}
