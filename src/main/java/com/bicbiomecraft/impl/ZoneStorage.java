package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import com.bicbiomecraft.data.ZoneWeight;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Per-world persistent storage that maps chunk coordinates to ZoneType.
 *
 * THREAD SAFETY (1.14.4+):
 * In 1.14.4+, buildSurface() and decorate() run on WORKER THREADS.
 * This class must be safe to call from any thread:
 * - chunkZones is a ConcurrentHashMap (lock-free reads/writes) of immutable
 *   ZoneEntry records (zone + archetype stay atomic under putIfAbsent races)
 * - Zone assignment uses neighbor consensus (pull), not flood-fill (push),
 *   BOUNDED by biome archetype (see ZoneEntry/findNeighborZone javadoc)
 * - Each chunk only writes its OWN entry -- never writes other chunks' entries
 * - setDirty() is deferred: sets a flag that the server tick flushes
 * - Cached singleton set during LevelEvent.Load, read from worker threads
 *
 * PERSISTENCE (restored): worker threads only raise pendingDirty; the SERVER
 * thread calls flushDirty() (TickEvent.ServerTickEvent END + ServerStopping +
 * LevelEvent.Save + overworld unload, wired in BicBiomeCraft), which CASes the flag
 * and calls the real setDirty() so DimensionDataStorage writes
 * data/bicbiomecraft_zones.dat on the next level save. This wiring existed in
 * the 1.7.10 original (server tick handler) and was lost in the 1.14.4+ ports
 * -- without it no flushDirty() caller existed, setDirty() never fired and
 * zones silently reset every server restart.
 *
 * The storage is a SINGLE per-server instance backed by the OVERWORLD's
 * DimensionDataStorage (zones are a property of overworld terrain). Routing
 * everything to the overworld matters: LevelEvent.Load fires for every
 * dimension, and caching whichever dimension loaded last would scatter the
 * .dat file into DIM folders depending on load order.
 *
 * 1.19.4 mappings:
 * - SavedData (not WorldSavedData -- no name in constructor)
 * - computeIfAbsent(factory-from-nbt, factory-no-args, dataName)
 * - ServerLevel.getSeed() for world seed
 * - WorldEvent -> LevelEvent (getWorld() -> getLevel())
 */
public class ZoneStorage extends SavedData {

    private static final Logger LOGGER = LogManager.getLogger("BicBiomeCraft");

    private static final String DATA_NAME = "bicbiomecraft_zones";

    /**
     * Immutable per-chunk record: the assigned zone plus the BiomeType
     * archetype the chunk was generated as. The archetype BOUNDS neighbor
     * consensus (findNeighborZone adopts same-archetype neighbors only),
     * restoring the 1.7.10 invariant that a zone is a property of the BIOME
     * REGION -- the original flood-fill stopped at biome edges, but the
     * consensus port dropped that check because BiomeSource.getNoiseBiome()
     * is not worker-thread-safe. The archetype arrives as a getOrAssignZone
     * parameter instead, so no biome lookups happen off-thread.
     *
     * archetype == null means "unknown" (legacy pre-archetype saves, client
     * sync entries) and is treated as wildcard: adoptable by any requester.
     * Immutability keeps zone+archetype atomic under ConcurrentHashMap
     * putIfAbsent races.
     */
    private static final class ZoneEntry {
        final ZoneType zone;
        final BiomeType archetype;

        ZoneEntry(ZoneType zone, BiomeType archetype) {
            this.zone = zone;
            this.archetype = archetype;
        }
    }

    private final Map<Long, ZoneEntry> chunkZones = new ConcurrentHashMap<>();

    private static final int CONSENSUS_RADIUS = 6;

    private static final ZoneType[] ZONE_VALUES = ZoneType.values();

    private static final Map<String, ZoneType> ZONE_BY_NAME = new HashMap<>();
    private static final Map<String, BiomeType> ARCHETYPE_BY_NAME = new HashMap<>();
    static {
        for (ZoneType z : ZONE_VALUES) {
            ZONE_BY_NAME.put(z.name(), z);
        }
        for (BiomeType b : BiomeType.values()) {
            ARCHETYPE_BY_NAME.put(b.name(), b);
        }
    }

    private final AtomicBoolean pendingDirty = new AtomicBoolean(false);

    private static volatile ZoneStorage serverInstance;
    private static volatile long cachedWorldSeed;

    public static ZoneStorage getServerInstance() { return serverInstance; }
    public static long getCachedWorldSeed() { return cachedWorldSeed; }

