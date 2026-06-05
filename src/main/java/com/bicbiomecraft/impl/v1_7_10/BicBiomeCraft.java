package com.bicbiomecraft.impl.v1_7_10;

import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.Mod.Instance;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.common.MinecraftForge;

/**
 * Main mod entry point for BicBiomeCraft on Forge 1.12.2.
 *
 * FML lifecycle (1.12.2):
 *   RegistryEvent.Register<Block/Item/Biome/EntityEntry> — event-driven registration
 *   preInit  — network, world type, structure IO, client models/renderers
 *   init     — recipes, event bus listeners, client block colors
 *   postInit — world gen registration, cross-mod compat
 *
 * Block/item/biome registration is handled by RegistrationHandler
 * via @SubscribeEvent on RegistryEvent.Register<T> events.
 *
 * Original reference: com.tung.bicbiomecraft.Bicbiome (PoisenFox-1.7.10)
 */
@Mod(modid = BicBiomeCraft.MODID, name = BicBiomeCraft.NAME, version = BicBiomeCraft.VERSION)
public class BicBiomeCraft {

    public static final String MODID   = "bicbiomecraft";
    public static final String NAME    = "BicBiomeCraft";
    public static final String VERSION = "8.0.0-1.12.2";

    /** FML-injected singleton — used by EntityRegistry.registerModEntity. */
    @Instance(MODID)
    public static BicBiomeCraft instance;

    /** Network channel for server-to-client zone sync packets. */
    public static SimpleNetworkWrapper NETWORK;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // WorldType must be registered early — before any world creation/loading
        BicWorldType.register();

        // Network channel for zone sync (server pushes chunk zones to client)
        NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        NETWORK.registerMessage(ZoneSyncHandler.class, ZoneSyncMessage.class, 0, Side.CLIENT);

        // Register custom StructureStart class for NBT serialization
        net.minecraft.world.gen.structure.MapGenStructureIO.registerStructure(
            BicScatteredFeature.BicStart.class, "BicTemple");

        // Register the event-driven registration handler for blocks, items, biomes, entities
        MinecraftForge.EVENT_BUS.register(new RegistrationHandler());

        // Client-side model and renderer registration must happen in preInit,
        // before model baking. Entity renderers also register here (1.12.2
        // requires IRenderFactory registration before init).
        // TintedBlockModelLoader must be registered before model baking
        // so it can intercept tinted vanilla tree block model requests.
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) {
            ClientProxy.registerTintedModelLoader();
            ClientProxy.registerModels();
            ClientProxy.registerRenderers();
        }
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        // Biome registration happens in RegistryEvent.Register<Biome>, but
        // BiomeManager.addBiome and BiomeDictionary.addTypes happen here
        // after biomes are registered.
        ModBiomes.registerAll();
        ModEntities.registerAll();
        ModRecipes.registerAll();
        ModDictionaries.registerOreDictionary();

        // Register the sub-biome spawn handler on the Forge event bus.
        MinecraftForge.EVENT_BUS.register(new SubBiomeSpawnHandler());

        // Register zone sync handler — pushes server zone data to clients
        MinecraftForge.EVENT_BUS.register(new ZoneSyncEventHandler());

        // Register block color tinting for tinted tree variants (blue, green,
        // orange, red). Must happen during init when BlockColors is available.
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) {
            ClientProxy.registerBlockColors();
        }
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        ModWorldGen.register();
    }
}
