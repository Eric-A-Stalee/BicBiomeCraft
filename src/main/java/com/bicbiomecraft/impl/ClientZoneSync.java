package com.bicbiomecraft.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/**
 * Client-only body for sparse zone ownership packets. This class is reached
 * only through ZoneSyncHandler's runtime dist guard.
 */
public final class ClientZoneSync {

    private ClientZoneSync() {
    }

    public static void apply(ZoneSyncMessage message) {
        ClientLevel world = Minecraft.getInstance().level;
        if (world == null || world.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            return;
        }

        ZoneStorage storage = ZoneStorage.get(world);
        boolean changed = storage.setSyncedAssignments(
            message.chunkX(), message.chunkZ(), message.revision(),
            message.legacyZone(), message.archetypeZones());
        if (changed) {
            invalidateChunk(world, message.chunkX(), message.chunkZ());
        }
    }

    private static void invalidateChunk(ClientLevel world, int chunkX, int chunkZ) {
        net.minecraft.world.level.chunk.LevelChunk chunk = world.getChunkSource().getChunk(
            chunkX, chunkZ, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false);
        if (chunk == null) return;
        // Only populated loaded sections can contain tinted geometry. Do not
        // rebuild empty sky sections throughout a Dynamic Height world.
        var sections = chunk.getSections();
        for (int index = 0; index < sections.length; index++) {
            if (!sections[index].hasOnlyAir()) {
                Minecraft.getInstance().levelRenderer.setSectionDirty(
                    chunkX, world.getSectionYFromSectionIndex(index), chunkZ);
            }
        }
    }
}
