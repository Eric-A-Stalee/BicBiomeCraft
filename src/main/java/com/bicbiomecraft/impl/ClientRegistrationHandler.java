package com.bicbiomecraft.impl;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.bus.api.SubscribeEvent;

/**
 * Client-only mod-bus event handlers, split out of RegistrationHandler.
 *
 * On a DEDICATED SERVER, the event bus reflects over every @SubscribeEvent
 * method of a registered listener and classloads each event parameter type.
 * RegisterColorHandlersEvent / EntityRenderersEvent / ModelEvent live in
 * net.minecraftforge.client.event and do not exist on the server dist, so
 * having them on RegistrationHandler crashed the dedicated server at
 * CONSTRUCT (task #38). This class is only instantiated and registered when
 * FMLEnvironment.dist.isClient() (see BicBiomeCraft constructor), so the
 * client-only classes are never touched on the server.
 */
public class ClientRegistrationHandler {

    /**
     * Register custom model layer definitions (e.g. turret model).
     * New in 1.17+: model layers must be registered explicitly.
     */
    @SubscribeEvent
    public void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModelTurret.LAYER_LOCATION, ModelTurret::createBodyLayer);
        System.out.println("[BicBiomeCraft] Model layer definitions registered.");
    }

    @SubscribeEvent
    public void registerModels(ModelEvent.RegisterGeometryLoaders event) {
        ClientProxy.registerTintedModelLoader();
        ClientProxy.registerModels();
        System.out.println("[BicBiomeCraft] Model registration complete via ModelEvent.");
    }

    @SubscribeEvent
    public void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        ClientProxy.registerBlockColors(event.getBlockColors());
        System.out.println("[BicBiomeCraft] Block color registration complete.");
    }

    /**
     * Registers the per-position zone grass ColorResolver into ClientLevel's
     * native tint cache, so the grass BlockColor handler can blend zone colors
     * through vanilla's own Biome Blend machinery (getBlockTint). Calling
     * getBlockTint with an unregistered resolver crashes the tint cache lookup.
     */
    @SubscribeEvent
    public void registerColorResolvers(RegisterColorHandlersEvent.ColorResolvers event) {
        event.register(ClientProxy.ZONE_GRASS_RESOLVER);
        System.out.println("[BicBiomeCraft] Zone grass color resolver registered (native tint blend).");
    }

    @SubscribeEvent
    public void registerItemColors(RegisterColorHandlersEvent.Item event) {
        ClientProxy.registerItemColors(event.getItemColors());
        System.out.println("[BicBiomeCraft] Item color registration complete.");
    }
}
