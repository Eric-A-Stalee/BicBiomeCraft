package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client-side handler for zone sync packets.
 * Migrated to 1.18.2:
 * - ClientWorld -> ClientLevel
 * - setBlocksDirty height: 0-255 -> -64 to 319
 * - NetworkEvent: net.minecraftforge.fml.network -> net.minecraftforge.network
 */
public class ZoneSyncHandler {

    public static void handle(ZoneSyncMessage msg, Supplier<NetworkEvent.Context> ctx) {
        final ZoneType[] values = ZoneType.values();
        if (msg.zoneOrdinal < 0 || msg.zoneOrdinal >= values.length) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientLevel world = Minecraft.getInstance().level;
            if (world != null) {
                ZoneType zone = values[msg.zoneOrdinal];
                ZoneStorage storage = ZoneStorage.get(world);
                ZoneType prev = storage.getZone(msg.chunkX, msg.chunkZ);
                storage.setZone(msg.chunkX, msg.chunkZ, zone);
                if (prev != zone) {
                    int bx = msg.chunkX * 16;
                    int bz = msg.chunkZ * 16;
                    Minecraft.getInstance().levelRenderer.setBlocksDirty(
                        bx, -64, bz, bx + 15, 319, bz + 15);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
