package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.TerrainProfile;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers one biome per BiomeType archetype using the SURFACE terrain profile.
 *
 * This gives ~17 biome IDs total (one per behavioral archetype), starting at ID 40.
 * Color variation is handled at render time via ChromaticColorProvider in
 * ParameterizedBiome.getBiomeGrassColor() / getBiomeFoliageColor(), NOT via
 * separate biome registrations per color.
 *
 * Terrain variation within each biome is achieved via noise-based height
 * modification in the world generator, not via separate height-tier registrations.
 *
 * Replaces the previous system that registered 54 definitions x multiple terrain
 * profiles = 200+ biome IDs.
 */
public class ModBiomes {

    /** First dynamic biome ID.  Must not overlap vanilla (0-38). */
    public static final int FIRST_BIOME_ID = 40;

    private static final List<BiomeGenBase>    ALL_BIOMES = new ArrayList<BiomeGenBase>();
    private static final Map<String, BiomeGenBase> REGISTRY = new HashMap<String, BiomeGenBase>();

    private static int nextId = FIRST_BIOME_ID;

    // -------------------------------------------------------------------------
    // Representative definitions — one per BiomeType archetype
    // -------------------------------------------------------------------------

    /**
     * For each BiomeType, we select a single representative BiomeDefinition that
     * best captures the archetype's gameplay behavior. Color variants are handled
     * by the chromatic color system at render time.
     */
    private static final BiomeDefinition[] ARCHETYPE_DEFINITIONS = {
        BiomeDefinitions.TUNG_BASE,          // GRASSLAND
        BiomeDefinitions.TUNG_JUNGLE,        // JUNGLE
        BiomeDefinitions.TUNG_MEGA_JUNGLE,   // MEGA_JUNGLE
        BiomeDefinitions.TUNG_SFOREST,       // FOREST
        BiomeDefinitions.TUNG_GSWAMP,        // SWAMP
        BiomeDefinitions.TUNG_GHILLS,        // HILLS
        BiomeDefinitions.TUNG_TMOUNTAIN,     // MOUNTAIN
        BiomeDefinitions.TUNG_PILLAR,        // GEOMETRIC_PILLAR
        BiomeDefinitions.TUNG_TRIANGLE,      // GEOMETRIC_TRIANGLE
        BiomeDefinitions.TUNG_DEATH,         // DEATH
        BiomeDefinitions.TUNG_FISLAND,       // ISLAND
        BiomeDefinitions.TUNG_MEADOW,        // MEADOW
        BiomeDefinitions.TUNG_SAVANNA,       // SAVANNA
        BiomeDefinitions.TUNG_WLAND,         // WASTELAND
        BiomeDefinitions.TUNG_GLACIER,       // GLACIER
        BiomeDefinitions.TUNG_RAINFOREST,    // RAINFOREST
        BiomeDefinitions.SALL_TREES,         // ALL_TREES
        BiomeDefinitions.SWINTER,            // WINTER
    };

    // -------------------------------------------------------------------------

    public static void registerAll() {
        for (BiomeDefinition def : ARCHETYPE_DEFINITIONS) {
            if (nextId >= 256) {
                System.err.println("[BicBiomeCraft] Biome ID limit reached (256). Skipping: "
                    + def.id());
                continue;
            }

            // All archetypes use the SURFACE terrain profile only.
            // Terrain variation within the biome is handled by noise in world gen.
            ParameterizedBiome biome = new ParameterizedBiome(nextId++, def, TerrainProfile.SURFACE);
            ALL_BIOMES.add(biome);

            // Register with BiomeManager for world generation.
            // Map BiomeType to an appropriate BiomeManager.BiomeType category.
            BiomeManager.BiomeType managerType = mapToManagerType(def.type());
            BiomeManager.addBiome(managerType, new BiomeManager.BiomeEntry(biome, 10));

            // Key by definition id for lookup.
            REGISTRY.put(def.id(), biome);
        }

        System.out.println("[BicBiomeCraft] Registered " + ALL_BIOMES.size()
            + " biomes (IDs " + FIRST_BIOME_ID + "-" + (nextId - 1) + ")");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Map our BiomeType archetypes to Forge's BiomeManager.BiomeType categories
     * for world generation placement.
     */
    private static BiomeManager.BiomeType mapToManagerType(BiomeType type) {
        switch (type) {
            case JUNGLE:
            case MEGA_JUNGLE:
            case RAINFOREST:
                return BiomeManager.BiomeType.WARM;
            case GLACIER:
            case WINTER:
                return BiomeManager.BiomeType.ICY;
            case SAVANNA:
            case WASTELAND:
            case DEATH:
                return BiomeManager.BiomeType.DESERT;
            default:
                return BiomeManager.BiomeType.COOL;
        }
    }

    // -------------------------------------------------------------------------
    // Public accessors
    // -------------------------------------------------------------------------

    /** All registered biome instances, in registration order. */
    public static List<BiomeGenBase> getAllBiomes() {
        return ALL_BIOMES;
    }

    /**
     * Look up a specific registered biome by definition id.
     * Returns {@code null} if the definition was not registered.
     */
    public static BiomeGenBase get(String defId) {
        return REGISTRY.get(defId);
    }

    /**
     * Legacy lookup — ignores profileId since we only use SURFACE now.
     */
    public static BiomeGenBase get(String defId, String profileId) {
        return REGISTRY.get(defId);
    }

    /** The biome ID that will be assigned to the next registered biome. */
    public static int getNextId() {
        return nextId;
    }
}
