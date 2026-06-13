package com.bicbiomecraft.impl;

import net.fabricmc.api.ModInitializer;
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

        // Phase 1: stub entrypoint
        LOGGER.info("[BicBiomeCraft] Fabric mod initialized (stub).");
    }
}
