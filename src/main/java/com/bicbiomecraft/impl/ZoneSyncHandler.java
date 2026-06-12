package com.bicbiomecraft.impl;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Handler for zone sync packets (registered on the network channel during
 * FMLCommonSetupEvent, so this class is classloaded on BOTH dists).
 *
 * DIST SAFETY (task #38 sibling): this class must not reference client-only
 * types — bytecode verification of handle() loads the classes named in its
 * stack map frames, which crashed the dedicated server at COMMON_SETUP when
 * the body used ClientLevel/Minecraft directly. The client-only work
 * (ZoneStorage update + chunk re-render) lives in ClientZoneSync, reached only
 * through the DistExecutor client branch.
 */
public class ZoneSyncHandler {

    public static void handle(ZoneSyncMessage msg, Supplier<NetworkEvent.Context> ctx) {
        final int chunkX = msg.chunkX;
        final int chunkZ = msg.chunkZ;
        final int zoneOrdinal = msg.zoneOrdinal;
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientZoneSync.apply(chunkX, chunkZ, zoneOrdinal)));
        ctx.get().setPacketHandled(true);
    }
}
