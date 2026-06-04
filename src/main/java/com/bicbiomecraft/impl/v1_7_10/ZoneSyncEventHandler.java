package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.ChunkWatchEvent;

/**
 * Server-side event handler that pushes zone data to clients.
 *
 * When the server starts sending a chunk to a player (ChunkWatchEvent.Watch),
 * this handler looks up the chunk's zone in the server's ZoneStorage and sends
 * a one-way sync packet to that player. No request/response, no retry.
 */
public class ZoneSyncEventHandler {

    @SubscribeEvent
    public void onChunkWatch(ChunkWatchEvent.Watch event) {
        if (BicBiomeCraft.NETWORK == null || event.getPlayer() == null) {
            return;
        }
        if (!(event.getPlayer() instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getPlayer();
        World world = player.worldObj;
        if (world == null || player.connection == null) {
            return;
        }
        ChunkPos coords = event.getChunk();
        ZoneStorage storage = ZoneStorage.get(world);
        ZoneType zone = storage.getZone(coords.chunkXPos, coords.chunkZPos);
        if (zone != null) {
            BicBiomeCraft.NETWORK.sendTo(
                new ZoneSyncMessage(coords.chunkXPos, coords.chunkZPos, zone.ordinal()),
                player);
        }
    }
}
