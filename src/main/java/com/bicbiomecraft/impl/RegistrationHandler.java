package com.bicbiomecraft.impl;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.surfacebuilders.SurfaceBuilder;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.api.distmarker.Dist;

/**
 * Event-driven registration handler for Forge 1.12.2.
 *
 * In 1.12.2, blocks, items, and biomes must be registered via
 * RegistryEvent.Register<T> events rather than direct GameRegistry.register()
 * or Biome.registerBiome() calls. This class subscribes to these events and
 * delegates to ModBlocks/ModItems/ModBiomes for the actual registration.
 *
 * Entity registration still uses EntityRegistry.registerModEntity() called
 * from init (after blocks are available).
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
    public void registerSurfaceBuilders(RegistryEvent.Register<SurfaceBuilder<?>> event) {
        ZoneWorldGenHandler.registerSurfaceBuilders(event.getRegistry());
    }

    @SubscribeEvent
    public void registerFeatures(RegistryEvent.Register<Feature<?>> event) {
        ZoneWorldGenHandler.registerFeatures(event.getRegistry());
    }

    /**
     * Register model resource locations for all blocks and items.
     * ModelRegistryEvent fires after RegistryEvent.Register<Block/Item> but before
     * model baking, so all blocks/items are available for model registration.
     */
    @SubscribeEvent
    public void registerModels(ModelRegistryEvent event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerTintedModelLoader();
            ClientProxy.registerModels();
            System.out.println("[BicBiomeCraft] Model registration complete via ModelRegistryEvent.");
        }
    }

    /**
     * Register block color handlers for tinted tree blocks.
     * ColorHandlerEvent.Block fires after Minecraft init, providing a valid
     * BlockColors instance -- avoids the NPE from calling
     * Minecraft.getInstance().getBlockColors() during FMLClientSetupEvent.
     */
    @SubscribeEvent
    public void registerBlockColors(ColorHandlerEvent.Block event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerBlockColors(event.getBlockColors());
            System.out.println("[BicBiomeCraft] Block color registration complete via ColorHandlerEvent.Block.");
        }
    }

    /**
     * Register item color handlers for tinted tree blocks.
     * ColorHandlerEvent.Item fires after ColorHandlerEvent.Block, providing
     * a valid ItemColors instance.
     */
    @SubscribeEvent
    public void registerItemColors(ColorHandlerEvent.Item event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerItemColors(event.getItemColors());
            System.out.println("[BicBiomeCraft] Item color registration complete via ColorHandlerEvent.Item.");
        }
    }
}
