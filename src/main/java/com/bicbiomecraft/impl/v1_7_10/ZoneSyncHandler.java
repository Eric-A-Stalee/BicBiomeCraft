package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;

/**
 * Client-side handler for zone sync packets.
 *
 * Receives (chunkX, chunkZ, zoneOrdinal) from the server and stores it in
 * the client's ZoneStorage. This runs on the Netty I/O thread, so the actual
 * storage write is scheduled to the client main thread via addScheduledTask.
 *
 * When a zone changes (server correction overriding client Voronoi guess),
 * triggers a chunk re-render so grass/foliage colors update immediately.
 *
 * NOT annotated @SideOnly(Side.CLIENT) — the class literal reference in
 * BicBiomeCraft.preInit() must resolve on dedicated servers without crashing.
 * Side restriction is handled by registerMessage()'s Side.CLIENT parameter.
 */
public class ZoneSyncHandler implements IMessageHandler<ZoneSyncMessage, IMessage> {

    @Override
    public IMessage onMessage(final ZoneSyncMessage msg, MessageContext ctx) {
        final ZoneType[] values = ZoneType.values();
        if (msg.zoneOrdinal < 0 || msg.zoneOrdinal >= values.length) {
            return null;
        }
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                WorldClient world = Minecraft.getMinecraft().world;
                if (world != null) {
                    ZoneType zone = values[msg.zoneOrdinal];
                    ZoneStorage storage = ZoneStorage.get(world);
                    ZoneType prev = storage.getZone(msg.chunkX, msg.chunkZ);
                    storage.setZone(msg.chunkX, msg.chunkZ, zone);
                    if (prev != zone) {
                        int bx = msg.chunkX * 16;
                        int bz = msg.chunkZ * 16;
                        Minecraft.getMinecraft().renderGlobal.markBlockRangeForRenderUpdate(
                            bx, 0, bz, bx + 15, 255, bz + 15);
                    }
                }
            }
        });
        return null;
    }
}
