package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.biome.BiomeGenBase;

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
 * This is the core of the flood-fill zone coherence system. When a chunk containing
 * a ParameterizedBiome is first generated, the zone is determined via Voronoi
 * (as an initial seed/suggestion), then flood-filled to all connected chunks of
 * the same biome type. This guarantees that every contiguous region of a biome
 * (e.g., "Tung Jungle") gets exactly ONE zone, regardless of Voronoi cell boundaries.
 *
 * Data is saved to the world's per-world storage via NBT, so zone assignments
 * persist across sessions.
 */
public class ZoneStorage extends WorldSavedData {

    private static final String DATA_NAME = "bicbiomecraft_zones";

    /** Enable with -Dbicbiome.debug.floodfill=true to log flood-fill timing. */
    private static final boolean DEBUG_FLOODFILL =
            Boolean.getBoolean("bicbiome.debug.floodfill");

    /** Map of packed chunk coordinates to ZoneType. Thread-safe for concurrent
     *  access from server (terrain gen) and client (render) threads. */
    private final Map<Long, ZoneType> chunkZones = new ConcurrentHashMap<Long, ZoneType>();

    /**
     * Maximum radius (in chunks) for flood-fill expansion from the seed chunk.
     * 32 chunks = 512 blocks, plenty for any biome region.
     */
    private static final int MAX_RADIUS = 32;

    /** ZoneType values cached for ordinal lookup during legacy NBT deserialization. */
    private static final ZoneType[] ZONE_VALUES = ZoneType.values();

    /** Name→ZoneType lookup for name-based NBT deserialization. */
    private static final Map<String, ZoneType> ZONE_BY_NAME = new HashMap<String, ZoneType>();
    static {
        for (ZoneType z : ZONE_VALUES) {
            ZONE_BY_NAME.put(z.name(), z);
        }
    }

    // =========================================================================
    // Constructors (WorldSavedData requires a String constructor)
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

