package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraft.world.biome.Biome;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-world persistent storage that maps chunk coordinates to ZoneType.
 *
 * Migrated to 1.13.2:
 * - readFromNBT -> read(CompoundNBT)
 * - writeToNBT -> write(CompoundNBT)
 * - getPerWorldStorage -> getMapStorage().func_212426_a()
 */
public class ZoneStorage extends WorldSavedData {

    private static final String DATA_NAME = "bicbiomecraft_zones";

    private static final boolean DEBUG_FLOODFILL =
            Boolean.getBoolean("bicbiome.debug.floodfill");

    private final Map<Long, ZoneType> chunkZones = new ConcurrentHashMap<Long, ZoneType>();

    private static final int MAX_RADIUS = 32;

    private static final ZoneType[] ZONE_VALUES = ZoneType.values();

    private static final Map<String, ZoneType> ZONE_BY_NAME = new HashMap<String, ZoneType>();
    static {
        for (ZoneType z : ZONE_VALUES) {
            ZONE_BY_NAME.put(z.name(), z);
        }
    }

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
        markDirty();
    }

    // =========================================================================
    // Public API: get-or-assign with flood-fill
    // =========================================================================

    public ZoneType getOrAssignZone(World world, int chunkX, int chunkZ, BiomeType archetype) {
        ZoneType existing = getZone(chunkX, chunkZ);
        if (existing != null) {
            return existing;
        }

        if (world.isRemote) {
            int blockX = chunkX * 16 + 8;
            int blockZ = chunkZ * 16 + 8;
            return ZoneResolver.getZone(world.getSeed(), blockX, blockZ, archetype);
        }

        int blockX = chunkX * 16 + 8;
        int blockZ = chunkZ * 16 + 8;
        ZoneType zone = ZoneResolver.getZone(world.getSeed(), blockX, blockZ, archetype);

        ZoneType raceWinner = chunkZones.putIfAbsent(key(chunkX, chunkZ), zone);
        if (raceWinner != null) {
            return raceWinner;
        }
        markDirty();

        if (DEBUG_FLOODFILL) {
            long t0 = System.nanoTime();
            floodFillZone(world, chunkX, chunkZ, zone, archetype);
            long elapsed = System.nanoTime() - t0;
            if (elapsed > 500000) {
                int regionSize = 0;
                for (Map.Entry<Long, ZoneType> e : chunkZones.entrySet()) {
                    if (e.getValue() == zone) regionSize++;
                }
                System.out.println("[BicBiome] floodFill took " + (elapsed / 1000000.0)
                    + "ms, zone=" + zone + ", seed=(" + chunkX + "," + chunkZ
                    + "), thread=" + Thread.currentThread().getName()
                    + ", approxRegionSize=" + regionSize);
            }
        } else {
            floodFillZone(world, chunkX, chunkZ, zone, archetype);
        }

        return zone;
    }

    private void floodFillZone(World world, int startX, int startZ,
                               ZoneType zone, BiomeType archetype) {
        Queue<Long> queue = new LinkedList<Long>();
        Set<Long> visited = new HashSet<Long>();

        long startKey = key(startX, startZ);
        queue.add(startKey);
        visited.add(startKey);

        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        while (!queue.isEmpty()) {
            long current = queue.poll();
            int cx = keyX(current);
            int cz = keyZ(current);

            if (Math.abs(cx - startX) > MAX_RADIUS || Math.abs(cz - startZ) > MAX_RADIUS) {
                continue;
            }

            if (current != startKey && chunkZones.containsKey(current)) {
                continue;
            }

            if (current != startKey) {
                Biome biome = world.getBiome(new net.minecraft.util.math.BlockPos(cx * 16 + 8, 0, cz * 16 + 8));
                if (!(biome instanceof ParameterizedBiome)) {
                    continue;
                }
                ParameterizedBiome pb = (ParameterizedBiome) biome;
                if (pb.getDefinition().type() != archetype) {
                    continue;
                }

                chunkZones.putIfAbsent(current, zone);
            }

            for (int[] dir : directions) {
                int nx = cx + dir[0];
                int nz = cz + dir[1];
                long neighborKey = key(nx, nz);
                if (!visited.contains(neighborKey) && !chunkZones.containsKey(neighborKey)) {
                    visited.add(neighborKey);
                    queue.add(neighborKey);
                }
            }
        }

        markDirty();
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
    // World accessor (1.14.4: ServerWorld.getSavedData())
    // =========================================================================

    public static ZoneStorage get(World world) {
        if (world instanceof net.minecraft.world.server.ServerWorld) {
            net.minecraft.world.server.ServerWorld serverWorld = (net.minecraft.world.server.ServerWorld) world;
            return serverWorld.getSavedData().getOrCreate(ZoneStorage::new, DATA_NAME);
        }
        // Client-side: use a static fallback instance
        // (zone data is synced from server via ZoneSyncMessage packets)
        return getClientInstance();
    }

    private static ZoneStorage clientInstance;

    private static ZoneStorage getClientInstance() {
        if (clientInstance == null) {
            clientInstance = new ZoneStorage();
        }
        return clientInstance;
    }
}
