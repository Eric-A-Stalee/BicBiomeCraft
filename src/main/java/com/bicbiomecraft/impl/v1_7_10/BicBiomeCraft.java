package com.bicbiomecraft.impl.v1_7_10;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.Mod.Instance;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.relauncher.Side;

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

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ModBlocks.registerAll();
        ModItems.registerAll();
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        ModBiomes.registerAll();
        ModEntities.registerAll();
        ModRecipes.registerAll();

        // Register entity renderers on the client side only.
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) {
            ClientProxy.registerRenderers();
        }
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        ModWorldGen.register();
    }
}
