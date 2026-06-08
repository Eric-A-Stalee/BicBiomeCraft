package com.bicbiomecraft.impl;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Event-driven registration handler for Forge 1.18.2.
 *
 * Migrated from 1.16.5:
 * - Block/Item/Biome: new package paths
 * - Entity attributes: GlobalEntityTypeAttributes.put() removed
 *   -> EntityAttributeCreationEvent (mod bus event, fires before commonSetup)
 */
public class RegistrationHandler {

    @SubscribeEvent
    public void registerBlocks(RegistryEvent.Register<Block> event) {
        ModBlocks.registerAll(event.getRegistry());
        System.out.println("[BicBiomeCraft] Block registration complete via RegistryEvent.");
    }

    @SubscribeEvent
    public void registerItems(RegistryEvent.Register<Item> event) {
        ModItems.registerAll(event.getRegistry());
        System.out.println("[BicBiomeCraft] Item registration complete via RegistryEvent.");
    }

    @SubscribeEvent
    public void registerBiomes(RegistryEvent.Register<Biome> event) {
        ModBiomes.registerBiomes(event.getRegistry());
        System.out.println("[BicBiomeCraft] Biome registration complete via RegistryEvent.");
    }

    @SubscribeEvent
    public void registerEntities(RegistryEvent.Register<EntityType<?>> event) {
        ModEntities.registerAll(event.getRegistry());
    }

    @SubscribeEvent
    public void registerFeatures(RegistryEvent.Register<Feature<?>> event) {
        ZoneWorldGenHandler.registerFeatures(event.getRegistry());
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
    public void registerModels(ModelRegistryEvent event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerTintedModelLoader(BicBiomeCraft.MOD_BUS);
            ClientProxy.registerModels();
            System.out.println("[BicBiomeCraft] Model registration complete via ModelRegistryEvent.");
        }
    }

    @SubscribeEvent
    public void registerBlockColors(ColorHandlerEvent.Block event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerBlockColors(event.getBlockColors());
            System.out.println("[BicBiomeCraft] Block color registration complete via ColorHandlerEvent.Block.");
        }
    }

    @SubscribeEvent
    public void registerItemColors(ColorHandlerEvent.Item event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerItemColors(event.getItemColors());
            System.out.println("[BicBiomeCraft] Item color registration complete via ColorHandlerEvent.Item.");
        }
    }
}
