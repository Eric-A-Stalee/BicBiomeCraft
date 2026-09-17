package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import com.bicbiomecraft.data.ZoneWeight;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Persistent, sparse zone ownership keyed by chunk and biome archetype.
 *
 * Worldgen worker threads can read and publish immutable chunk snapshots safely.
 * A new archetype assignment creates one replacement snapshot for that chunk;
 * reads, tinting and sync inspection do not allocate or mark the data dirty.
 * Neighbor consensus remains assignment-miss work only. Legacy records are
 * eligible only when their known archetype matches; unknown records cannot bridge boundaries.
 */
public class ZoneStorage extends SavedData {

    private static final Logger LOGGER = LogManager.getLogger("BicBiomeCraft");

    private static final String DATA_NAME = "bicbiomecraft_zones";
    private static final int FORMAT_VERSION = 2;
    private static final String FORMAT_VERSION_TAG = "formatVersion";

    private static final String LEGACY_CHUNK_X_TAG = "legacyChunkX";
    private static final String LEGACY_CHUNK_Z_TAG = "legacyChunkZ";
    private static final String LEGACY_ZONE_LIST_TAG = "legacyZoneNameList";
    private static final String LEGACY_ARCHETYPE_LIST_TAG = "legacyArchetypeNameList";

    private static final String ASSIGNMENT_CHUNK_X_TAG = "assignmentChunkX";
    private static final String ASSIGNMENT_CHUNK_Z_TAG = "assignmentChunkZ";
    private static final String ASSIGNMENT_ZONE_LIST_TAG = "assignmentZoneNameList";
    private static final String ASSIGNMENT_ARCHETYPE_LIST_TAG = "assignmentArchetypeNameList";

    private static final int CONSENSUS_RADIUS = 6;
    private static final ZoneType[] ZONE_VALUES = ZoneType.values();
    private static final BiomeType[] ARCHETYPE_VALUES = BiomeType.values();

    private static final Map<String, ZoneType> ZONE_BY_NAME = new HashMap<>();
    private static final Map<String, BiomeType> ARCHETYPE_BY_NAME = new HashMap<>();
    static {
        for (ZoneType zone : ZONE_VALUES) {
            ZONE_BY_NAME.put(zone.name(), zone);
        }
        for (BiomeType archetype : ARCHETYPE_VALUES) {
            ARCHETYPE_BY_NAME.put(archetype.name(), archetype);
        }
    }

    /**
     * An immutable, sparse chunk ownership snapshot. A legacy zone retains the
     * historical whole-chunk behavior. Archetype assignments are only populated
     * for corrected chunks and contain no placeholders for absent archetypes.
     *
     * The object itself is the sync snapshot returned to the tick handler. It is
     * published atomically in {@link #chunkStates}; repeated unchanged tick reads
     * therefore do not construct a map or a packet payload.
     */
    public static final class ChunkSnapshot {
        private final ZoneType legacyZone;
        private final BiomeType legacyArchetype;
        private final Map<BiomeType, ZoneType> archetypeZones;
        private final long revision;

        private ChunkSnapshot(ZoneType legacyZone, BiomeType legacyArchetype,
                              Map<BiomeType, ZoneType> archetypeZones, long revision) {
            this.legacyZone = legacyZone;
            this.legacyArchetype = legacyArchetype;
            this.archetypeZones = immutableArchetypeZones(archetypeZones);
            this.revision = revision;
        }

        public ZoneType legacyZone() {
            return legacyZone;
        }

        /**
         * Historical ownership metadata. A known matching archetype may preserve
         * continuity into new chunks; null never means an eligible wildcard.
         */
        public BiomeType legacyArchetype() {
            return legacyArchetype;
        }

        public Map<BiomeType, ZoneType> archetypeZones() {
            return archetypeZones;
        }

        public long revision() {
            return revision;
        }

        private ZoneType exactArchetypeZone(BiomeType archetype) {
            return archetype != null ? archetypeZones.get(archetype) : null;
        }

        /** Eligibility for consensus/blending, not legacy whole-chunk lookup. */
        public ZoneType neighborZone(BiomeType archetype) {
            if (archetype == null) return null;
            return legacyZone != null
                ? (legacyArchetype == archetype ? legacyZone : null)
                : exactArchetypeZone(archetype);
        }

