package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Server-side zone sync via player tick polling.
 *
 * ChunkWatchEvent.Watch is not reliably fired for zone data in all Forge
 * versions. Instead, each server tick we check the server's ZoneStorage for
 * zones near the player that haven't been sent yet. Tracks sent chunks per
 * player to avoid re-sending. Sends up to 32 new zones per tick per player.
 */
public class ZoneSyncEventHandler {

    private final Map<ServerPlayerEntity, Set<Long>> sentChunks =
        new WeakHashMap<ServerPlayerEntity, Set<Long>>();

    private static long packChunk(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayerEntity)) return;
        if (BicBiomeCraft.NETWORK == null) return;

        ServerPlayerEntity player = (ServerPlayerEntity) event.player;
        World world = player.world;
        if (world == null || world.isRemote || player.connection == null) return;
        if (!(world instanceof ServerWorld)) return;

        Set<Long> sent = sentChunks.get(player);
        if (sent == null) {
            sent = new HashSet<Long>();
            sentChunks.put(player, sent);
        }

        ZoneStorage storage = ZoneStorage.get(world);
        int playerChunkX = (int) player.getPosX() >> 4;
        int playerChunkZ = (int) player.getPosZ() >> 4;
        int radius = 10;
        int count = 0;

        for (int dx = -radius; dx <= radius && count < 32; dx++) {
            for (int dz = -radius; dz <= radius && count < 32; dz++) {
                int cx = playerChunkX + dx;
                int cz = playerChunkZ + dz;
                long key = packChunk(cx, cz);
                if (sent.contains(key)) continue;

                ZoneType zone = storage.getZone(cx, cz);
                if (zone != null) {
                    BicBiomeCraft.NETWORK.sendTo(
                        new ZoneSyncMessage(cx, cz, zone.ordinal()),
                        player.connection.getNetworkManager(),
                        NetworkDirection.PLAY_TO_CLIENT);
                    sent.add(key);
                    count++;
                }
            }
        }
    }
}
