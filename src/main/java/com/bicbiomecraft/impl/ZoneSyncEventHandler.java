package com.bicbiomecraft.impl;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Sends sparse ownership snapshots near each player. It probes only the bounded
 * 21x21 view square already used by the old handler, sends at most 32 packets
 * and 8 KiB each tick, and stores only last-sent revisions for that bounded
 * local window. No global storage snapshot or fresh zone snapshot is allocated
 * on idle ticks.
 */
public final class ZoneSyncEventHandler {

    private static final int VIEW_RADIUS = 10;
    private static final int MAX_PACKETS_PER_TICK = 32;
    private static final int MAX_BYTES_PER_TICK = 8 * 1024;
    // Conservative bounds: negative coordinates, max revision, framing and pairs.
    private static final int ESTIMATED_PACKET_OVERHEAD = 64;
    private static final int ESTIMATED_ASSIGNMENT_BYTES = 10;
    private static final int MAX_TRACKED_CHUNKS = (VIEW_RADIUS * 2 + 1) * (VIEW_RADIUS * 2 + 1);

    private static final class PlayerSyncState {
        private final Map<Long, Long> sentRevisions = new HashMap<>();
        private net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;

        private void reset(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> newDimension) {
            sentRevisions.clear();
            dimension = newDimension;
        }

        private void prune(int playerChunkX, int playerChunkZ) {
            Iterator<Long> keys = sentRevisions.keySet().iterator();
            while (keys.hasNext()) {
                long key = keys.next();
                if (Math.abs(chunkX(key) - playerChunkX) > VIEW_RADIUS
                    || Math.abs(chunkZ(key) - playerChunkZ) > VIEW_RADIUS) {
                    keys.remove();
                }
            }
        }
    }

    private final Map<UUID, PlayerSyncState> playerStates = new HashMap<>();

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            syncForPlayer(player);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        playerStates.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        playerStates.remove(event.getEntity().getUUID());
    }

    private void syncForPlayer(ServerPlayer player) {
        if (player.connection == null || !(player.level() instanceof ServerLevel world)) {
            return;
        }

        UUID playerId = player.getUUID();
        if (world.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            playerStates.remove(playerId);
            return;
        }
        PlayerSyncState state = playerStates.computeIfAbsent(playerId, unused -> new PlayerSyncState());
        if (!world.dimension().equals(state.dimension)) {
            state.reset(world.dimension());
        }

        int playerChunkX = ((int) Math.floor(player.getX())) >> 4;
        int playerChunkZ = ((int) Math.floor(player.getZ())) >> 4;
        state.prune(playerChunkX, playerChunkZ);

        ZoneStorage storage = ZoneStorage.get(world);
        int packets = 0;
        int bytes = 0;
        for (int dx = -VIEW_RADIUS; dx <= VIEW_RADIUS && packets < MAX_PACKETS_PER_TICK; dx++) {
            for (int dz = -VIEW_RADIUS; dz <= VIEW_RADIUS && packets < MAX_PACKETS_PER_TICK; dz++) {
                int chunkX = playerChunkX + dx;
                int chunkZ = playerChunkZ + dz;
                long key = packChunk(chunkX, chunkZ);
                ZoneStorage.ChunkSnapshot snapshot = storage.getAssignmentSnapshot(chunkX, chunkZ);
                if (snapshot == null || state.sentRevisions.getOrDefault(key, Long.MIN_VALUE) == snapshot.revision()) {
                    continue;
                }

                int estimatedBytes = ESTIMATED_PACKET_OVERHEAD
                    + snapshot.archetypeZones().size() * ESTIMATED_ASSIGNMENT_BYTES;
                if (estimatedBytes > MAX_BYTES_PER_TICK - bytes) {
                    return;
                }

                PacketDistributor.sendToPlayer(player, ZoneSyncMessage.fromSnapshot(chunkX, chunkZ, snapshot));
                state.sentRevisions.put(key, snapshot.revision());
                packets++;
                bytes += estimatedBytes;
            }
        }

        // Defensive bound if a caller changes the scan radius without updating
        // the constant. The normal prune leaves no more than this many entries.
        if (state.sentRevisions.size() > MAX_TRACKED_CHUNKS) {
            state.prune(playerChunkX, playerChunkZ);
        }
    }

    private static long packChunk(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    private static int chunkX(long packedKey) {
        return (int) (packedKey >> 32);
    }

    private static int chunkZ(long packedKey) {
        return (int) packedKey;
    }
}
