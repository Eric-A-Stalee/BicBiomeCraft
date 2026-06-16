package com.bicbiomecraft.impl;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Main mod entry point for BicBiomeCraft on Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - FMLJavaModLoadingContext constructor param pattern (1.19.4+)
 * - WorldEvent.Load/Unload -> LevelEvent.Load/Unload (package net.minecraftforge.event.level)
 * - BlockEvent moved: net.minecraftforge.event.world -> net.minecraftforge.event.level
 * - Terrain noise: TerrainNoiseInjector wraps NoiseRouter finalDensity at world load.
 *   BicTerrainNoise provides 3-octave fractal noise via DensityFunction wrapper.
 * - Biome injection into MultiNoiseBiomeSource handled by JS coremod
 *   (biome_injection_transformer.js -> BiomeInjectionHook.injectBiomes)
 *
 * Original reference: com.tung.bicbiomecraft.Bicbiome (PoisenFox-1.7.10)
 */
@Mod(BicBiomeCraft.MODID)
public class BicBiomeCraft {

    public static final String MODID   = "bicbiomecraft";
    public static final String NAME    = "BicBiomeCraft";
    public static final String VERSION = "8.0.0-1.19.4";

    public static BicBiomeCraft instance;
    public static SimpleChannel NETWORK;
    public static IEventBus MOD_BUS;

    private static final String PROTOCOL_VERSION = "1";

    public BicBiomeCraft(FMLJavaModLoadingContext context) {
        instance = this;

        BiomeInjectionHook.init();

        IEventBus modBus = context.getModEventBus();
        MOD_BUS = modBus;
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::clientSetup);
        modBus.addListener(this::addPackFinders);

        modBus.register(new RegistrationHandler());

        // Client-only event handlers reference client-only event classes; the
        // event bus classloads every @SubscribeEvent parameter type, so this
        // registration must be dist-guarded or the DEDICATED SERVER crashes at
        // CONSTRUCT (task #38).
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            modBus.register(new ClientRegistrationHandler());
        }

        RuntimeDataPack.logStartup();
    }

    /**
     * Registers the runtime-generated packs. Fires once per PackRepository
     * construction — Forge's ServerPacksSource/ClientPackSource patches post this
     * for the matching PackType on every world create/load, dedicated server start
     * and client resource reload, so the served content is regenerated from the
     * data layer each time. Both packs are required + BUILT_IN, which auto-enables
     * them with no user action (see RuntimeDataPack javadoc).
     *  - SERVER_DATA: 36 biome JSONs + has_zone_features tag (BiomeDefinitions).
     *  - CLIENT_RESOURCES: 8 tinted grass blockstates + item models (ZoneType);
     *    client-only repository, never fires on the dedicated server.
     */
    private void addPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA) {
            Pack pack = RuntimeDataPack.makePack();
            event.addRepositorySource(consumer -> consumer.accept(pack));
        } else if (event.getPackType() == PackType.CLIENT_RESOURCES) {
            Pack pack = RuntimeDataPack.makeClientResourcesPack();
            event.addRepositorySource(consumer -> consumer.accept(pack));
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

        // Register tinted grass blocks as shovel-flattenable via BlockToolModificationEvent
        // (1.19.4: BlockEvent lives in net.minecraftforge.event.level)
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.level.BlockEvent.BlockToolModificationEvent e) -> {
            if (e.getToolAction() == net.minecraftforge.common.ToolActions.SHOVEL_FLATTEN
                    && e.getState().getBlock() instanceof ParameterizedGrassBlock) {
                e.setFinalState(net.minecraft.world.level.block.Blocks.DIRT_PATH.defaultBlockState());
            }
        });

        MinecraftForge.EVENT_BUS.register(new SubBiomeSpawnHandler());
        MinecraftForge.EVENT_BUS.register(new ZoneSyncEventHandler());

        // LevelEvent.Load/Unload for ZoneStorage caching
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldLoad);
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldUnload);

        // ZoneStorage persistence: worker threads only raise a deferred dirty
        // flag (SavedData.setDirty() must not be called off-thread); the server
        // thread flushes it here so bicbiomecraft_zones.dat is actually written.
        // The 1.7.10 original flushed from a server tick handler -- that wiring
        // was lost in the 1.14.4+ ports, so zones silently reset every restart.
        // Per-tick END flush is the primary mechanism (CAS no-op when clean);
        // ServerStoppingEvent fires BEFORE stopServer()'s saveAllChunks, so the
        // final save always sees the flag (worker assignments can land after
        // the last tick -- and the headless BBC_FORCEGEN harness generates
        // entirely before the first tick); LevelEvent.Save catches late
        // assignments for the next save cycle.
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onServerStopping);
        MinecraftForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldSave);

        // Terrain noise injection into NoiseRouter finalDensity
        MinecraftForge.EVENT_BUS.addListener(TerrainNoiseInjector::onWorldLoad);
        MinecraftForge.EVENT_BUS.addListener(TerrainNoiseInjector::onWorldUnload);

        // Plain TUNG/ORANGE biome prevalence thinning (USER decision, playtest
        // 2026-06-12): wraps the overworld biome source at world load.
        MinecraftForge.EVENT_BUS.addListener(BiomePrevalenceFilter::onWorldLoad);

        // Headless worldgen verification driver — inert unless the BBC_FORCEGEN
        // environment variable is set (see DebugWorldGenDriver javadoc).
        MinecraftForge.EVENT_BUS.addListener(DebugWorldGenDriver::onServerStarted);

        // Biome injection into MultiNoiseBiomeSource handled by JS coremod
        // (biome_injection_transformer.js -> BiomeInjectionHook.injectBiomes)

        ModWorldGen.register();
    }

    private static void onWorldLoad(net.minecraftforge.event.level.LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel) {
            ServerLevel serverWorld = (ServerLevel) event.getLevel();
            ZoneStorage.initServerInstance(serverWorld);
        }
    }

    /**
     * Clear (and final-flush) the cached ZoneStorage only when the OVERWORLD
     * unloads. The event fires for every dimension; clearing on any of them
     * dropped the cache while the overworld was still live.
     */
    private static void onWorldUnload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel
                && ((ServerLevel) event.getLevel()).dimension() == net.minecraft.world.level.Level.OVERWORLD) {
            ZoneStorage storage = ZoneStorage.getServerInstance();
            if (storage != null) storage.flushDirty();
            ZoneStorage.clearServerInstance();
        }
    }

    private static void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        ZoneStorage storage = ZoneStorage.getServerInstance();
        if (storage != null) storage.flushDirty();
    }

    /**
     * Fires after the tick loop exits but BEFORE stopServer()'s final
     * saveAllChunks (verified against the Forge 1.20.1 MinecraftServer patch),
     * so shutdown persists every assignment even if no tick ran after it.
     */
    private static void onServerStopping(net.minecraftforge.event.server.ServerStoppingEvent event) {
        ZoneStorage storage = ZoneStorage.getServerInstance();
        if (storage != null) storage.flushDirty();
    }

    private static void onWorldSave(net.minecraftforge.event.level.LevelEvent.Save event) {
        if (event.getLevel() instanceof ServerLevel) {
            ZoneStorage storage = ZoneStorage.getServerInstance();
            if (storage != null) storage.flushDirty();
        }
    }

    private void clientSetup(FMLClientSetupEvent event) {
        ClientProxy.registerRenderers();
        event.enqueueWork(() -> {
            ClientProxy.registerRenderLayers();
        });
    }
}
