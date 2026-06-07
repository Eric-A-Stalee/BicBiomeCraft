package com.bicbiomecraft.impl;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

/**
 * Main mod entry point for BicBiomeCraft on Forge 1.16.5.
 *
 * Migrated from 1.15.2:
 * - WorldType removed in 1.16.5 (replaced by world presets / DimensionType)
 * - Entity attributes registered via GlobalEntityTypeAttributes.put() in commonSetup
 * - ZombiePigmanEntity -> ZombifiedPiglinEntity (Nether Update)
 *
 * Original reference: com.tung.bicbiomecraft.Bicbiome (PoisenFox-1.7.10)
 */
@Mod(BicBiomeCraft.MODID)
public class BicBiomeCraft {

    public static final String MODID   = "bicbiomecraft";
    public static final String NAME    = "BicBiomeCraft";
    public static final String VERSION = "8.0.0-1.16.5";

    public static BicBiomeCraft instance;
    public static SimpleChannel NETWORK;

    private static final String PROTOCOL_VERSION = "1";

    public BicBiomeCraft() {
        instance = this;

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::clientSetup);

        modBus.register(new RegistrationHandler());

        // Register tinted model loader on the mod event bus (client only).
        // Must happen early so it receives ModelBakeEvent during resource loading.
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            ClientProxy.registerTintedModelLoader(modBus);
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // WorldType removed in 1.16.5

        NETWORK = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
        );
        NETWORK.registerMessage(0, ZoneSyncMessage.class,
            ZoneSyncMessage::encode, ZoneSyncMessage::decode, ZoneSyncHandler::handle);

        ModBiomes.registerAll();

        // Entity attributes: 1.16.5 uses GlobalEntityTypeAttributes.put()
        ModEntities.registerAttributes();

        ModRecipes.registerAll();
        ModDictionaries.registerOreDictionary();

        MinecraftForge.EVENT_BUS.register(new SubBiomeSpawnHandler());
        MinecraftForge.EVENT_BUS.register(new ZoneSyncEventHandler());

        // WorldEvent.Load/Unload for ZoneStorage caching
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldLoad);
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldUnload);

        ModWorldGen.register();
    }

    private static void onWorldLoad(net.minecraftforge.event.world.WorldEvent.Load event) {
        if (event.getWorld() instanceof net.minecraft.world.server.ServerWorld) {
            net.minecraft.world.server.ServerWorld serverWorld = (net.minecraft.world.server.ServerWorld) event.getWorld();
            ZoneStorage.initServerInstance(serverWorld);
        }
    }

    private static void onWorldUnload(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (event.getWorld() instanceof net.minecraft.world.server.ServerWorld) {
            ZoneStorage.clearServerInstance();
        }
    }

    private void clientSetup(FMLClientSetupEvent event) {
        ClientProxy.registerRenderers();
        ClientProxy.registerRenderLayers();
    }
}
