package com.bicbiomecraft.impl;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

/**
 * Main mod entry point for BicBiomeCraft on Forge 1.13.2.
 *
 * FML lifecycle (1.13.2):
 *   RegistryEvent.Register<Block/Item/Biome> -- event-driven registration (mod event bus)
 *   FMLCommonSetupEvent -- world type, recipes, entity registration, event bus listeners
 *   FMLClientSetupEvent -- entity renderers, model registration, block colors
 *
 * Block/item/biome registration is handled by RegistrationHandler
 * via @SubscribeEvent on RegistryEvent.Register<T> events.
 *
 * Original reference: com.tung.bicbiomecraft.Bicbiome (PoisenFox-1.7.10)
 */
@Mod(BicBiomeCraft.MODID)
public class BicBiomeCraft {

    public static final String MODID   = "bicbiomecraft";
    public static final String NAME    = "BicBiomeCraft";
    public static final String VERSION = "8.0.0-1.15.2";

    /** Singleton instance. */
    public static BicBiomeCraft instance;

    /** Network channel for server-to-client zone sync packets. */
    public static SimpleChannel NETWORK;

    private static final String PROTOCOL_VERSION = "1";

    public BicBiomeCraft() {
        instance = this;

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::clientSetup);

        // Register the event-driven registration handler for blocks, items, biomes
        modBus.register(new RegistrationHandler());

        // Register tinted model loader on the mod event bus (client only).
        // Must happen early so it receives ModelBakeEvent during resource loading.
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerTintedModelLoader(modBus);
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // WorldType must be registered early -- before any world creation/loading
        BicWorldType.register();

        // Network channel for zone sync (server pushes chunk zones to client)
        NETWORK = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
        );
        NETWORK.registerMessage(0, ZoneSyncMessage.class,
            ZoneSyncMessage::encode, ZoneSyncMessage::decode, ZoneSyncHandler::handle);

        // Biome registration happens in RegistryEvent.Register<Biome>, but
        // BiomeManager.addBiome and BiomeDictionary.addTypes happen here
        // after biomes are registered.
        ModBiomes.registerAll();
        // ModEntities registration is now event-driven via RegistrationHandler
        ModRecipes.registerAll();
        ModDictionaries.registerOreDictionary();

        // Register the sub-biome spawn handler on the Forge event bus.
        MinecraftForge.EVENT_BUS.register(new SubBiomeSpawnHandler());

        // Register zone sync handler -- pushes server zone data to clients
        MinecraftForge.EVENT_BUS.register(new ZoneSyncEventHandler());

        // Register world load/unload handlers for ZoneStorage caching
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldLoad);
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldUnload);

        // World gen registration
        ModWorldGen.register();
    }

    /**
     * Cache ZoneStorage singleton and BiomeProvider on world load.
     * Must fire before chunk generation starts.
     */
    private static void onWorldLoad(net.minecraftforge.event.world.WorldEvent.Load event) {
        if (event.getWorld() instanceof net.minecraft.world.server.ServerWorld) {
            ParameterizedBiome.setCachedWorld((net.minecraft.world.World) event.getWorld());
        }
    }

    /**
     * Clear cached world references on unload to prevent stale data.
     */
    private static void onWorldUnload(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (event.getWorld() instanceof net.minecraft.world.server.ServerWorld) {
            ParameterizedBiome.clearCachedWorld();
        }
    }

    private void clientSetup(FMLClientSetupEvent event) {
        ClientProxy.registerRenderers();
        ClientProxy.registerRenderLayers();
        // Model registration and tinted model loader are handled by
        // RegistrationHandler.registerModels() via ModelRegistryEvent.
        // Block/item color registration is handled by
        // RegistrationHandler.registerBlockColors() / registerItemColors()
        // via ColorHandlerEvent.Block / ColorHandlerEvent.Item.
    }
}
