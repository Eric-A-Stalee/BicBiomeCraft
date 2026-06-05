package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Server-side zone sync via player tick polling.
 * Migrated to 1.18.2:
 * - ServerPlayerEntity -> ServerPlayer
 * - World -> Level
 * - ServerWorld -> ServerLevel
 * - NetworkDirection: net.minecraftforge.fml.network -> net.minecraftforge.network
 */
public class ZoneSyncEventHandler {

    private final Map<ServerPlayer, Set<Long>> sentChunks = new WeakHashMap<>();

    private static long packChunk(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer)) return;
        if (BicBiomeCraft.NETWORK == null) return;

        ServerPlayer player = (ServerPlayer) event.player;
        Level world = player.level;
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
                    BicBiomeCraft.NETWORK.sendTo(
                        new ZoneSyncMessage(cx, cz, zone.ordinal()),
                        player.connection.getConnection(),
                        NetworkDirection.PLAY_TO_CLIENT);
                    sent.add(key);
                    count++;
                }
            }
        }
    }
}
