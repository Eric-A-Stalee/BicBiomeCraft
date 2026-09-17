package com.bicbiomecraft.impl;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Common-side packet handler. Client-only code stays behind the dist guard so
 * dedicated-server verification never resolves Minecraft or ClientZoneSync.
 */
public final class ZoneSyncHandler {

    private ZoneSyncHandler() {
    }

    public static void handleClient(ZoneSyncMessage message, IPayloadContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            context.enqueueWork(() -> ClientZoneSync.apply(message));
        }
    }
}