    public ZoneStorage() { }

    public ZoneStorage(CompoundTag nbt) {
        load(nbt);
    }

    private static long key(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    private static int keyX(long key) { return (int) (key >> 32); }
    private static int keyZ(long key) { return (int) (key & 0xFFFFFFFFL); }

    public ZoneType getZone(int chunkX, int chunkZ) {
        ZoneEntry entry = chunkZones.get(key(chunkX, chunkZ));
        return entry != null ? entry.zone : null;
    }

    /**
     * Returns the stored BiomeType archetype for a chunk, or null if the chunk
     * has no zone entry or was stored without an archetype (legacy/client sync).
     * Used by zone-boundary blending to verify that adjacent chunks share the
     * same archetype before creating a vanilla-grass buffer ring.
     */
    public BiomeType getArchetype(int chunkX, int chunkZ) {
        ZoneEntry entry = chunkZones.get(key(chunkX, chunkZ));
        return entry != null ? entry.archetype : null;
    }

    /**
     * Direct write without an archetype (stored as null = wildcard). Only the
     * CLIENT uses this (ZoneSyncMessage carries just chunkX/chunkZ/zoneOrdinal
     * -- archetype deliberately does NOT sync: the client never runs neighbor
     * consensus, it only reads stored zones and falls back to deterministic
     * Voronoi, so the archetype would be dead weight on the wire).
     */
    public void setZone(int chunkX, int chunkZ, ZoneType zone) {
        chunkZones.put(key(chunkX, chunkZ), new ZoneEntry(zone, null));
        setDirtyDeferred();
    }

    /**
     * Amplifier for exotic seed-through: the actual seed chance for a given
     * exotic zone = min(declaredWeight * EXOTIC_AMPLIFIER, EXOTIC_SEED_CAP).
     * A 1% declared exotic gets ~5% seed chance; a 14% mushroom-in-swamp
     * gets the capped 15%. This prevents rare exotics from flooding via
     * consensus after a single seed event. Tunable.
     */
    static final double EXOTIC_AMPLIFIER = 2.0;
    static final double EXOTIC_SEED_CAP = 0.10;

    /**
     * Seed offset for the exotic seed-through deterministic random, ensuring
     * it is uncorrelated with the Voronoi cell hash and consensus neighbor
     * search order.
     */
    private static final long EXOTIC_SEED_OFFSET = 0xEE501C_5EED_00L;

    /**
     * Returns the zone for a chunk, assigning via neighbor consensus if not stored.
     * Thread-safe: uses ConcurrentHashMap for all state.
     *
     * Neighbor consensus on 1.18.2+ does NOT use BiomeSource.getNoiseBiome() because
     * it requires a Climate.Sampler which is not available on worker threads.
     * Instead, it searches for the nearest stored SAME-ARCHETYPE neighbor (see
     * ZoneEntry javadoc): adopting any stored neighbor regardless of biome let
     * one early roll flood winner-takes-all through contiguously generated
     * terrain across biome boundaries (measured: a contiguous 53x53-chunk
     * swath + spawn region, 1,695 assigned chunks, collapsed to THREE zone
     * families with zero exotics/hybrids despite ~10% declared weight).
     * Zero same-archetype neighbors within CONSENSUS_RADIUS means a
     * fresh deterministic Voronoi roll -- each biome region rolls its own zone.
     *
     * EXOTIC SEED-THROUGH: when a consensus neighbor IS found but is cosmetic
     * (not exotic/hybrid), also compute the Voronoi roll. If it produces an
     * exotic or hybrid zone type, override the consensus result with probability
     * EXOTIC_SEED_CHANCE. This seeds exotic regions into contiguous terrain
     * where consensus would otherwise suppress them entirely. Never overrides
     * exotic->cosmetic: exotic neighbors are always adopted.
     */
    public ZoneType getOrAssignZone(long seed, int chunkX, int chunkZ, BiomeType archetype) {
        ZoneEntry existing = chunkZones.get(key(chunkX, chunkZ));
        if (existing != null) return existing.zone;

        ZoneType neighbor = findNeighborZone(chunkX, chunkZ, archetype);
        if (neighbor != null) {
            ZoneType assigned = neighbor;

            // Exotic seed-through: if the consensus neighbor is cosmetic,
            // check if the Voronoi roll produces an exotic/hybrid and
            // probabilistically override.
            if (!neighbor.isExoticOrHybrid()) {
                int blockX = chunkX * 16 + 8;
                int blockZ = chunkZ * 16 + 8;
                ZoneType voronoiRoll = ZoneResolver.getZone(seed, blockX, blockZ, archetype);

                if (voronoiRoll.isExoticOrHybrid()) {
                    double declaredWeight = getDeclaredWeight(archetype, voronoiRoll);
                    double seedChance = Math.min(declaredWeight * EXOTIC_AMPLIFIER, EXOTIC_SEED_CAP);
                    double seedRoll = exoticSeedRoll(seed, chunkX, chunkZ);
                    if (seedRoll < seedChance) {
                        assigned = voronoiRoll;
                        LOGGER.info("[zone] Exotic seed-through: chunk {},{} zone={} overriding consensus neighbor {} (weight={}, p={})",
                            chunkX, chunkZ, voronoiRoll.name(), neighbor.name(),
                            String.format("%.3f", declaredWeight), String.format("%.3f", seedChance));
                    }
                }
            }

            ZoneEntry race = chunkZones.putIfAbsent(key(chunkX, chunkZ), new ZoneEntry(assigned, archetype));
            setDirtyDeferred();
            return race != null ? race.zone : assigned;
        }

        int blockX = chunkX * 16 + 8;
        int blockZ = chunkZ * 16 + 8;
        ZoneType zone = ZoneResolver.getZone(seed, blockX, blockZ, archetype);

        ZoneEntry raceWinner = chunkZones.putIfAbsent(key(chunkX, chunkZ), new ZoneEntry(zone, archetype));
        setDirtyDeferred();
        return raceWinner != null ? raceWinner.zone : zone;
    }

    /**
     * Deterministic [0, 1) roll for exotic seed-through, seeded from world seed
     * + chunk coordinates. Uses the same LCG hash approach as ZoneResolver to
     * ensure good distribution and determinism across threads.
     */
    private static double exoticSeedRoll(long worldSeed, int chunkX, int chunkZ) {
        long hash = (worldSeed + EXOTIC_SEED_OFFSET)
                ^ ((long) chunkX * 6364136223846793005L)
                ^ ((long) chunkZ * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        return ((double) ((hash >>> 16) & 0xFFFFFFFFL)) / 4294967296.0;
    }

    private static double getDeclaredWeight(BiomeType archetype, ZoneType zone) {
        if (archetype == null) return 0.01;
        for (ZoneWeight w : archetype.zoneWeights()) {
            if (w.zone() == zone) return w.weight();
        }
        return 0.01;
    }

    /**
     * Overload that extracts seed from the Level.
     */
    public ZoneType getOrAssignZone(Level world, int chunkX, int chunkZ, BiomeType archetype) {
        if (world.isClientSide) {
            ZoneType existing = getZone(chunkX, chunkZ);
            if (existing != null) return existing;
            int blockX = chunkX * 16 + 8;
            int blockZ = chunkZ * 16 + 8;
            // Temporary fallback until server zone sync arrives; cached seed keeps
            // it consistent with the server's Voronoi seeding (0L diverged).
            return ZoneResolver.getZone(getCachedWorldSeed(), blockX, blockZ, archetype);
        }

        long seed = world instanceof ServerLevel
            ? ((ServerLevel) world).getSeed() : 0L;
        return getOrAssignZone(seed, chunkX, chunkZ, archetype);
    }

    /**
     * Searches outward in expanding square rings for the nearest stored chunk
     * whose archetype matches the requester's EXACT BiomeType (the identity
     * getOrAssignZone receives from BiomeDefinition.type() -- hills/base
     * variants of one family already share a BiomeType, no extra grouping).
     * Different-archetype neighbors are skipped and the ring search continues;
     * legacy entries with null archetype are wildcard-adoptable. No biome
     * lookups happen here -- the archetype arrives as a parameter, keeping
     * this safe on worker threads (BiomeSource.getNoiseBiome() is not).
     */
    private ZoneType findNeighborZone(int cx, int cz, BiomeType archetype) {
        for (int r = 1; r <= CONSENSUS_RADIUS; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;

                    ZoneEntry e = chunkZones.get(key(cx + dx, cz + dz));
                    if (e != null
                            && (e.archetype == null || archetype == null || e.archetype == archetype)) {
                        return e.zone;
                    }
                }
            }
        }
        return null;
    }

