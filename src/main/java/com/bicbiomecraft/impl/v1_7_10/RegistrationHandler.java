package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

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

    /**
     * Register model resource locations for all blocks and items.
     * ModelRegistryEvent fires after RegistryEvent.Register<Block/Item> but before
     * model baking, so all blocks/items are available for model registration.
     */
    @SubscribeEvent
    public void registerModels(ModelRegistryEvent event) {
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) {
            ClientProxy.registerTintedModelLoader();
            ClientProxy.registerModels();
            System.out.println("[BicBiomeCraft] Model registration complete via ModelRegistryEvent.");
        }
    }
}
