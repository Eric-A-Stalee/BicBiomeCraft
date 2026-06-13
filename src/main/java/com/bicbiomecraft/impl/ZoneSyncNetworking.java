package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Server-side zone sync networking for Fabric 1.20.1.
 *
 * Replaces Forge's SimpleChannel + ZoneSyncEventHandler + ZoneSyncMessage.
 * Uses Fabric Networking API: ServerPlayNetworking.send() with a custom
 * packet channel.
 */
public class ZoneSyncNetworking {

    public static final ResourceLocation ZONE_SYNC_CHANNEL =
        new ResourceLocation(BicBiomeCraftMod.MODID, "zone_sync");

    private static final Map<ServerPlayer, Set<Long>> sentChunks = new WeakHashMap<>();

    private static long packChunk(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }

    /**
     * Registers the server-side tick handler that sends zone data to nearby players.
     * Called from onInitialize().
     */
    public static void registerServer() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.connection == null) continue;
                if (!(player.level() instanceof ServerLevel)) continue;
                if (player.level().isClientSide) continue;

                Set<Long> sent = sentChunks.computeIfAbsent(player, k -> new HashSet<>());
                ZoneStorage storage = ZoneStorage.get(player.level());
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
                            FriendlyByteBuf buf = PacketByteBufs.create();
                            buf.writeInt(cx);
                            buf.writeInt(cz);
                            buf.writeInt(zone.ordinal());
                            ServerPlayNetworking.send(player, ZONE_SYNC_CHANNEL, buf);
                            sent.add(key);
                            count++;
                        }
                    }
                }
            }
        });
    }
}
