package com.bicbiomecraft.impl;

import net.minecraft.network.PacketBuffer;

/**
 * Network packet that carries a single chunk's zone assignment from server to client.
 *
 * Migrated to 1.13.2: SimpleChannel uses encode/decode/handle static methods
 * instead of implementing IMessage/IMessageHandler interfaces.
 */
public class ZoneSyncMessage {

    int chunkX;
    int chunkZ;
    int zoneOrdinal;

    public ZoneSyncMessage() {
    }

    public ZoneSyncMessage(int chunkX, int chunkZ, int zoneOrdinal) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.zoneOrdinal = zoneOrdinal;
    }

    public static void encode(ZoneSyncMessage msg, PacketBuffer buf) {
        buf.writeInt(msg.chunkX);
        buf.writeInt(msg.chunkZ);
        buf.writeInt(msg.zoneOrdinal);
    }

    public static ZoneSyncMessage decode(PacketBuffer buf) {
        ZoneSyncMessage msg = new ZoneSyncMessage();
        msg.chunkX = buf.readInt();
        msg.chunkZ = buf.readInt();
        msg.zoneOrdinal = buf.readInt();
        return msg;
    }
}
