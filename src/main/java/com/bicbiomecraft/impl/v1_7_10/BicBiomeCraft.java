package com.bicbiomecraft.impl.v1_7_10;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.Mod.Instance;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import net.minecraftforge.common.MinecraftForge;

/**
 * Main mod entry point for BicBiomeCraft on Forge 1.7.10.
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
    public static final String VERSION = "8.0.0-1.7.10";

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

        // Register entity renderers and debug overlay on the client side only.
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) {
            ClientProxy.registerRenderers();
            // The SubBiomeOverlay is registered in ClientProxy along with renderers
        }
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        ModWorldGen.register();
    }
}