        private ChunkSnapshot withArchetype(BiomeType archetype, ZoneType zone, long newRevision) {
            EnumMap<BiomeType, ZoneType> copy = new EnumMap<>(BiomeType.class);
            copy.putAll(archetypeZones);
            copy.put(archetype, zone);
            return new ChunkSnapshot(legacyZone, legacyArchetype, copy, newRevision);
        }

        private boolean hasSameEffectiveAssignments(ChunkSnapshot other) {
            return other != null
                && legacyZone == other.legacyZone
                && archetypeZones.equals(other.archetypeZones);
        }
    }

    private final ConcurrentHashMap<Long, ChunkSnapshot> chunkStates = new ConcurrentHashMap<>();
    private final AtomicLong revisionCounter = new AtomicLong();
    private final AtomicBoolean pendingDirty = new AtomicBoolean(false);

    private static volatile ZoneStorage serverInstance;
    private static volatile long cachedWorldSeed;
    private static volatile ZoneStorage clientInstance;

    public ZoneStorage() {
    }

    public ZoneStorage(CompoundTag nbt) {
        load(nbt);
    }

    public static ZoneStorage getServerInstance() {
        return serverInstance;
    }

    public static long getCachedWorldSeed() {
        return cachedWorldSeed;
    }

    private static long key(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    private static int keyX(long key) {
        return (int) (key >> 32);
    }

    private static int keyZ(long key) {
        return (int) key;
    }

    private static Map<BiomeType, ZoneType> immutableArchetypeZones(Map<BiomeType, ZoneType> zones) {
        if (zones == null || zones.isEmpty()) {
            return Collections.emptyMap();
        }
        if (zones.size() == 1) {
            Map.Entry<BiomeType, ZoneType> entry = zones.entrySet().iterator().next();
            if (entry.getKey() == null || entry.getValue() == null) {
                throw new IllegalArgumentException("Zone ownership entries must be non-null");
            }
            return Collections.singletonMap(entry.getKey(), entry.getValue());
        }
        EnumMap<BiomeType, ZoneType> copy = new EnumMap<>(BiomeType.class);
        for (Map.Entry<BiomeType, ZoneType> entry : zones.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) {
                throw new IllegalArgumentException("Zone ownership entries must be non-null");
            }
            copy.put(entry.getKey(), entry.getValue());
        }
        return Collections.unmodifiableMap(copy);
    }

    /**
     * Compatibility read for historical whole-chunk records only. New callers
     * must pass the actual archetype to {@link #getZone(int, int, BiomeType)}.
     */
    public ZoneType getZone(int chunkX, int chunkZ) {
        ChunkSnapshot snapshot = chunkStates.get(key(chunkX, chunkZ));
        return snapshot != null ? snapshot.legacyZone() : null;
    }

    /**
     * Returns a legacy whole-chunk zone, or an exact matching archetype zone.
     * A missing exact assignment remains missing; this read never assigns,
     * performs consensus or modifies persistence state.
     */
    public ZoneType getZone(int chunkX, int chunkZ, BiomeType archetype) {
        ChunkSnapshot snapshot = chunkStates.get(key(chunkX, chunkZ));
        return snapshot != null
            ? (snapshot.legacyZone() != null ? snapshot.legacyZone() : snapshot.exactArchetypeZone(archetype))
            : null;
    }

    /**
     * Historical metadata compatibility only. It is meaningful only for loaded
     * legacy records and must not be used to infer ownership in new chunks.
     */
    public BiomeType getArchetype(int chunkX, int chunkZ) {
        ChunkSnapshot snapshot = chunkStates.get(key(chunkX, chunkZ));
        return snapshot != null ? snapshot.legacyArchetype() : null;
    }

    /**
     * Returns the immutable stored snapshot directly. Sync uses this as a cheap
     * revision probe; callers must not retain it as mutable state because every
     * contained map is unmodifiable.
     */
    public ChunkSnapshot getAssignmentSnapshot(int chunkX, int chunkZ) {
        return chunkStates.get(key(chunkX, chunkZ));
    }