    private void setDirtyDeferred() {
        pendingDirty.set(true);
    }

    /**
     * Snapshot of every assigned chunk zone, for the env-gated debug tally
     * (DebugWorldGenDriver BBC_ZONETALLY). Decode keys with chunkXOf/chunkZOf.
     */
    public Map<Long, ZoneType> snapshotZones() {
        Map<Long, ZoneType> out = new HashMap<>(chunkZones.size() * 2);
        for (Map.Entry<Long, ZoneEntry> e : chunkZones.entrySet()) {
            out.put(e.getKey(), e.getValue().zone);
        }
        return out;
    }

    /**
     * Snapshot of every assigned chunk's stored archetype (null values for
     * legacy/client entries), for the BBC_ZONETALLY per-archetype breakdown.
     */
    public Map<Long, BiomeType> snapshotArchetypes() {
        Map<Long, BiomeType> out = new HashMap<>(chunkZones.size() * 2);
        for (Map.Entry<Long, ZoneEntry> e : chunkZones.entrySet()) {
            out.put(e.getKey(), e.getValue().archetype);
        }
        return out;
    }

    public static int chunkXOf(long key) { return keyX(key); }
    public static int chunkZOf(long key) { return keyZ(key); }

    /**
     * SERVER-THREAD flush of the deferred dirty flag (see class javadoc).
     * Wired in BicBiomeCraft: every ServerTickEvent END (primary -- the CAS
     * makes the call free when nothing changed), on ServerStoppingEvent
     * (BEFORE the final saveAllChunks, covering assignments after the last
     * tick), on LevelEvent.Save (marks late worker-thread assignments for the
     * NEXT save; the event fires after DimensionDataStorage.save()), and on
     * overworld unload before clearServerInstance().
     */
    public void flushDirty() {
        if (pendingDirty.compareAndSet(true, false)) {
            setDirty();
        }
    }

