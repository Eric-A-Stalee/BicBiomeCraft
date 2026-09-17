package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneType;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.network.VarLong;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Sparse authoritative ownership for one chunk. The payload contains only an
 * optional legacy whole-chunk zone and the actual per-archetype assignments.
 * It deliberately has no column, biome palette, or blend data.
 */
public record ZoneSyncMessage(int chunkX, int chunkZ, long revision,
                              int legacyZoneOrdinal, List<Assignment> assignments)
    implements CustomPacketPayload {

    /** The packet cap prevents a malformed peer from allocating arbitrary lists. */
    public static final int MAX_ASSIGNMENTS = 32;
    private static final int NO_LEGACY_ZONE = -1;

    public record Assignment(int archetypeOrdinal, int zoneOrdinal) {
    }

    public static final CustomPacketPayload.Type<ZoneSyncMessage> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "zone_sync"));

    public static final StreamCodec<ByteBuf, ZoneSyncMessage> STREAM_CODEC =
        StreamCodec.ofMember(ZoneSyncMessage::encode, ZoneSyncMessage::decode);

    public ZoneSyncMessage {
        assignments = immutableAndValid(assignments);
        if (legacyZoneOrdinal != NO_LEGACY_ZONE && !isZoneOrdinal(legacyZoneOrdinal)) {
            throw new IllegalArgumentException("Invalid legacy zone ordinal: " + legacyZoneOrdinal);
        }
        if (revision < 0L) {
            throw new IllegalArgumentException("Revision must be non-negative");
        }
    }

    public static ZoneSyncMessage fromSnapshot(int chunkX, int chunkZ, ZoneStorage.ChunkSnapshot snapshot) {
        if (snapshot == null) {
            throw new IllegalArgumentException("Cannot sync a missing chunk snapshot");
        }
        List<Assignment> entries = new ArrayList<>(snapshot.archetypeZones().size());
        for (Map.Entry<BiomeType, ZoneType> entry : snapshot.archetypeZones().entrySet()) {
            entries.add(new Assignment(entry.getKey().ordinal(), entry.getValue().ordinal()));
        }
        int legacyOrdinal = snapshot.legacyZone() != null ? snapshot.legacyZone().ordinal() : NO_LEGACY_ZONE;
        return new ZoneSyncMessage(chunkX, chunkZ, snapshot.revision(), legacyOrdinal, entries);
    }

    public ZoneType legacyZone() {
        return legacyZoneOrdinal == NO_LEGACY_ZONE ? null : ZoneType.values()[legacyZoneOrdinal];
    }

    public Map<BiomeType, ZoneType> archetypeZones() {
        if (assignments.isEmpty()) {
            return Collections.emptyMap();
        }
        EnumMap<BiomeType, ZoneType> zones = new EnumMap<>(BiomeType.class);
        for (Assignment assignment : assignments) {
            zones.put(BiomeType.values()[assignment.archetypeOrdinal()], ZoneType.values()[assignment.zoneOrdinal()]);
        }
        return zones;
    }

    private static void encode(ZoneSyncMessage message, ByteBuf buffer) {
        writeVarInt(buffer, message.chunkX());
        writeVarInt(buffer, message.chunkZ());
        writeVarLong(buffer, message.revision());
        writeVarInt(buffer, message.legacyZoneOrdinal());
        writeVarInt(buffer, message.assignments().size());
        for (Assignment assignment : message.assignments()) {
            writeVarInt(buffer, assignment.archetypeOrdinal());
            writeVarInt(buffer, assignment.zoneOrdinal());
        }
    }

    private static ZoneSyncMessage decode(ByteBuf buffer) {
        int chunkX = readVarInt(buffer);
        int chunkZ = readVarInt(buffer);
        long revision = readVarLong(buffer);
        int legacyZoneOrdinal = readVarInt(buffer);
        if (legacyZoneOrdinal != NO_LEGACY_ZONE && !isZoneOrdinal(legacyZoneOrdinal)) {
            throw new IllegalArgumentException("Invalid legacy zone ordinal in zone sync payload");
        }
        int count = readVarInt(buffer);
        if (count < 0 || count > MAX_ASSIGNMENTS) {
            throw new IllegalArgumentException("Invalid zone sync assignment count: " + count);
        }
        List<Assignment> assignments = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            int archetypeOrdinal = readVarInt(buffer);
            int zoneOrdinal = readVarInt(buffer);
            if (!isArchetypeOrdinal(archetypeOrdinal) || !isZoneOrdinal(zoneOrdinal)) {
                throw new IllegalArgumentException("Invalid sparse zone assignment in zone sync payload");
            }
            assignments.add(new Assignment(archetypeOrdinal, zoneOrdinal));
        }
        return new ZoneSyncMessage(chunkX, chunkZ, revision, legacyZoneOrdinal, assignments);
    }

    private static List<Assignment> immutableAndValid(List<Assignment> input) {
        if (input == null || input.size() > MAX_ASSIGNMENTS) {
            throw new IllegalArgumentException("Invalid sparse zone assignment count");
        }
        boolean[] seenArchetypes = new boolean[BiomeType.values().length];
        List<Assignment> output = new ArrayList<>(input.size());
        for (Assignment assignment : input) {
            if (assignment == null || !isArchetypeOrdinal(assignment.archetypeOrdinal())
                || !isZoneOrdinal(assignment.zoneOrdinal()) || seenArchetypes[assignment.archetypeOrdinal()]) {
                throw new IllegalArgumentException("Invalid or duplicate sparse zone assignment");
            }
            seenArchetypes[assignment.archetypeOrdinal()] = true;
            output.add(assignment);
        }
        return Collections.unmodifiableList(output);
    }

    private static boolean isArchetypeOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < BiomeType.values().length;
    }

    private static boolean isZoneOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < ZoneType.values().length;
    }

    private static void writeVarInt(ByteBuf buffer, int value) {
        VarInt.write(buffer, value);
    }

    private static int readVarInt(ByteBuf buffer) {
        return VarInt.read(buffer);
    }

    private static void writeVarLong(ByteBuf buffer, long value) {
        VarLong.write(buffer, value);
    }

    private static long readVarLong(ByteBuf buffer) {
        return VarLong.read(buffer);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
