package com.bicbiomecraft.impl;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Handler for zone sync packets.
 *
 * DIST SAFETY (task #38 sibling): this class must not reference client-only
 * types — ClientZoneSync is reached only through the dist guard.
 */
public class ZoneSyncHandler {

    public static void handleClient(ZoneSyncMessage msg, IPayloadContext context) {
        final int chunkX = msg.chunkX();
        final int chunkZ = msg.chunkZ();
        final int zoneOrdinal = msg.zoneOrdinal();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            context.enqueueWork(() -> ClientZoneSync.apply(chunkX, chunkZ, zoneOrdinal));
        }
    }
}
