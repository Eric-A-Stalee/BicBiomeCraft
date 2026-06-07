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
 * In 1.14.4, buildSurface() and decorate() run on WORKER THREADS, not the
 * server thread. This class must be safe to call from any thread:
 * - chunkZones is a ConcurrentHashMap (lock-free reads/writes)
 * - Zone assignment uses neighbor consensus (pull), not flood-fill (push)
 * - Each chunk only writes its OWN entry — never writes other chunks' entries
 * - markDirty() is deferred: sets a flag that the server tick flushes
 * - get() caches a singleton per server world (set during WorldEvent.Load
 *   on the server thread, read from worker threads without synchronization)
 * - getOrAssignZone() accepts seed + BiomeProvider instead of World, so
 *   callers never need to pass a World reference from worker threads
 */
public class ZoneStorage extends WorldSavedData {

    private static final String DATA_NAME = "bicbiomecraft_zones";

    private final Map<Long, ZoneType> chunkZones = new ConcurrentHashMap<Long, ZoneType>();

    private static final int CONSENSUS_RADIUS = 16;

    private static final ZoneType[] ZONE_VALUES = ZoneType.values();

    private static final Map<String, ZoneType> ZONE_BY_NAME = new HashMap<String, ZoneType>();
    static {
        for (ZoneType z : ZONE_VALUES) {
            ZONE_BY_NAME.put(z.name(), z);
        }
    }

    /**
     * Deferred dirty flag. Worker threads set this to true via setDirtyDeferred();
     * the server thread checks and calls markDirty() during world tick.
     * This avoids the deadlock caused by markDirty() triggering I/O scheduling
     * from a worker thread while the server thread holds the save lock.
     */
    private final AtomicBoolean pendingDirty = new AtomicBoolean(false);

    /**
     * Cached server-side singleton. Set on the server thread during
     * WorldEvent.Load (before any chunk generation starts), read from
     * worker threads without synchronization. Cleared on WorldEvent.Unload.
     *
     * This eliminates the need to call world.getSavedData().getOrCreate()
     * from worker threads, which was a major deadlock source (getSavedData()
     * synchronizes on the server's data map).
     */
    private static volatile ZoneStorage serverInstance;

    /** Returns the cached server-side singleton, or null if not yet loaded. */
    public static ZoneStorage getServerInstance() { return serverInstance; }

    /**
     * Cached BiomeProvider for flood-fill. Set alongside serverInstance
     * during WorldEvent.Load. Safe to read from any thread (BiomeProvider
     * is itself thread-safe -- it reads from pre-computed noise maps).
     */
    private static volatile BiomeProvider cachedBiomeProvider;

    /**
     * Cached world seed. Set alongside serverInstance during WorldEvent.Load.
     */
    private static volatile long cachedWorldSeed;

    // =========================================================================
    // Constructors
    // =========================================================================

    public ZoneStorage() {
        super(DATA_NAME);
    }

    public ZoneStorage(String name) {
        super(name);
    }

    // =========================================================================
    // Chunk coordinate packing
    // =========================================================================

