package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.provider.BiomeProvider;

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
 * - markDirty() is deferred: sets a flag that the server tick flushes
 * - Cached singleton set during WorldEvent.Load, read from worker threads
 *
 * 1.16.5 mappings:
 * - read() -> load()
 * - write() -> save()
 * - isRemote -> isClientSide
 * - getSavedData() -> getDataStorage()
 * - markDirty() -> setDirty()
 * - BiomeProvider.getNoiseBiome(x>>2, 0, z>>2) for quarter-resolution
 */
public class ZoneStorage extends WorldSavedData {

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
    private static volatile BiomeProvider cachedBiomeProvider;
    private static volatile long cachedWorldSeed;

    public static ZoneStorage getServerInstance() { return serverInstance; }
    public static BiomeProvider getCachedBiomeProvider() { return cachedBiomeProvider; }
    public static long getCachedWorldSeed() { return cachedWorldSeed; }

    public ZoneStorage() {
        super(DATA_NAME);
    }

    public ZoneStorage(String name) {
        super(name);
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
     * Thread-safe: uses seed + BiomeProvider instead of World reference.
     */
    public ZoneType getOrAssignZone(long seed, BiomeProvider biomeProvider,
                                     int chunkX, int chunkZ, BiomeType archetype) {
        ZoneType existing = getZone(chunkX, chunkZ);
        if (existing != null) return existing;

        if (biomeProvider != null) {
            ZoneType neighbor = findNeighborZone(biomeProvider, chunkX, chunkZ, archetype);
            if (neighbor != null) {
                ZoneType race = chunkZones.putIfAbsent(key(chunkX, chunkZ), neighbor);
                setDirtyDeferred();
                return race != null ? race : neighbor;
            }
        }

        int blockX = chunkX * 16 + 8;
        int blockZ = chunkZ * 16 + 8;
        ZoneType zone = ZoneResolver.getZone(seed, blockX, blockZ, archetype);

        ZoneType raceWinner = chunkZones.putIfAbsent(key(chunkX, chunkZ), zone);
        setDirtyDeferred();
        return raceWinner != null ? raceWinner : zone;
    }

    /**
     * Legacy overload that extracts seed and BiomeProvider from the World.
     * ONLY safe to call from the server thread.
     */
    public ZoneType getOrAssignZone(World world, int chunkX, int chunkZ, BiomeType archetype) {
        if (world.isClientSide) {
            ZoneType existing = getZone(chunkX, chunkZ);
            if (existing != null) return existing;
            int blockX = chunkX * 16 + 8;
            int blockZ = chunkZ * 16 + 8;
            return ZoneResolver.getZone(0L, blockX, blockZ, archetype);
        }

        BiomeProvider bp = null;
        if (world instanceof net.minecraft.world.server.ServerWorld) {
            net.minecraft.world.server.ServerWorld sw = (net.minecraft.world.server.ServerWorld) world;
            bp = sw.getChunkSource().getGenerator().getBiomeSource();
        }
        long seed = world instanceof net.minecraft.world.server.ServerWorld
            ? ((net.minecraft.world.server.ServerWorld) world).getSeed() : 0L;
        return getOrAssignZone(seed, bp, chunkX, chunkZ, archetype);
    }

    /**
     * Searches outward in expanding square rings for the nearest same-archetype
     * chunk that already has a zone assigned.
     * Uses BiomeProvider.getNoiseBiome() (thread-safe, no chunk loading).
     */
    private ZoneType findNeighborZone(BiomeProvider biomeProvider,
                                       int cx, int cz, BiomeType archetype) {
        for (int r = 1; r <= CONSENSUS_RADIUS; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;

                    ZoneType z = chunkZones.get(key(cx + dx, cz + dz));
                    if (z == null) continue;

                    int blockX = (cx + dx) * 16 + 8;
                    int blockZ = (cz + dz) * 16 + 8;
                    Biome biome = biomeProvider.getNoiseBiome(blockX >> 2, 0, blockZ >> 2);
                    ParameterizedBiome pb = ParameterizedBiome.getByBiome(biome);
                    if (pb != null && pb.getDefinition().type() == archetype) {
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

    public void flushDirty() {
        if (pendingDirty.compareAndSet(true, false)) {
            setDirty();
        }
    }

    @Override
    public void load(CompoundNBT nbt) {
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
    public CompoundNBT save(CompoundNBT nbt) {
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

    public static ZoneStorage get(World world) {
        if (world != null && !world.isClientSide) {
            ZoneStorage cached = serverInstance;
            if (cached != null) return cached;
            if (world instanceof net.minecraft.world.server.ServerWorld) {
                net.minecraft.world.server.ServerWorld sw = (net.minecraft.world.server.ServerWorld) world;
                ZoneStorage loaded = sw.getDataStorage().computeIfAbsent(ZoneStorage::new, DATA_NAME);
                serverInstance = loaded;
                if (cachedBiomeProvider == null) {
                    cachedBiomeProvider = sw.getChunkSource().getGenerator().getBiomeSource();
                }
                if (cachedWorldSeed == 0) {
                    cachedWorldSeed = sw.getSeed();
                }
                return loaded;
            }
        }
        return getClientInstance();
    }

    public static void initServerInstance(net.minecraft.world.server.ServerWorld serverWorld) {
        ZoneStorage storage = serverWorld.getDataStorage().computeIfAbsent(ZoneStorage::new, DATA_NAME);
        serverInstance = storage;
        cachedBiomeProvider = serverWorld.getChunkSource().getGenerator().getBiomeSource();
        cachedWorldSeed = serverWorld.getSeed();
    }

    public static void clearServerInstance() {
        serverInstance = null;
        cachedBiomeProvider = null;
    }

    private static ZoneStorage clientInstance;

    private static ZoneStorage getClientInstance() {
        if (clientInstance == null) {
            clientInstance = new ZoneStorage();
        }
        return clientInstance;
    }
}
