package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.TerrainProfile;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers all mod biomes by expanding BiomeDefinitions × TerrainProfiles.
 *
 * Consolidated from: 54 BiomeGen* classes (BiomeGenTYellowJungle,
 * BiomeGenTYellowHills, etc.) registered at 165 discrete biome IDs in V7.0.
 *
 * The original mod used a naming prefix scheme to encode terrain height:
 *   (no prefix) = surface   M = hills    MS = shallow   D = elevated
 *   MD = deep    MSD = rolling   (others) = gentle
 * That scheme is replaced here by explicit TerrainProfile instances so the
 * logic lives in data rather than class names.
 *
 * Biome IDs start at {@link #FIRST_BIOME_ID} (40) to avoid colliding with
 * vanilla (0-38) and a small safety margin.  Production use should load the
 * start ID from the mod config instead of hard-coding it.
 *
 * ParameterizedBiome is a stub BiomeGenBase subclass that will be filled out
 * in a subsequent commit.
 */
public class ModBiomes {

    /** First dynamic biome ID.  Must not overlap vanilla (0-38). */
    public static final int FIRST_BIOME_ID = 40;

    private static final List<BiomeGenBase>    ALL_BIOMES = new ArrayList<BiomeGenBase>();
    private static final Map<String, BiomeGenBase> REGISTRY = new HashMap<String, BiomeGenBase>();

    private static int nextId = FIRST_BIOME_ID;

    // -------------------------------------------------------------------------

    public static void registerAll() {
        // Build a lookup table for the static TerrainProfile instances so we
        // can resolve profile IDs stored in BiomeDefinition at runtime.
        Map<String, TerrainProfile> profileById = buildProfileMap();

        for (BiomeDefinition def : BiomeDefinitions.ALL) {
            for (String profileId : def.terrainProfileIds()) {
                TerrainProfile profile = profileById.get(profileId);
                if (profile == null) {
                    // Unknown profile id — skip rather than crash so that a
                    // partially-populated definitions file still loads.
                    continue;
                }

                if (nextId >= 256) {
                    System.err.println("[BicBiomeCraft] Biome ID limit reached (256). Skipping: "
                        + def.id() + " " + profileId);
                    continue;
                }

                ParameterizedBiome biome = new ParameterizedBiome(nextId++, def, profile);
                ALL_BIOMES.add(biome);

                // Register with BiomeManager so the biome appears in world gen.
                // Weight 10 is a neutral default; per-biome weights can be
                // driven from BiomeDefinition once that field is added.
                BiomeManager.addBiome(
                        BiomeManager.BiomeType.COOL,
                        new BiomeManager.BiomeEntry(biome, 10));

                // Key by "defId|profileId" for unambiguous lookup.
                REGISTRY.put(def.id() + "|" + profileId, biome);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Build an id → TerrainProfile map from the static ALL array. */
    private static Map<String, TerrainProfile> buildProfileMap() {
        Map<String, TerrainProfile> map = new HashMap<String, TerrainProfile>();
        for (TerrainProfile p : TerrainProfile.ALL) {
            map.put(p.id(), p);
        }
        return map;
    }

    // -------------------------------------------------------------------------
    // Public accessors
    // -------------------------------------------------------------------------

    /** All registered biome instances, in registration order. */
    public static List<BiomeGenBase> getAllBiomes() {
        return ALL_BIOMES;
    }

    /**
     * Look up a specific registered biome by definition id and profile id.
     * Returns {@code null} if the combination was never registered.
     */
    public static BiomeGenBase get(String defId, String profileId) {
        return REGISTRY.get(defId + "|" + profileId);
    }

    /** The biome ID that will be assigned to the next registered biome. */
    public static int getNextId() {
        return nextId;
    }
}
