package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Per-world persistent storage that maps chunk coordinates to ZoneType.
 *
 * THREAD SAFETY (1.14.4+):
 * In 1.14.4+, buildSurface() and decorate() run on WORKER THREADS.
 * This class must be safe to call from any thread:
 * - chunkZones is a ConcurrentHashMap (lock-free reads/writes)
 * - Zone assignment uses neighbor consensus (pull), not flood-fill (push)
 * - Each chunk only writes its OWN entry -- never writes other chunks' entries
 * - setDirty() is deferred: sets a flag that the server tick flushes
 * - Cached singleton set during LevelEvent.Load, read from worker threads
 *
 * 1.19.4 mappings:
 * - SavedData (not WorldSavedData -- no name in constructor)
 * - computeIfAbsent(factory-from-nbt, factory-no-args, dataName)
 * - ServerLevel.getSeed() for world seed
 * - WorldEvent -> LevelEvent (getWorld() -> getLevel())
 */
public class ZoneStorage extends SavedData {

    private static final String DATA_NAME = "bicbiomecraft_zones";

    private final Map<Long, ZoneType> chunkZones = new ConcurrentHashMap<>();

    private static final int CONSENSUS_RADIUS = 16;

    private static final ZoneType[] ZONE_VALUES = ZoneType.values();

    private static final Map<String, ZoneType> ZONE_BY_NAME = new HashMap<>();
    static {
        for (ZoneType z : ZONE_VALUES) {
            ZONE_BY_NAME.put(z.name(), z);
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
        return chunkZones.get(key(chunkX, chunkZ));
    }

    public void setZone(int chunkX, int chunkZ, ZoneType zone) {
        chunkZones.put(key(chunkX, chunkZ), zone);
        setDirtyDeferred();
    }

    /**
     * Returns the zone for a chunk, assigning via neighbor consensus if not stored.
     * Thread-safe: uses ConcurrentHashMap for all state.
     *
     * Neighbor consensus on 1.18.2+ does NOT use BiomeSource.getNoiseBiome() because
     * it requires a Climate.Sampler which is not available on worker threads.
     * Instead, it searches for the nearest same-zone neighbor by stored entries only.
     */
    public ZoneType getOrAssignZone(long seed, int chunkX, int chunkZ, BiomeType archetype) {
        ZoneType existing = getZone(chunkX, chunkZ);
        if (existing != null) return existing;

        ZoneType neighbor = findNeighborZone(chunkX, chunkZ);
        if (neighbor != null) {
            ZoneType race = chunkZones.putIfAbsent(key(chunkX, chunkZ), neighbor);
            setDirtyDeferred();
            return race != null ? race : neighbor;
        }

        int blockX = chunkX * 16 + 8;
        int blockZ = chunkZ * 16 + 8;
        ZoneType zone = ZoneResolver.getZone(seed, blockX, blockZ, archetype);

        ZoneType raceWinner = chunkZones.putIfAbsent(key(chunkX, chunkZ), zone);
        setDirtyDeferred();
        return raceWinner != null ? raceWinner : zone;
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
     * Searches outward in expanding square rings for the nearest chunk
     * that already has a zone assigned. Does NOT check biome archetype --
     * on 1.18.2+ we cannot safely call BiomeSource.getNoiseBiome() from
     * worker threads without a Climate.Sampler.
     */
    private ZoneType findNeighborZone(int cx, int cz) {
        for (int r = 1; r <= CONSENSUS_RADIUS; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;

                    ZoneType z = chunkZones.get(key(cx + dx, cz + dz));
                    if (z != null) {
                        return z;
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
        return new HashMap<>(chunkZones);
    }

    public static int chunkXOf(long key) { return keyX(key); }
    public static int chunkZOf(long key) { return keyZ(key); }

    public void flushDirty() {
        if (pendingDirty.compareAndSet(true, false)) {
            setDirty();
        }
    }

    private void load(CompoundTag nbt) {
        chunkZones.clear();

        if (!nbt.contains("chunkX")) return;

        int[] xs = nbt.getIntArray("chunkX");
        int[] zs = nbt.getIntArray("chunkZ");

        if (nbt.contains("zoneNames")) {
            String[] names = nbt.getString("zoneNames").split(";", -1);
            int count = Math.min(xs.length, Math.min(zs.length, names.length));
            for (int i = 0; i < count; i++) {
                ZoneType zone = ZONE_BY_NAME.get(names[i]);
                if (zone != null) {
                    chunkZones.put(key(xs[i], zs[i]), zone);
                }
            }
        } else if (nbt.contains("zone")) {
            int[] zones = nbt.getIntArray("zone");
            int count = Math.min(xs.length, Math.min(zs.length, zones.length));
            for (int i = 0; i < count; i++) {
                int ordinal = zones[i];
                if (ordinal >= 0 && ordinal < ZONE_VALUES.length) {
                    chunkZones.put(key(xs[i], zs[i]), ZONE_VALUES[ordinal]);
                }
            }
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public CompoundTag save(CompoundTag nbt) {
        Map.Entry<Long, ZoneType>[] entries = chunkZones.entrySet().toArray(new Map.Entry[0]);
        int size = entries.length;
        int[] xs = new int[size];
        int[] zs = new int[size];
        StringBuilder names = new StringBuilder();

        for (int i = 0; i < size; i++) {
            long k = entries[i].getKey();
            xs[i] = keyX(k);
            zs[i] = keyZ(k);
            if (i > 0) names.append(';');
            names.append(entries[i].getValue().name());
        }

        nbt.putIntArray("chunkX", xs);
        nbt.putIntArray("chunkZ", zs);
        nbt.putString("zoneNames", names.toString());
        return nbt;
    }

    public static ZoneStorage get(Level world) {
        if (world != null && !world.isClientSide) {
            ZoneStorage cached = serverInstance;
            if (cached != null) return cached;
            if (world instanceof ServerLevel) {
                ServerLevel sw = (ServerLevel) world;
                ZoneStorage loaded = sw.getDataStorage().computeIfAbsent(ZoneStorage::new, ZoneStorage::new, DATA_NAME);
                serverInstance = loaded;
                if (cachedWorldSeed == 0) {
                    cachedWorldSeed = sw.getSeed();
                }
                return loaded;
            }
        }
        return getClientInstance();
    }

    public static void initServerInstance(ServerLevel serverWorld) {
        ZoneStorage storage = serverWorld.getDataStorage().computeIfAbsent(ZoneStorage::new, ZoneStorage::new, DATA_NAME);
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
