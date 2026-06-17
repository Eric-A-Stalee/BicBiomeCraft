package com.bicbiomecraft.impl;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric mod initializer for BicBiomeCraft.
 *
 * Replaces the Forge @Mod(BicBiomeCraft.MODID) entry point.
 * Registration, networking, and event wiring happen here.
 */
public class BicBiomeCraftMod implements ModInitializer {

    public static final String MODID = "bicbiomecraft";
    public static final String NAME = "BicBiomeCraft";
    public static final String VERSION = "8.0.0-fabric";

    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    @Override
    public void onInitialize() {
        LOGGER.info("[BicBiomeCraft] Fabric mod initializing...");

        BiomeInjectionHook.init();

        // Phase 2: Block, item, entity registration
        ModBlocks.registerAll();
        LOGGER.info("[BicBiomeCraft] Block registration complete.");

        ModItems.registerAll();
        LOGGER.info("[BicBiomeCraft] Item registration complete.");

        ModEntities.registerAll();
        ModEntities.registerAttributes();

        // Biome metadata (ParameterizedBiome key maps -- NOT registry registration)
        ModBiomes.registerAll();

        // Creative tab population
        registerCreativeTabs();

        // Register BiomePrevalenceFilter codec as a biome source type
        net.minecraft.core.Registry.register(
            net.minecraft.core.registries.BuiltInRegistries.BIOME_SOURCE,
            new net.minecraft.resources.ResourceLocation(MODID, "prevalence_filter"),
            BiomePrevalenceFilter.CODEC);

        // Zone worldgen features + biome wiring
        // ZoneWorldGenHandler.register() is called from ModWorldGen.register()
        ModWorldGen.register();

        ModRecipes.registerAll();

        // Runtime data pack startup log
        RuntimeDataPack.logStartup();

        // Zone sync networking (server side)
        ZoneSyncNetworking.registerServer();

        // Spawn filtering (zone-based mob control)
        SubBiomeSpawnHandler.register();

        // Server lifecycle events (replaces Forge's LevelEvent, TickEvent, ServerStoppingEvent)
        ServerWorldEvents.LOAD.register((server, world) -> {
            if (world instanceof ServerLevel) {
                ZoneStorage.initServerInstance((ServerLevel) world);
                TerrainNoiseInjector.onWorldLoad((ServerLevel) world);
                BiomePrevalenceFilter.onWorldLoad((ServerLevel) world);
            }
        });

        // Headless worldgen verification driver (inert unless BBC_FORCEGEN is set)
        ServerLifecycleEvents.SERVER_STARTED.register(DebugWorldGenDriver::onServerStarted);

        ServerWorldEvents.UNLOAD.register((server, world) -> {
            if (world instanceof ServerLevel) {
                TerrainNoiseInjector.onWorldUnload((ServerLevel) world);
                if (((ServerLevel) world).dimension() == Level.OVERWORLD) {
                    ZoneStorage storage = ZoneStorage.getServerInstance();
                    if (storage != null) storage.flushDirty();
                    ZoneStorage.clearServerInstance();
                }
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ZoneStorage storage = ZoneStorage.getServerInstance();
            if (storage != null) storage.flushDirty();
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            ZoneStorage storage = ZoneStorage.getServerInstance();
            if (storage != null) storage.flushDirty();
        });

        LOGGER.info("[BicBiomeCraft] Fabric mod initialized.");
    }

    private void registerCreativeTabs() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register(content -> {
            addBlockArrayToTab(content, ModBlocks.logBlocks);
            addBlockArrayToTab(content, ModBlocks.leafBlocks);
            addBlockArrayToTab(content, ModBlocks.saplingBlocks);
            addBlockArrayToTab(content, ModBlocks.hugeSaplingBlocks);
            addBlockArrayToTab(content, ModBlocks.cloudBlocks);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(content -> {
            addBlockArrayToTab(content, ModBlocks.oreBlocks);
            addBlockArrayToTab(content, ModBlocks.saplingBlocks);
            addBlockArrayToTab(content, ModBlocks.hugeSaplingBlocks);
            addBlockArrayToTab(content, ModBlocks.plantBlocks);
            addBlockArrayToTab(content, ModBlocks.mossBlocks);
            addBlockArrayToTab(content, ModBlocks.tintedGrassBlocks);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(content -> {
            addModItemsByType(content, ParameterizedSword.class);
            addModItemsByType(content, ParameterizedArmor.class);
            addModItemsByType(content, ParameterizedStaff.class);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(content -> {
            addModItemsByType(content, ParameterizedPickaxe.class);
            addModItemsByType(content, ParameterizedAxe.class);
            addModItemsByType(content, ParameterizedSpade.class);
            addModItemsByType(content, ParameterizedHoe.class);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(content -> {
            addModItemsByType(content, ParameterizedIngot.class);
        });
    }

    private static void addBlockArrayToTab(
            net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries entries, Block[] blocks) {
        if (blocks == null) return;
        for (Block block : blocks) {
            if (block != null && block.asItem() != net.minecraft.world.item.Items.AIR) {
                entries.accept(block);
            }
        }
    }

    private static void addModItemsByType(
            net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries entries, Class<?> itemClass) {
        for (Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            if (itemClass.isInstance(item)) {
                net.minecraft.resources.ResourceLocation key =
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
                if (key != null && key.getNamespace().equals(MODID)) {
                    entries.accept(item);
                }
            }
        }
    }
}