    /**
     * Four on-disk formats are readable (newest first):
     * 1. chunkX/chunkZ int arrays + zoneNameList + archetypeNameList (NBT
     *    ListTag of StringTag) — current format, scales unboundedly (no single
     *    string can exceed Java's 64KB modified-UTF8 limit)
     * 2. chunkX/chunkZ + zoneNames + archetypeNames semicolon-delimited
     *    strings (legacy 879d83c format; works for small worlds)
     * 3. chunkX/chunkZ + zoneNames only (pre-archetype) -> archetype = null,
     *    wildcard-adoptable legacy data
     * 4. chunkX/chunkZ + "zone" ordinal int array (ancient) -> archetype = null
     */
    private void load(CompoundTag nbt) {
        chunkZones.clear();

        if (!nbt.contains("chunkX")) return;

        int[] xs = nbt.getIntArray("chunkX");
        int[] zs = nbt.getIntArray("chunkZ");

        if (nbt.contains("zoneNameList", Tag.TAG_LIST)) {
            // Format 1: list tags (current)
            ListTag zoneList = nbt.getList("zoneNameList", Tag.TAG_STRING);
            ListTag archList = nbt.contains("archetypeNameList", Tag.TAG_LIST)
                ? nbt.getList("archetypeNameList", Tag.TAG_STRING) : null;
            int count = Math.min(xs.length, Math.min(zs.length, zoneList.size()));
            for (int i = 0; i < count; i++) {
                ZoneType zone = ZONE_BY_NAME.get(zoneList.getString(i));
                if (zone != null) {
                    BiomeType archetype = null;
                    if (archList != null && i < archList.size()) {
                        String archName = archList.getString(i);
                        if (!archName.isEmpty()) {
                            archetype = ARCHETYPE_BY_NAME.get(archName);
                        }
                    }
                    chunkZones.put(key(xs[i], zs[i]), new ZoneEntry(zone, archetype));
                }
            }
            LOGGER.info("[zones] loaded {} chunks from list-tag format", chunkZones.size());
        } else if (nbt.contains("zoneNames")) {
            // Format 2/3: semicolon-delimited strings (legacy)
            String[] names = nbt.getString("zoneNames").split(";", -1);
            String[] archNames = nbt.contains("archetypeNames")
                ? nbt.getString("archetypeNames").split(";", -1) : null;
            int count = Math.min(xs.length, Math.min(zs.length, names.length));
            for (int i = 0; i < count; i++) {
                ZoneType zone = ZONE_BY_NAME.get(names[i]);
                if (zone != null) {
                    BiomeType archetype = (archNames != null && i < archNames.length)
                        ? ARCHETYPE_BY_NAME.get(archNames[i]) : null;
                    chunkZones.put(key(xs[i], zs[i]), new ZoneEntry(zone, archetype));
                }
            }
            LOGGER.info("[zones] loaded {} chunks from legacy semicolon-string format (will upgrade on save)", chunkZones.size());
        } else if (nbt.contains("zone")) {
            // Format 4: ordinal int array (ancient)
            int[] zones = nbt.getIntArray("zone");
            int count = Math.min(xs.length, Math.min(zs.length, zones.length));
            for (int i = 0; i < count; i++) {
                int ordinal = zones[i];
                if (ordinal >= 0 && ordinal < ZONE_VALUES.length) {
                    chunkZones.put(key(xs[i], zs[i]), new ZoneEntry(ZONE_VALUES[ordinal], null));
                }
            }
            LOGGER.info("[zones] loaded {} chunks from ancient ordinal-int format (will upgrade on save)", chunkZones.size());
        }
    }

