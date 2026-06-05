package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client-side handler for zone sync packets.
 *
 * Receives (chunkX, chunkZ, zoneOrdinal) from the server and stores it in
 * the client's ZoneStorage. This runs on the Netty I/O thread, so the actual
 * storage write is scheduled to the client main thread via enqueueWork.
 *
 * When a zone changes (server correction overriding client Voronoi guess),
 * triggers a chunk re-render so grass/foliage colors update immediately.
 *
 * Migrated to 1.13.2: SimpleChannel uses a static handle method with
 * Supplier<NetworkEvent.Context> instead of IMessageHandler.
 */
public class ZoneSyncHandler {

    public static void handle(ZoneSyncMessage msg, Supplier<NetworkEvent.Context> ctx) {
        final ZoneType[] values = ZoneType.values();
        if (msg.zoneOrdinal < 0 || msg.zoneOrdinal >= values.length) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            WorldClient world = Minecraft.getInstance().world;
            if (world != null) {
                ZoneType zone = values[msg.zoneOrdinal];
                ZoneStorage storage = ZoneStorage.get(world);
                ZoneType prev = storage.getZone(msg.chunkX, msg.chunkZ);
                storage.setZone(msg.chunkX, msg.chunkZ, zone);
                if (prev != zone) {
                    int bx = msg.chunkX * 16;
                    int bz = msg.chunkZ * 16;
                    Minecraft.getInstance().worldRenderer.markBlockRangeForRenderUpdate(
                        bx, 0, bz, bx + 15, 255, bz + 15);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
