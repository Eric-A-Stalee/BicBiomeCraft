package com.bicbiomecraft.impl;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Main mod entry point for BicBiomeCraft on Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - FMLJavaModLoadingContext constructor param pattern (1.19.4+)
 * - WorldEvent.Load/Unload -> LevelEvent.Load/Unload (package net.neoforged.neoforge.event.level)
 * - BlockEvent moved: net.neoforged.neoforge.event.world -> net.neoforged.neoforge.event.level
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
    public static IEventBus MOD_BUS;

    /** Sparse per-archetype zone ownership packet; incompatible old clients must not decode it. */
    private static final String PROTOCOL_VERSION = "2";

    public BicBiomeCraft(IEventBus modBus) {
        instance = this;

        BiomeInjectionHook.init();
        MOD_BUS = modBus;
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::clientSetup);
        modBus.addListener(this::addPackFinders);
        modBus.addListener(this::registerPayloads);

        modBus.register(new RegistrationHandler());

        // Client-only event handlers reference client-only event classes; the
        // event bus classloads every @SubscribeEvent parameter type, so this
        // registration must be dist-guarded or the DEDICATED SERVER crashes at
        // CONSTRUCT (task #38).
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            modBus.register(new ClientRegistrationHandler());
            ClientProxy.initTintedModelLoader();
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

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(MODID).versioned(PROTOCOL_VERSION);
        registrar.playToClient(ZoneSyncMessage.TYPE, ZoneSyncMessage.STREAM_CODEC,
            ZoneSyncHandler::handleClient);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        ModBiomes.registerAll();

        // Entity attributes registered via EntityAttributeCreationEvent in RegistrationHandler
        // (GlobalEntityTypeAttributes.put() removed in 1.17+)

        ModRecipes.registerAll();

        // Register tinted grass blocks as shovel-flattenable via BlockToolModificationEvent
        // (1.19.4: BlockEvent lives in net.neoforged.neoforge.event.level)
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.BlockToolModificationEvent e) -> {
            if (e.getItemAbility() == net.neoforged.neoforge.common.ItemAbilities.SHOVEL_FLATTEN
                    && e.getState().getBlock() instanceof ParameterizedGrassBlock) {
                e.setFinalState(net.minecraft.world.level.block.Blocks.DIRT_PATH.defaultBlockState());
            }
        });

        NeoForge.EVENT_BUS.register(new SubBiomeSpawnHandler());
        NeoForge.EVENT_BUS.register(new ZoneSyncEventHandler());

        // LevelEvent.Load/Unload for ZoneStorage caching
        NeoForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldLoad);
        NeoForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldUnload);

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
        NeoForge.EVENT_BUS.addListener(BicBiomeCraft::onServerTick);
        NeoForge.EVENT_BUS.addListener(BicBiomeCraft::onServerStopping);
        NeoForge.EVENT_BUS.addListener(BicBiomeCraft::onWorldSave);

        // Terrain noise injection into NoiseRouter finalDensity
        NeoForge.EVENT_BUS.addListener(TerrainNoiseInjector::onWorldLoad);
        NeoForge.EVENT_BUS.addListener(TerrainNoiseInjector::onWorldUnload);

        // Plain TUNG/ORANGE biome prevalence thinning (USER decision, playtest
        // 2026-06-12): wraps the overworld biome source at world load.
        NeoForge.EVENT_BUS.addListener(BiomePrevalenceFilter::onWorldLoad);

        // Headless worldgen verification driver — inert unless the BBC_FORCEGEN
        // environment variable is set (see DebugWorldGenDriver javadoc).
        NeoForge.EVENT_BUS.addListener(DebugWorldGenDriver::onServerStarted);

        // Biome injection into MultiNoiseBiomeSource handled by JS coremod
        // (biome_injection_transformer.js -> BiomeInjectionHook.injectBiomes)

        ModWorldGen.register();
    }

    private static void onWorldLoad(net.neoforged.neoforge.event.level.LevelEvent.Load event) {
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
    private static void onWorldUnload(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
        // A client level unload also occurs at a dimension transition. Sparse
        // ownership is dimension/session scoped, so discard it rather than
        // allowing stale packet state to affect the next level.
        if (event.getLevel().isClientSide()) {
            ZoneStorage.clearClientInstance();
            return;
        }
        if (event.getLevel() instanceof ServerLevel
                && ((ServerLevel) event.getLevel()).dimension() == net.minecraft.world.level.Level.OVERWORLD) {
            ZoneStorage storage = ZoneStorage.getServerInstance();
            if (storage != null) storage.flushDirty();
            ZoneStorage.clearServerInstance();
        }
    }

    private static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        ZoneStorage storage = ZoneStorage.getServerInstance();
        if (storage != null) storage.flushDirty();
    }

    /**
     * Fires after the tick loop exits but BEFORE stopServer()'s final
     * saveAllChunks (verified against the Forge 1.20.1 MinecraftServer patch),
     * so shutdown persists every assignment even if no tick ran after it.
     */
    private static void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        ZoneStorage storage = ZoneStorage.getServerInstance();
        if (storage != null) storage.flushDirty();
    }

    private static void onWorldSave(net.neoforged.neoforge.event.level.LevelEvent.Save event) {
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