    /**
     * Compatibility write for callers that explicitly need historical
     * whole-chunk semantics. Network sync uses {@link #setSyncedAssignments}
     * instead and never marks client state dirty.
     */
    public void setZone(int chunkX, int chunkZ, ZoneType zone) {
        if (zone == null) {
            return;
        }
        long packedKey = key(chunkX, chunkZ);
        while (true) {
            ChunkSnapshot current = chunkStates.get(packedKey);
            ChunkSnapshot replacement = new ChunkSnapshot(zone, null,
                current != null ? current.archetypeZones() : Collections.emptyMap(), nextRevision());
            if (current == null) {
                if (chunkStates.putIfAbsent(packedKey, replacement) == null) {
                    setDirtyDeferred();
                    return;
                }
            } else if (chunkStates.replace(packedKey, current, replacement)) {
                setDirtyDeferred();
                return;
            }
        }
    }

    /**
     * Pure read path used by runtime queries. It returns a stored legacy or
     * exact archetype assignment when present, otherwise the original Voronoi
     * result. It never creates a record, scans neighbors or raises dirty state.
     */
    public ZoneType resolveZoneReadOnly(long seed, int chunkX, int chunkZ, BiomeType archetype) {
        ChunkSnapshot snapshot = chunkStates.get(key(chunkX, chunkZ));
        if (snapshot != null) {
            // Preserve an explicit historical whole-chunk assignment exactly;
            // corrected sparse chunks only satisfy their own archetype slot.
            ZoneType stored = snapshot.legacyZone() != null
                ? snapshot.legacyZone() : snapshot.exactArchetypeZone(archetype);
            if (stored != null) {
                return stored;
            }
        }
        return ZoneResolver.getZone(seed, chunkX * 16 + 8, chunkZ * 16 + 8, archetype);
    }

    /**
     * Amplifier for exotic seed-through. The formula and cap deliberately match
     * the previous implementation.
     */
    static final double EXOTIC_AMPLIFIER = 2.0;
    static final double EXOTIC_SEED_CAP = 0.10;
    private static final long EXOTIC_SEED_OFFSET = 0xEE501C_5EED_00L;

    /**
     * Returns one zone for the requested archetype, assigning on an exact-slot
     * miss. A race may add another archetype first, but this loop retries until
     * it observes or publishes this requester's own slot. Legacy neighbors must
     * have a known matching archetype to participate.
     */
    public ZoneType getOrAssignZone(long seed, int chunkX, int chunkZ, BiomeType archetype) {
        if (archetype == null) {
            return resolveZoneReadOnly(seed, chunkX, chunkZ, null);
        }

        long packedKey = key(chunkX, chunkZ);
        while (true) {
            ChunkSnapshot current = chunkStates.get(packedKey);
            // Explicit historical entries retain their old whole-chunk result.
            // Corrected sparse chunks, including a raced-in different archetype,
            // require an exact-archetype hit or their own assignment.
            ZoneType existing = current != null
                ? (current.legacyZone() != null ? current.legacyZone() : current.exactArchetypeZone(archetype))
                : null;
            if (existing != null) {
                return existing;
            }

            ZoneType assigned = assignForArchetype(seed, chunkX, chunkZ, archetype);
            ChunkSnapshot replacement = current == null
                ? new ChunkSnapshot(null, null, Collections.singletonMap(archetype, assigned), nextRevision())
                : current.withArchetype(archetype, assigned, nextRevision());

            if (current == null) {
                if (chunkStates.putIfAbsent(packedKey, replacement) == null) {
                    setDirtyDeferred();
                    return assigned;
                }
            } else if (chunkStates.replace(packedKey, current, replacement)) {
                setDirtyDeferred();
                return assigned;
            }
        }
    }

    private ZoneType assignForArchetype(long seed, int chunkX, int chunkZ, BiomeType archetype) {
        ZoneType neighbor = findNeighborZone(chunkX, chunkZ, archetype);
        if (neighbor == null) {
            return ZoneResolver.getZone(seed, chunkX * 16 + 8, chunkZ * 16 + 8, archetype);
        }

        ZoneType assigned = neighbor;
        if (!neighbor.isExoticOrHybrid()) {
            ZoneType voronoiRoll = ZoneResolver.getZone(seed, chunkX * 16 + 8, chunkZ * 16 + 8, archetype);
            if (voronoiRoll.isExoticOrHybrid()) {
                double declaredWeight = getDeclaredWeight(archetype, voronoiRoll);
                double seedChance = Math.min(declaredWeight * EXOTIC_AMPLIFIER, EXOTIC_SEED_CAP);
                if (exoticSeedRoll(seed, chunkX, chunkZ) < seedChance) {
                    assigned = voronoiRoll;
                    LOGGER.info("[zone] Exotic seed-through: chunk {},{} zone={} overriding consensus neighbor {} (weight={}, p={})",
                        chunkX, chunkZ, voronoiRoll.name(), neighbor.name(),
                        String.format("%.3f", declaredWeight), String.format("%.3f", seedChance));
                }
            }
        }
        return assigned;
    }