    /**
     * Packs two int chunk coordinates into a single long key.
     * chunkX goes in the upper 32 bits, chunkZ in the lower 32 bits.
     */
    private static long key(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    /** Extracts the chunkX from a packed key. */
    private static int keyX(long key) {
        return (int) (key >> 32);
    }

    /** Extracts the chunkZ from a packed key. */
    private static int keyZ(long key) {
        return (int) (key & 0xFFFFFFFFL);
    }

    // =========================================================================
    // Zone lookup and assignment
    // =========================================================================

    /**
     * Returns the stored zone for a chunk, or null if not yet assigned.
     */
    public ZoneType getZone(int chunkX, int chunkZ) {
        return chunkZones.get(key(chunkX, chunkZ));
    }

    /**
     * Stores a zone assignment for a chunk and marks the data dirty for save.
     */
    public void setZone(int chunkX, int chunkZ, ZoneType zone) {
        chunkZones.put(key(chunkX, chunkZ), zone);
        markDirty();
    }

    // =========================================================================
    // Public API: get-or-assign with flood-fill
    // =========================================================================

    /**
     * Returns the zone for a chunk, assigning it via flood-fill if not yet stored.
     *
     * Algorithm:
     * 1. If already stored, return immediately.
     * 2. Use Voronoi as the initial zone suggestion for the seed chunk.
     * 3. BFS outward from the seed chunk, assigning the same zone to all connected
     *    chunks that have the same biome type (ParameterizedBiome with matching archetype).
     * 4. Stop at chunks with different biome types, non-ParameterizedBiome chunks,
     *    or when MAX_RADIUS is exceeded.
     *
     * @param world     the world (provides biome map and seed)
     * @param chunkX    chunk X coordinate
     * @param chunkZ    chunk Z coordinate
     * @param archetype the BiomeType of the biome at this chunk
     * @return the assigned ZoneType for this chunk
     */
    public ZoneType getOrAssignZone(World world, int chunkX, int chunkZ, BiomeType archetype) {
        // Already assigned?
        ZoneType existing = getZone(chunkX, chunkZ);
        if (existing != null) {
            return existing;
        }

        // Not yet assigned -- use Voronoi as the initial seed/suggestion
        int blockX = chunkX * 16 + 8;
        int blockZ = chunkZ * 16 + 8;
        ZoneType zone = ZoneResolver.getZone(world.getSeed(), blockX, blockZ, archetype);

        // CRITICAL: Store this chunk's zone IMMEDIATELY, before flood-fill.
        // putIfAbsent ensures first writer wins if two threads race to assign
        // the same chunk — the second thread sees the existing zone and returns it.
        ZoneType raceWinner = chunkZones.putIfAbsent(key(chunkX, chunkZ), zone);
        if (raceWinner != null) {
            return raceWinner;
        }
        markDirty();

        // Flood-fill: assign this zone to connected neighbor chunks of the same biome.
        // floodFillZone will skip any chunk that already has a stored zone (including
        // this seed chunk, which we just stored above).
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

    /**
     * BFS flood-fill that assigns a zone to all connected chunks sharing the same
     * biome archetype. Uses getBiomeGenForCoords which reads from the biome map
     * without triggering terrain generation.
     */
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

            // Check distance from start -- cap at MAX_RADIUS to prevent runaway
            if (Math.abs(cx - startX) > MAX_RADIUS || Math.abs(cz - startZ) > MAX_RADIUS) {
                continue;
            }

            // CRITICAL: Never overwrite an already-stored zone. Another chunk's
            // generation (or a re-entrant call) may have already assigned a zone
            // to this chunk. That zone was used for block placement, so overwriting
            // it would cause a zone/terrain mismatch (e.g., F3 says "White" but
            // terrain is glass blocks). Skip and do NOT propagate through — this
            // chunk belongs to a different flood-fill region.
            if (chunkZones.containsKey(current)) {
                continue;
            }

            // Check if this chunk has the same biome type
            // getBiomeGenForCoords reads from the biome map without generating terrain
            BiomeGenBase biome = world.getBiomeGenForCoords(cx * 16 + 8, cz * 16 + 8);
            if (!(biome instanceof ParameterizedBiome)) {
                continue;
            }
            ParameterizedBiome pb = (ParameterizedBiome) biome;
            if (pb.getDefinition().type() != archetype) {
                continue;
            }

            // Assign zone to this chunk — putIfAbsent closes the TOCTOU gap
            // between the containsKey check above and this write.
            chunkZones.putIfAbsent(current, zone);

            // Queue 4 cardinal neighbors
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

        // Bulk dirty -- one call after the entire fill
        markDirty();
    }

    // =========================================================================
    // NBT serialization (WorldSavedData contract)
    // =========================================================================

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        chunkZones.clear();

        if (!nbt.hasKey("chunkX")) {
            return; // fresh world, no saved data yet
        }

        int[] xs = nbt.getIntArray("chunkX");
        int[] zs = nbt.getIntArray("chunkZ");

        // Name-based format (v2): zone names stored as semicolon-delimited string
        if (nbt.hasKey("zoneNames")) {
            String[] names = nbt.getString("zoneNames").split(";", -1);
            int count = Math.min(xs.length, Math.min(zs.length, names.length));
            for (int i = 0; i < count; i++) {
                ZoneType zone = ZONE_BY_NAME.get(names[i]);
                if (zone != null) {
                    chunkZones.put(key(xs[i], zs[i]), zone);
                }
            }
        } else if (nbt.hasKey("zone")) {
            // Legacy ordinal-based format (v1): fall back for pre-existing saves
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
    public void writeToNBT(NBTTagCompound nbt) {
        // Snapshot to array first — ConcurrentHashMap can grow between size()
        // and iteration, which would cause ArrayIndexOutOfBoundsException.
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

        nbt.setIntArray("chunkX", xs);
        nbt.setIntArray("chunkZ", zs);
        nbt.setString("zoneNames", names.toString());
    }

    // =========================================================================
    // World accessor
    // =========================================================================

    /**
     * Retrieves or creates the ZoneStorage instance for the given world.
     * Uses perWorldStorage so each dimension gets its own zone map.
     */
    public static ZoneStorage get(World world) {
        ZoneStorage data = (ZoneStorage) world.perWorldStorage.loadData(ZoneStorage.class, DATA_NAME);
        if (data == null) {
            data = new ZoneStorage(DATA_NAME);
            world.perWorldStorage.setData(DATA_NAME, data);
        }
        return data;
    }
}
