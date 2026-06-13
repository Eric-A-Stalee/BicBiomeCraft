package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric client mod initializer for BicBiomeCraft.
 *
 * Replaces ClientRegistrationHandler and the client portions of BicBiomeCraft.
 * Color handlers, render layers, entity renderers, model loading, and
 * zone sync client receiver are wired here.
 */
public class BicBiomeCraftClient implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger(BicBiomeCraftMod.NAME);

    @Override
    public void onInitializeClient() {
        LOGGER.info("[BicBiomeCraft] Client initializing...");

        // Entity renderers (before render layers for correct ordering)
        ClientProxy.registerRenderers();

        // Render layers via Fabric API (replaces deprecated ItemBlockRenderTypes)
        registerRenderLayers();

        // Block and item color handlers
        // ClientProxy methods take BlockColors/ItemColors -- we pass from Minecraft.
        // getBlockColors() is public; itemColors is private, accessed via the
        // field directly using Fabric's access widener or a cast.
        ClientProxy.registerBlockColors(Minecraft.getInstance().getBlockColors());
        // For ItemColors, use the internal field (Fabric doesn't provide a getter)
        try {
            java.lang.reflect.Field itemColorsField = Minecraft.class.getDeclaredField("itemColors");
            itemColorsField.setAccessible(true);
            ClientProxy.registerItemColors(
                (net.minecraft.client.color.item.ItemColors) itemColorsField.get(Minecraft.getInstance()));
        } catch (Exception e) {
            LOGGER.error("[BicBiomeCraft] Failed to access itemColors field", e);
        }

        // Model layer definitions
        EntityModelLayerRegistry.registerModelLayer(ModelTurret.LAYER_LOCATION, ModelTurret::createBodyLayer);

        // Sub-biome overlay (F3 debug info)
        SubBiomeOverlay.register();

        // Zone sync client receiver
        registerZoneSyncReceiver();

        LOGGER.info("[BicBiomeCraft] Client initialized.");
    }

    /**
     * Registers render layers using Fabric's BlockRenderLayerMap API.
     * Replaces Forge's deprecated ItemBlockRenderTypes.setRenderLayer().
     */
    private void registerRenderLayers() {
        int glassLogCount = 0;
        if (ModBlocks.logBlocks != null) {
            for (Block log : ModBlocks.logBlocks) {
                if (log instanceof ParameterizedLogBlock
                        && ((ParameterizedLogBlock) log).getTree().id().contains("glass")) {
                    BlockRenderLayerMap.INSTANCE.putBlock(log, RenderType.translucent());
                    glassLogCount++;
                }
            }
        }
        int leafCount = 0;
        if (ModBlocks.leafBlocks != null) {
            for (Block leaf : ModBlocks.leafBlocks) {
                if (leaf != null) { BlockRenderLayerMap.INSTANCE.putBlock(leaf, RenderType.cutoutMipped()); leafCount++; }
            }
        }
        int sapCount = 0;
        if (ModBlocks.saplingBlocks != null) {
            for (Block sap : ModBlocks.saplingBlocks) {
                if (sap != null) { BlockRenderLayerMap.INSTANCE.putBlock(sap, RenderType.cutout()); sapCount++; }
            }
        }
        int cloudCount = 0;
        if (ModBlocks.cloudBlocks != null) {
            for (Block cloud : ModBlocks.cloudBlocks) {
                if (cloud != null) { BlockRenderLayerMap.INSTANCE.putBlock(cloud, RenderType.translucent()); cloudCount++; }
            }
        }
        int plantCount = 0;
        if (ModBlocks.plantBlocks != null) {
            for (Block plant : ModBlocks.plantBlocks) {
                if (plant != null) { BlockRenderLayerMap.INSTANCE.putBlock(plant, RenderType.cutout()); plantCount++; }
            }
        }
        int mossCount = 0;
        if (ModBlocks.mossBlocks != null) {
            for (Block moss : ModBlocks.mossBlocks) {
                if (moss != null) { BlockRenderLayerMap.INSTANCE.putBlock(moss, RenderType.cutout()); mossCount++; }
            }
        }
        int hugeSapCount = 0;
        if (ModBlocks.hugeSaplingBlocks != null) {
            for (Block hugeSap : ModBlocks.hugeSaplingBlocks) {
                if (hugeSap != null) { BlockRenderLayerMap.INSTANCE.putBlock(hugeSap, RenderType.cutout()); hugeSapCount++; }
            }
        }
        int tintedGrassCount = 0;
        if (ModBlocks.tintedGrassBlocks != null) {
            for (Block grass : ModBlocks.tintedGrassBlocks) {
                if (grass != null) { BlockRenderLayerMap.INSTANCE.putBlock(grass, RenderType.cutoutMipped()); tintedGrassCount++; }
            }
        }
        LOGGER.info("[BicBiomeCraft] Render layers: {} glass logs, {} leaves, {} saplings, "
            + "{} clouds, {} plants, {} moss, {} huge saplings, {} tinted grass.",
            glassLogCount, leafCount, sapCount, cloudCount, plantCount, mossCount,
            hugeSapCount, tintedGrassCount);
    }

    /**
     * Registers the client-side receiver for zone sync packets.
     * Replaces Forge's SimpleChannel + ZoneSyncHandler + DistExecutor.
     */
    private void registerZoneSyncReceiver() {
        ClientPlayNetworking.registerGlobalReceiver(ZoneSyncNetworking.ZONE_SYNC_CHANNEL,
            (client, handler, buf, responseSender) -> {
                int chunkX = buf.readInt();
                int chunkZ = buf.readInt();
                int zoneOrdinal = buf.readInt();

                client.execute(() -> {
                    ClientLevel world = Minecraft.getInstance().level;
                    if (world == null) return;
                    ZoneType[] values = ZoneType.values();
                    if (zoneOrdinal < 0 || zoneOrdinal >= values.length) return;
                    ZoneType zone = values[zoneOrdinal];
                    ZoneStorage storage = ZoneStorage.get(world);
                    ZoneType prev = storage.getZone(chunkX, chunkZ);
                    storage.setZone(chunkX, chunkZ, zone);
                    if (prev != zone) {
                        int bx = chunkX * 16;
                        int bz = chunkZ * 16;
                        Minecraft.getInstance().levelRenderer.setBlocksDirty(
                            bx, -64, bz, bx + 15, 319, bz + 15);
                    }
                });
            });
    }
}