    /**
     * Searches exact-archetype assignments, including legacy records whose
     * stored archetype matches. Unknown or foreign legacy records are skipped.
     */
    private ZoneType findNeighborZone(int cx, int cz, BiomeType archetype) {
        for (int radius = 1; radius <= CONSENSUS_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    ChunkSnapshot snapshot = chunkStates.get(key(cx + dx, cz + dz));
                    ZoneType zone = snapshot != null ? snapshot.neighborZone(archetype) : null;
                    if (zone != null) {
                        return zone;
                    }
                }
            }
        }
        return null;
    }

    private static double exoticSeedRoll(long worldSeed, int chunkX, int chunkZ) {
        long hash = (worldSeed + EXOTIC_SEED_OFFSET)
            ^ ((long) chunkX * 6364136223846793005L)
            ^ ((long) chunkZ * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        return ((double) ((hash >>> 16) & 0xFFFFFFFFL)) / 4294967296.0;
    }

    private static double getDeclaredWeight(BiomeType archetype, ZoneType zone) {
        for (ZoneWeight weight : archetype.zoneWeights()) {
            if (weight.zone() == zone) {
                return weight.weight();
            }
        }
        return 0.01;
    }

    /**
     * Level overload. Client calls stay read-only until the authoritative sparse
     * packet arrives; server calls retain assignment behavior.
     */
    public ZoneType getOrAssignZone(Level world, int chunkX, int chunkZ, BiomeType archetype) {
        if (world.isClientSide) {
            return resolveZoneReadOnly(getCachedWorldSeed(), chunkX, chunkZ, archetype);
        }
        long seed = world instanceof ServerLevel serverLevel ? serverLevel.getSeed() : 0L;
        return getOrAssignZone(seed, chunkX, chunkZ, archetype);
    }

    /**
     * Installs a complete authoritative sparse snapshot on the client. Packets
     * are ordered but revisions still reject a stale replacement. This method
     * never raises dirty state. It returns true only when effective ownership
     * changed, allowing one coalesced geometry invalidation per packet.
     */
    public boolean setSyncedAssignments(int chunkX, int chunkZ, long revision,
                                        ZoneType legacyZone, Map<BiomeType, ZoneType> archetypeZones) {
        if (revision < 0L) {
            return false;
        }
        long packedKey = key(chunkX, chunkZ);
        while (true) {
            ChunkSnapshot current = chunkStates.get(packedKey);
            if (current != null && current.revision() > revision) {
                return false;
            }
            if (current != null && current.revision() == revision) {
                return false;
            }

            ChunkSnapshot replacement = new ChunkSnapshot(legacyZone, null, archetypeZones, revision);
            boolean changed = !replacement.hasSameEffectiveAssignments(current);
            if (current == null) {
                if (chunkStates.putIfAbsent(packedKey, replacement) == null) {
                    return changed;
                }
            } else if (chunkStates.replace(packedKey, current, replacement)) {
                return changed;
            }
        }
    }

    /**
     * Debug compatibility snapshot. It intentionally reports only preserved
     * legacy whole-chunk entries. Use {@link #snapshotAssignments()} when a
     * diagnostic needs to distinguish all corrected per-archetype ownership.
     */
    public Map<Long, ZoneType> snapshotZones() {
        Map<Long, ZoneType> output = new HashMap<>(Math.max(16, chunkStates.size() * 2));
        for (Map.Entry<Long, ChunkSnapshot> entry : chunkStates.entrySet()) {
            ZoneType legacyZone = entry.getValue().legacyZone();
            if (legacyZone != null) {
                output.put(entry.getKey(), legacyZone);
            }
        }
        return output;
    }

    /** Historical metadata compatibility snapshot for legacy records only. */
    public Map<Long, BiomeType> snapshotArchetypes() {
        Map<Long, BiomeType> output = new HashMap<>(Math.max(16, chunkStates.size() * 2));
        for (Map.Entry<Long, ChunkSnapshot> entry : chunkStates.entrySet()) {
            BiomeType archetype = entry.getValue().legacyArchetype();
            if (archetype != null) {
                output.put(entry.getKey(), archetype);
            }
        }
        return output;
    }

    /**
     * Diagnostic-only copy of immutable state references. Sync must use
     * {@link #getAssignmentSnapshot(int, int)} rather than this world snapshot.
     */
    public Map<Long, ChunkSnapshot> snapshotAssignments() {
        return new HashMap<>(chunkStates);
    }

    public static int chunkXOf(long key) {
        return keyX(key);
    }

    public static int chunkZOf(long key) {
        return keyZ(key);
    }

    private long nextRevision() {
        return revisionCounter.incrementAndGet();
    }

    private void setDirtyDeferred() {
        pendingDirty.set(true);
    }

    /** Server-thread flush of worker-thread persistence changes. */
    public void flushDirty() {
        if (pendingDirty.compareAndSet(true, false)) {
            setDirty();
        }
    }

    /**
     * Reads version two sparse records, or each historical on-disk format. All
     * historical entries become explicit legacy whole-chunk records, including
     * the former optional archetype field. That preserves old worlds exactly and
     * ensures their records cannot become new ownership bridges.
     */
    private void load(CompoundTag nbt) {
        chunkStates.clear();
        revisionCounter.set(0L);
        // Require the version marker itself as well as its value. A historical
        // tag named formatVersion must never cause us to discard chunkX data.
        if (nbt.contains(FORMAT_VERSION_TAG) && nbt.getInt(FORMAT_VERSION_TAG) >= FORMAT_VERSION) {
            loadSparseFormat(nbt);
            return;
        }
        loadHistoricalFormat(nbt);
    }

    private void loadSparseFormat(CompoundTag nbt) {
        int legacyCount = loadLegacyListFormat(
            nbt.getIntArray(LEGACY_CHUNK_X_TAG),
            nbt.getIntArray(LEGACY_CHUNK_Z_TAG),
            stringList(nbt, LEGACY_ZONE_LIST_TAG),
            nbt.contains(LEGACY_ARCHETYPE_LIST_TAG, Tag.TAG_LIST)
                ? stringList(nbt, LEGACY_ARCHETYPE_LIST_TAG) : null);

        int[] assignmentXs = nbt.getIntArray(ASSIGNMENT_CHUNK_X_TAG);
        int[] assignmentZs = nbt.getIntArray(ASSIGNMENT_CHUNK_Z_TAG);
        ListTag assignmentZones = stringList(nbt, ASSIGNMENT_ZONE_LIST_TAG);
        ListTag assignmentArchetypes = stringList(nbt, ASSIGNMENT_ARCHETYPE_LIST_TAG);
        int assignmentCount = Math.min(Math.min(assignmentXs.length, assignmentZs.length),
            Math.min(assignmentZones.size(), assignmentArchetypes.size()));
        int loadedAssignments = 0;
        for (int index = 0; index < assignmentCount; index++) {
            ZoneType zone = ZONE_BY_NAME.get(assignmentZones.getString(index));
            BiomeType archetype = ARCHETYPE_BY_NAME.get(assignmentArchetypes.getString(index));
            if (zone != null && archetype != null) {
                installLoadedArchetype(assignmentXs[index], assignmentZs[index], archetype, zone);
                loadedAssignments++;
            }
        }
        LOGGER.info("[zones] loaded {} legacy chunks and {} sparse archetype assignments", legacyCount, loadedAssignments);
    }

    private void loadHistoricalFormat(CompoundTag nbt) {
        if (!nbt.contains("chunkX")) {
            return;
        }
        int[] xs = nbt.getIntArray("chunkX");
        int[] zs = nbt.getIntArray("chunkZ");
        int loaded;
        if (nbt.contains("zoneNameList", Tag.TAG_LIST)) {
            loaded = loadLegacyListFormat(xs, zs, stringList(nbt, "zoneNameList"),
                nbt.contains("archetypeNameList", Tag.TAG_LIST)
                    ? stringList(nbt, "archetypeNameList") : null);
        } else if (nbt.contains("zoneNames")) {
            String[] zoneNames = nbt.getString("zoneNames").split(";", -1);
            String[] archetypeNames = nbt.contains("archetypeNames")
                ? nbt.getString("archetypeNames").split(";", -1) : null;
            int count = Math.min(Math.min(xs.length, zs.length), zoneNames.length);
            loaded = 0;
            for (int index = 0; index < count; index++) {
                ZoneType zone = ZONE_BY_NAME.get(zoneNames[index]);
                if (zone != null) {
                    BiomeType archetype = archetypeNames != null && index < archetypeNames.length
                        ? ARCHETYPE_BY_NAME.get(archetypeNames[index]) : null;
                    installLoadedLegacy(xs[index], zs[index], zone, archetype);
                    loaded++;
                }
            }
        } else if (nbt.contains("zone")) {
            int[] zones = nbt.getIntArray("zone");
            int count = Math.min(Math.min(xs.length, zs.length), zones.length);
            loaded = 0;
            for (int index = 0; index < count; index++) {
                int ordinal = zones[index];
                if (ordinal >= 0 && ordinal < ZONE_VALUES.length) {
                    installLoadedLegacy(xs[index], zs[index], ZONE_VALUES[ordinal], null);
                    loaded++;
                }
            }
        } else {
            loaded = 0;
        }
        LOGGER.info("[zones] loaded {} historical whole-chunk records; they will remain legacy on save", loaded);
    }

    private static ListTag stringList(CompoundTag nbt, String name) {
        return nbt.contains(name, Tag.TAG_LIST) ? nbt.getList(name, Tag.TAG_STRING) : new ListTag();
    }

    private int loadLegacyListFormat(int[] xs, int[] zs, ListTag zoneNames, ListTag archetypeNames) {
        int count = Math.min(Math.min(xs.length, zs.length), zoneNames.size());
        int loaded = 0;
        for (int index = 0; index < count; index++) {
            ZoneType zone = ZONE_BY_NAME.get(zoneNames.getString(index));
            if (zone != null) {
                BiomeType archetype = archetypeNames != null && index < archetypeNames.size()
                    ? ARCHETYPE_BY_NAME.get(archetypeNames.getString(index)) : null;
                installLoadedLegacy(xs[index], zs[index], zone, archetype);
                loaded++;
            }
        }
        return loaded;
    }

    private void installLoadedLegacy(int chunkX, int chunkZ, ZoneType zone, BiomeType archetype) {
        long packedKey = key(chunkX, chunkZ);
        ChunkSnapshot current = chunkStates.get(packedKey);
        // A save may contain a historical whole-chunk record and sparse
        // corrected assignments for the same coordinate. Preserve both exactly;
        // legacy behavior remains authoritative until a future explicit world
        // migration says otherwise.
        Map<BiomeType, ZoneType> assignments = current != null
            ? current.archetypeZones() : Collections.emptyMap();
        chunkStates.put(packedKey, new ChunkSnapshot(zone, archetype, assignments, nextRevision()));
    }

    private void installLoadedArchetype(int chunkX, int chunkZ, BiomeType archetype, ZoneType zone) {
        long packedKey = key(chunkX, chunkZ);
        ChunkSnapshot current = chunkStates.get(packedKey);
        if (current == null) {
            chunkStates.put(packedKey, new ChunkSnapshot(null, null,
                Collections.singletonMap(archetype, zone), nextRevision()));
        } else {
            chunkStates.put(packedKey, current.withArchetype(archetype, zone, nextRevision()));
        }
    }

    /**
     * Saves sparse corrected assignments separately from preserved historical
     * whole-chunk records. The entries are intentionally flat arrays so a chunk
     * with two actual archetypes stores two small records rather than a table of
     * every possible archetype.
     */
    @Override
    public CompoundTag save(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registries) {
        List<Integer> legacyXs = new ArrayList<>();
        List<Integer> legacyZs = new ArrayList<>();
        List<String> legacyZones = new ArrayList<>();
        List<String> legacyArchetypes = new ArrayList<>();
        List<Integer> assignmentXs = new ArrayList<>();
        List<Integer> assignmentZs = new ArrayList<>();
        List<String> assignmentZones = new ArrayList<>();
        List<String> assignmentArchetypes = new ArrayList<>();

        for (Map.Entry<Long, ChunkSnapshot> entry : chunkStates.entrySet()) {
            long packedKey = entry.getKey();
            ChunkSnapshot snapshot = entry.getValue();
            if (snapshot.legacyZone() != null) {
                legacyXs.add(keyX(packedKey));
                legacyZs.add(keyZ(packedKey));
                legacyZones.add(snapshot.legacyZone().name());
                legacyArchetypes.add(snapshot.legacyArchetype() != null ? snapshot.legacyArchetype().name() : "");
            }
            for (Map.Entry<BiomeType, ZoneType> assignment : snapshot.archetypeZones().entrySet()) {
                assignmentXs.add(keyX(packedKey));
                assignmentZs.add(keyZ(packedKey));
                assignmentZones.add(assignment.getValue().name());
                assignmentArchetypes.add(assignment.getKey().name());
            }
        }

        nbt.putInt(FORMAT_VERSION_TAG, FORMAT_VERSION);
        nbt.putIntArray(LEGACY_CHUNK_X_TAG, toIntArray(legacyXs));
        nbt.putIntArray(LEGACY_CHUNK_Z_TAG, toIntArray(legacyZs));
        nbt.put(LEGACY_ZONE_LIST_TAG, toStringTagList(legacyZones));
        nbt.put(LEGACY_ARCHETYPE_LIST_TAG, toStringTagList(legacyArchetypes));
        nbt.putIntArray(ASSIGNMENT_CHUNK_X_TAG, toIntArray(assignmentXs));
        nbt.putIntArray(ASSIGNMENT_CHUNK_Z_TAG, toIntArray(assignmentZs));
        nbt.put(ASSIGNMENT_ZONE_LIST_TAG, toStringTagList(assignmentZones));
        nbt.put(ASSIGNMENT_ARCHETYPE_LIST_TAG, toStringTagList(assignmentArchetypes));
        LOGGER.info("[zones] saved {} legacy chunks and {} sparse archetype assignments",
            legacyXs.size(), assignmentXs.size());
        return nbt;
    }

    private static int[] toIntArray(List<Integer> values) {
        int[] output = new int[values.size()];
        for (int index = 0; index < output.length; index++) {
            output[index] = values.get(index);
        }
        return output;
    }

    private static ListTag toStringTagList(List<String> values) {
        ListTag output = new ListTag();
        for (String value : values) {
            output.add(StringTag.valueOf(value));
        }
        return output;
    }

    public static ZoneStorage get(Level world) {
        if (world != null && !world.isClientSide) {
            ZoneStorage cached = serverInstance;
            if (cached != null) {
                return cached;
            }
            if (world instanceof ServerLevel serverLevel) {
                ServerLevel overworld = serverLevel.getServer().overworld();
                ServerLevel target = overworld != null ? overworld : serverLevel;
                ZoneStorage loaded = target.getDataStorage().computeIfAbsent(
                    new SavedData.Factory<>(ZoneStorage::new, (nbt, provider) -> new ZoneStorage(nbt)), DATA_NAME);
                serverInstance = loaded;
                if (cachedWorldSeed == 0L) {
                    cachedWorldSeed = target.getSeed();
                }
                return loaded;
            }
        }
        return getClientInstance();
    }

    public static void initServerInstance(ServerLevel serverWorld) {
        if (serverWorld.dimension() != Level.OVERWORLD) {
            return;
        }
        ZoneStorage storage = serverWorld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(ZoneStorage::new, (nbt, provider) -> new ZoneStorage(nbt)), DATA_NAME);
        serverInstance = storage;
        cachedWorldSeed = serverWorld.getSeed();
    }

    public static void clearServerInstance() {
        serverInstance = null;
    }

    public static void clearClientInstance() {
        clientInstance = null;
    }

    private static ZoneStorage getClientInstance() {
        ZoneStorage cached = clientInstance;
        if (cached == null) {
            synchronized (ZoneStorage.class) {
                cached = clientInstance;
                if (cached == null) {
                    cached = new ZoneStorage();
                    clientInstance = cached;
                }
            }
        }
        return cached;
    }
}
