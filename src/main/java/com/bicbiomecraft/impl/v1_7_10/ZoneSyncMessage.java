package com.bicbiomecraft.impl.v1_7_10;

import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/**
 * Network packet that carries a single chunk's zone assignment from server to client.
 *
 * Sent when the server starts watching a chunk for a player (ChunkWatchEvent.Watch).
 * The client stores the zone in its local ZoneStorage, ensuring the F3 overlay
 * and any client-side zone queries match the server's authoritative data.
 */
public class ZoneSyncMessage implements IMessage {

    int chunkX;
    int chunkZ;
    int zoneOrdinal;

    /** No-arg constructor required by Forge's message system. */
    public ZoneSyncMessage() {
    }

    public ZoneSyncMessage(int chunkX, int chunkZ, int zoneOrdinal) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.zoneOrdinal = zoneOrdinal;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        chunkX = buf.readInt();
        chunkZ = buf.readInt();
        zoneOrdinal = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(chunkX);
        buf.writeInt(chunkZ);
        buf.writeInt(zoneOrdinal);
    }
}