    private static long key(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    private static int keyX(long key) {
        return (int) (key >> 32);
    }

    private static int keyZ(long key) {
        return (int) (key & 0xFFFFFFFFL);
    }

    // =========================================================================
    // Zone lookup and assignment
    // =========================================================================

    public ZoneType getZone(int chunkX, int chunkZ) {
        return chunkZones.get(key(chunkX, chunkZ));
    }

    public void setZone(int chunkX, int chunkZ, ZoneType zone) {
        chunkZones.put(key(chunkX, chunkZ), zone);
        setDirtyDeferred();
    }

    // =========================================================================
    // Public API: get-or-assign with neighbor consensus (thread-safe, zero world access)
    // =========================================================================

    /**
     * Returns the zone for a chunk, assigning via neighbor consensus if not stored.
     *
     * PULL model: each chunk checks nearby same-archetype chunks for an existing
     * zone and adopts it. Only falls back to Voronoi when no neighbors exist
     * (first chunk in a biome region). Each chunk only writes its OWN entry —
     * never writes other chunks' entries — eliminating the flood-fill race
     * condition that caused zone patchwork in multi-threaded worldgen.
     *
     * @param seed          world seed for Voronoi zone computation
     * @param biomeProvider BiomeProvider for neighbor archetype queries (may be null
     *                      for Voronoi-only fallback on client or early init)
     * @param chunkX        chunk X coordinate
     * @param chunkZ        chunk Z coordinate
     * @param archetype     biome archetype for weight table selection
     * @return the zone type for this chunk
     */
    public ZoneType getOrAssignZone(long seed, BiomeProvider biomeProvider,
                                     int chunkX, int chunkZ, BiomeType archetype) {
        ZoneType existing = getZone(chunkX, chunkZ);
        if (existing != null) {
            return existing;
        }

        // Neighbor consensus: adopt zone from nearest same-archetype chunk
        if (biomeProvider != null) {
            ZoneType neighbor = findNeighborZone(biomeProvider, chunkX, chunkZ, archetype);
            if (neighbor != null) {
                ZoneType race = chunkZones.putIfAbsent(key(chunkX, chunkZ), neighbor);
                setDirtyDeferred();
                return race != null ? race : neighbor;
            }
        }

        // No same-archetype neighbors with zones — first chunk in this biome region.
        // Pick via Voronoi. With 2000-block cells and 200-500 block biome regions,
        // simultaneous first-access chunks almost always land in the same cell.
        int blockX = chunkX * 16 + 8;
        int blockZ = chunkZ * 16 + 8;
        ZoneType zone = ZoneResolver.getZone(seed, blockX, blockZ, archetype);

        ZoneType raceWinner = chunkZones.putIfAbsent(key(chunkX, chunkZ), zone);
        setDirtyDeferred();
        return raceWinner != null ? raceWinner : zone;
    }

    /**
     * Legacy overload that extracts seed and BiomeProvider from the World.
     * ONLY safe to call from the server thread (e.g., ZoneSyncEventHandler tick,
     * entity spawn events). Worker threads must use the seed+BiomeProvider overload.
     */
    public ZoneType getOrAssignZone(World world, int chunkX, int chunkZ, BiomeType archetype) {
        if (world.isRemote) {
            // Client side: Voronoi-only, no flood-fill
            ZoneType existing = getZone(chunkX, chunkZ);
            if (existing != null) {
                return existing;
            }
            int blockX = chunkX * 16 + 8;
            int blockZ = chunkZ * 16 + 8;
            return ZoneResolver.getZone(world.getSeed(), blockX, blockZ, archetype);
        }

        BiomeProvider bp = null;
        if (world instanceof net.minecraft.world.server.ServerWorld) {
            net.minecraft.world.server.ServerWorld sw = (net.minecraft.world.server.ServerWorld) world;
            bp = sw.getChunkProvider().getChunkGenerator().getBiomeProvider();
        }
        return getOrAssignZone(world.getSeed(), bp, chunkX, chunkZ, archetype);
    }

    /**
     * Searches outward in expanding square rings for the nearest same-archetype
     * chunk that already has a zone assigned. Returns null if none found within
     * CONSENSUS_RADIUS chunks.
     *
     * Uses BiomeProvider.getNoiseBiome() (thread-safe, no chunk loading) to verify
     * archetype match — only adopts zones from chunks of the same biome type.
     *
     * 1.15.2: BiomeProvider.getBiome(x,z) replaced by getNoiseBiome(x>>2, 0, z>>2).
     * Biome coordinates are at 4-block resolution.
     */
    private ZoneType findNeighborZone(BiomeProvider biomeProvider,
                                       int cx, int cz, BiomeType archetype) {
        for (int r = 1; r <= CONSENSUS_RADIUS; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;

                    ZoneType z = chunkZones.get(key(cx + dx, cz + dz));
                    if (z == null) continue;

                    // 1.15.2: getNoiseBiome takes biome coords (blockCoord >> 2)
                    int blockX = (cx + dx) * 16 + 8;
                    int blockZ = (cz + dz) * 16 + 8;
                    Biome biome = biomeProvider.getNoiseBiome(blockX >> 2, 0, blockZ >> 2);
                    if (biome instanceof ParameterizedBiome) {
                        ParameterizedBiome pb = (ParameterizedBiome) biome;
                        if (pb.getDefinition().type() == archetype) {
                            return z;
                        }
                    }
                }
            }
        }
        return null;
    }

    // =========================================================================
    // Deferred dirty flag (thread-safe markDirty)
    // =========================================================================

    /**
     * Sets the deferred dirty flag. Safe to call from any thread.
     * The actual markDirty() call happens on the server thread via flushDirty().
     */
    private void setDirtyDeferred() {
        pendingDirty.set(true);
    }

    /**
     * Called from the server thread (e.g., world tick event) to flush the
     * deferred dirty flag into the actual WorldSavedData.markDirty().
     * This ensures I/O scheduling only happens on the server thread.
     */
    public void flushDirty() {
        if (pendingDirty.compareAndSet(true, false)) {
            markDirty();
        }
    }

    // =========================================================================
    // NBT serialization (1.13.2: read/write instead of readFromNBT/writeToNBT)
    // =========================================================================

    @Override
    public void read(CompoundNBT nbt) {
        chunkZones.clear();

        if (!nbt.contains("chunkX")) {
            return;
        }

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
    public CompoundNBT write(CompoundNBT nbt) {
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

    // =========================================================================
    // World accessor -- cached singleton, safe from any thread
    // =========================================================================

    /**
     * Returns the ZoneStorage for the current server world.
     *
     * On the server side, returns the cached singleton that was set during
     * WorldEvent.Load. This is safe to call from worker threads because it
     * never touches world.getSavedData() (which synchronizes and deadlocks).
     *
     * On the client side, returns a static fallback instance populated by
     * ZoneSyncMessage packets from the server.
     */
    public static ZoneStorage get(World world) {
        if (world != null && !world.isRemote) {
            // Server side: use cached singleton (set during WorldEvent.Load).
            // NEVER call world.getSavedData() here -- it synchronizes and
            // deadlocks when called from chunk gen worker threads.
            ZoneStorage cached = serverInstance;
            if (cached != null) {
                return cached;
            }
            // Fallback for edge case: WorldEvent.Load hasn't fired yet.
            // This path only runs on the server thread (world load sequence).
            if (world instanceof net.minecraft.world.server.ServerWorld) {
                net.minecraft.world.server.ServerWorld sw = (net.minecraft.world.server.ServerWorld) world;
                ZoneStorage loaded = sw.getSavedData().getOrCreate(ZoneStorage::new, DATA_NAME);
                serverInstance = loaded;
                if (cachedBiomeProvider == null) {
                    cachedBiomeProvider = sw.getChunkProvider().getChunkGenerator().getBiomeProvider();
                }
                if (cachedWorldSeed == 0) {
                    cachedWorldSeed = sw.getSeed();
                }
                return loaded;
            }
        }
        return getClientInstance();
    }

    /**
     * Returns the cached BiomeProvider for the current server world.
     * Safe to call from any thread. Returns null if no world is loaded.
     */
    public static BiomeProvider getCachedBiomeProvider() {
        return cachedBiomeProvider;
    }

    /**
     * Returns the cached world seed. Safe to call from any thread.
     */
    public static long getCachedWorldSeed() {
        return cachedWorldSeed;
    }

    /**
     * Initializes the server-side singleton. Called from WorldEvent.Load
     * on the server thread, BEFORE any chunk generation starts.
     */
    public static void initServerInstance(net.minecraft.world.server.ServerWorld serverWorld) {
        ZoneStorage storage = serverWorld.getSavedData().getOrCreate(ZoneStorage::new, DATA_NAME);
        serverInstance = storage;
        cachedBiomeProvider = serverWorld.getChunkProvider().getChunkGenerator().getBiomeProvider();
        cachedWorldSeed = serverWorld.getSeed();
    }

    /**
     * Clears the server-side singleton. Called from WorldEvent.Unload.
     */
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
