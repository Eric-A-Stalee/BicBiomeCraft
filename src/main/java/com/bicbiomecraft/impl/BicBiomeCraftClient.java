package com.bicbiomecraft.impl;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric client mod initializer for BicBiomeCraft.
 *
 * Replaces ClientRegistrationHandler and the client portions of BicBiomeCraft.
 * Color handlers, render layers, entity renderers, and model loading happen here.
 */
public class BicBiomeCraftClient implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger(BicBiomeCraftMod.NAME);

    @Override
    public void onInitializeClient() {
        LOGGER.info("[BicBiomeCraft] Client initializing...");

        // Phase 1: stub entrypoint
        LOGGER.info("[BicBiomeCraft] Client initialized (stub).");
    }
}
