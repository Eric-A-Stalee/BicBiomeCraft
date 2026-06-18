package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public class ZoneSyncEventHandler {

    private final Map<ServerPlayer, Set<Long>> sentChunks = new WeakHashMap<>();

    private static long packChunk(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            syncForPlayer(player);
        }
    }

    private void syncForPlayer(ServerPlayer player) {
        Level world = player.level();
        if (world == null || world.isClientSide || player.connection == null) return;
        if (!(world instanceof ServerLevel)) return;

        Set<Long> sent = sentChunks.get(player);
        if (sent == null) {
            sent = new HashSet<>();
            sentChunks.put(player, sent);
        }

        ZoneStorage storage = ZoneStorage.get(world);
        int playerChunkX = (int) player.getX() >> 4;
        int playerChunkZ = (int) player.getZ() >> 4;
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
                    PacketDistributor.sendToPlayer(player,
                        new ZoneSyncMessage(cx, cz, zone.ordinal()));
                    sent.add(key);
                    count++;
                }
            }
        }
    }
}
