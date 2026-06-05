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
 * Main mod entry point for BicBiomeCraft on Forge 1.11.2.
 *
 * FML lifecycle:
 *   preInit  — blocks and items must be registered before biomes/entities
 *   init     — biomes, entities, recipes, event bus listeners
 *   postInit — world gen registration, cross-mod compat
 *
 * Original reference: com.tung.bicbiomecraft.Bicbiome (PoisenFox-1.7.10)
 */
@Mod(modid = BicBiomeCraft.MODID, name = BicBiomeCraft.NAME, version = BicBiomeCraft.VERSION)
public class BicBiomeCraft {

    public static final String MODID   = "bicbiomecraft";
    public static final String NAME    = "BicBiomeCraft";
    public static final String VERSION = "8.0.0-1.11.2";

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

        ModBlocks.registerAll();
        ModItems.registerAll();

        // Client-side model and renderer registration must happen in preInit,
        // before model baking. Entity renderers also register here (1.11.2
        // requires IRenderFactory registration before init).
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) {
            ClientProxy.registerTintedModelLoader();
            ClientProxy.registerModels();
            ClientProxy.registerRenderers();
        }
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        ModBiomes.registerAll();
        ModEntities.registerAll();
        ModRecipes.registerAll();
        ModDictionaries.registerOreDictionary();

        // Register the sub-biome spawn handler on the Forge event bus.
        // This filters nether mob spawns to only occur in NETHER zone positions
        // within our biomes, enabling position-dependent mob variation.
        MinecraftForge.EVENT_BUS.register(new SubBiomeSpawnHandler());

        // Register zone sync handler — pushes server zone data to clients
        // when chunks are sent, so the F3 overlay shows correct zone names.
        MinecraftForge.EVENT_BUS.register(new ZoneSyncEventHandler());

        // Note: Entity renderers and model registration moved to preInit.
        // SubBiomeOverlay is registered in ClientProxy.registerRenderers().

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
