package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client-side handler for zone sync packets.
 * Migrated to 1.16.5: markBlockRangeForRenderUpdate -> setBlocksDirty
 */
public class ZoneSyncHandler {

    public static void handle(ZoneSyncMessage msg, Supplier<NetworkEvent.Context> ctx) {
        final ZoneType[] values = ZoneType.values();
        if (msg.zoneOrdinal < 0 || msg.zoneOrdinal >= values.length) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientWorld world = Minecraft.getInstance().level;
            if (world != null) {
                ZoneType zone = values[msg.zoneOrdinal];
                ZoneStorage storage = ZoneStorage.get(world);
                ZoneType prev = storage.getZone(msg.chunkX, msg.chunkZ);
                storage.setZone(msg.chunkX, msg.chunkZ, zone);
                if (prev != zone) {
                    int bx = msg.chunkX * 16;
                    int bz = msg.chunkZ * 16;
                    Minecraft.getInstance().levelRenderer.setBlocksDirty(
                        bx, 0, bz, bx + 15, 255, bz + 15);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