    /**
     * Saves in list-tag format: parallel IntArrays for chunkX/chunkZ plus
     * ListTag(StringTag) for zoneNameList and archetypeNameList. Each entry
     * is its own NBT string — no single string can grow past the 64KB
     * modified-UTF8 limit that broke semicolon-delimited saves at ~10k chunks.
     */
    @Override
    @SuppressWarnings("unchecked")
    public CompoundTag save(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registries) {
        Map.Entry<Long, ZoneEntry>[] entries = chunkZones.entrySet().toArray(new Map.Entry[0]);
        int size = entries.length;
        int[] xs = new int[size];
        int[] zs = new int[size];
        ListTag zoneList = new ListTag();
        ListTag archList = new ListTag();

        for (int i = 0; i < size; i++) {
            long k = entries[i].getKey();
            xs[i] = keyX(k);
            zs[i] = keyZ(k);
            ZoneEntry entry = entries[i].getValue();
            zoneList.add(StringTag.valueOf(entry.zone.name()));
            archList.add(StringTag.valueOf(entry.archetype != null ? entry.archetype.name() : ""));
        }

        nbt.putIntArray("chunkX", xs);
        nbt.putIntArray("chunkZ", zs);
        nbt.put("zoneNameList", zoneList);
        nbt.put("archetypeNameList", archList);
        // Intentionally omit legacy zoneNames/archetypeNames strings —
        // any save in the new format will be loaded by the new code path.
        LOGGER.info("[zones] saved {} chunks in list-tag format", size);
        return nbt;
    }

    public static ZoneStorage get(Level world) {
        if (world != null && !world.isClientSide) {
            ZoneStorage cached = serverInstance;
            if (cached != null) return cached;
            if (world instanceof ServerLevel) {
                // Always back the storage by the OVERWORLD's DimensionDataStorage
                // (data/bicbiomecraft_zones.dat), regardless of which dimension
                // asked -- zones describe overworld terrain.
                ServerLevel sw = (ServerLevel) world;
                ServerLevel overworld = sw.getServer().overworld();
                ServerLevel target = overworld != null ? overworld : sw;
                ZoneStorage loaded = target.getDataStorage().computeIfAbsent(
                    new SavedData.Factory<>(ZoneStorage::new, (nbt, provider) -> new ZoneStorage(nbt)), DATA_NAME);
                serverInstance = loaded;
                if (cachedWorldSeed == 0) {
                    cachedWorldSeed = target.getSeed();
                }
                return loaded;
            }
        }
        return getClientInstance();
    }

    /**
     * Caches the per-server instance at LevelEvent.Load. Only the OVERWORLD
     * creates/loads the instance: the event fires for every dimension, and
     * before this guard the LAST dimension to load (usually the End) won the
     * cache -- so the persisted file would have landed in that dimension's
     * data folder instead of data/bicbiomecraft_zones.dat.
     */
    public static void initServerInstance(ServerLevel serverWorld) {
        if (serverWorld.dimension() != Level.OVERWORLD) return;
        ZoneStorage storage = serverWorld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(ZoneStorage::new, (nbt, provider) -> new ZoneStorage(nbt)), DATA_NAME);
        serverInstance = storage;
        cachedWorldSeed = serverWorld.getSeed();
    }

    public static void clearServerInstance() {
        serverInstance = null;
    }

    private static ZoneStorage clientInstance;

    private static ZoneStorage getClientInstance() {
        if (clientInstance == null) {
            clientInstance = new ZoneStorage();
        }
        return clientInstance;
    }
}
