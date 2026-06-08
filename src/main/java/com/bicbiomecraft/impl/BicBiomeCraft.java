package com.bicbiomecraft.impl;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraft.server.level.ServerLevel;

/**
 * Main mod entry point for BicBiomeCraft on Forge 1.18.2.
 *
 * Migrated from 1.16.5:
 * - ResourceLocation: net.minecraft.util -> net.minecraft.resources
 * - SimpleChannel/NetworkRegistry: net.minecraftforge.fml.network -> net.minecraftforge.network
 * - Entity attributes: GlobalEntityTypeAttributes removed -> EntityAttributeCreationEvent
 * - World height: y=0-256 -> y=-64 to 320
 * - NO terrain coremod: NoiseRouter-based terrain on 1.18+ replaces depth/scale coremod.
 *   BicTerrainNoise retained for F3 display only.
 *
 * Original reference: com.tung.bicbiomecraft.Bicbiome (PoisenFox-1.7.10)
 */
@Mod(BicBiomeCraft.MODID)
public class BicBiomeCraft {

    public static final String MODID   = "bicbiomecraft";
    public static final String NAME    = "BicBiomeCraft";
    public static final String VERSION = "8.0.0-1.18.2";

    public static BicBiomeCraft instance;
    public static SimpleChannel NETWORK;
    public static IEventBus MOD_BUS;

    private static final String PROTOCOL_VERSION = "1";

    public BicBiomeCraft() {
        instance = this;

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        MOD_BUS = modBus;
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::clientSetup);

        modBus.register(new RegistrationHandler());

        // Register tinted model loader on the mod event bus (client only).
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            ClientProxy.registerTintedModelLoader(modBus);
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        NETWORK = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
        );
        NETWORK.registerMessage(0, ZoneSyncMessage.class,
            ZoneSyncMessage::encode, ZoneSyncMessage::decode, ZoneSyncHandler::handle);

        ModBiomes.registerAll();

        // Entity attributes registered via EntityAttributeCreationEvent in RegistrationHandler
        // (GlobalEntityTypeAttributes.put() removed in 1.17+)

        ModRecipes.registerAll();
        ModDictionaries.registerOreDictionary();

        MinecraftForge.EVENT_BUS.register(new SubBiomeSpawnHandler());
        MinecraftForge.EVENT_BUS.register(new ZoneSyncEventHandler());

        // WorldEvent.Load/Unload for ZoneStorage caching
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldLoad);
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldUnload);

        // NOTE: BiomeSourceInjector exists but is NOT wired up.
        // Forge 1.18.2-1.20.1 never implemented BiomeManager.addBiome() integration
        // with MultiNoiseBiomeSource (there's a TODO in OverworldBiomes.java.patch).
        // The injector uses reflection to work around this, but is shelved pending
        // a cleaner solution (custom world type, or a Forge version that fixes it).

        ModWorldGen.register();
    }

    private static void onWorldLoad(net.minecraftforge.event.world.WorldEvent.Load event) {
        if (event.getWorld() instanceof ServerLevel) {
            ServerLevel serverWorld = (ServerLevel) event.getWorld();
            ZoneStorage.initServerInstance(serverWorld);
        }
    }

    private static void onWorldUnload(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (event.getWorld() instanceof ServerLevel) {
            ZoneStorage.clearServerInstance();
        }
    }

    private void clientSetup(FMLClientSetupEvent event) {
        ClientProxy.registerRenderLayers();
        ClientProxy.registerRenderers();
    }
}
