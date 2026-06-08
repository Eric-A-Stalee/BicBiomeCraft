package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.StructureAffinity;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Generates vanilla structure tag JSON files from BiomeType.structureAffinities().
 *
 * Each BiomeType declares which structures can spawn in its biomes. This generator
 * iterates all registered archetype definitions, collects biome registry names
 * (surface + hills variants), groups them by StructureAffinity, and writes the
 * corresponding JSON tag files to data/minecraft/tags/worldgen/biome/has_structure/.
 *
 * Run via: java -cp <classpath> com.bicbiomecraft.impl.StructureTagGenerator [outputDir]
 * Default outputDir: src/main/resources
 */
public final class StructureTagGenerator {

    private static final String TAG_DIR = "data/minecraft/tags/worldgen/biome/has_structure";
    private static final String MOD_ID = "bicbiomecraft";

    private StructureTagGenerator() {}

    /**
     * Generates structure tag JSON files from BiomeType structure affinity data.
     *
     * @param resourceRoot the root resources directory (e.g. src/main/resources)
     * @return number of tag files written
     */
    public static int generate(Path resourceRoot) throws IOException {
        // Collect: for each StructureAffinity, which biome registry names belong to it
        Map<StructureAffinity, List<String>> tagToEntries = new EnumMap<>(StructureAffinity.class);
        for (StructureAffinity sa : StructureAffinity.values()) {
            tagToEntries.put(sa, new ArrayList<>());
        }

        for (BiomeDefinition def : BiomeDefinitions.REGISTERED_ARCHETYPES) {
            BiomeType type = def.type();
            String baseName = def.id().replace("bicbiome:", "");

            // Base variant: registry name = <baseName>_<baseProfile.id()>
            // e.g. "tung_base_surface", "tung_fisland_island"
            String baseRegName = MOD_ID + ":" + baseName + "_" + type.baseProfile().id();
            for (StructureAffinity sa : type.structureAffinities()) {
                tagToEntries.get(sa).add(baseRegName);
            }

            // Hills variant: registry name = <baseName>_<hillsProfile.id()>
            // e.g. "tung_base_hills_moderate", "tung_gswamp_hills_gentle"
            if (type.hillsProfile() != null && hasHillsProfile(def)) {
                String hillsRegName = MOD_ID + ":" + baseName + "_" + type.hillsProfile().id();
                for (StructureAffinity sa : type.structureAffinities()) {
                    tagToEntries.get(sa).add(hillsRegName);
                }
            }
        }

        // Write JSON files
        Path tagDir = resourceRoot.resolve(TAG_DIR);
        Files.createDirectories(tagDir);

        int filesWritten = 0;
        for (Map.Entry<StructureAffinity, List<String>> entry : tagToEntries.entrySet()) {
            List<String> biomes = entry.getValue();
            if (biomes.isEmpty()) continue;

            String filename = entry.getKey().tagFilename() + ".json";
            Path tagFile = tagDir.resolve(filename);

            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  \"replace\": false,\n");
            sb.append("  \"values\": [\n");
            for (int i = 0; i < biomes.size(); i++) {
                sb.append("    \"").append(biomes.get(i)).append("\"");
                if (i < biomes.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("  ]\n");
            sb.append("}\n");

            Files.writeString(tagFile, sb.toString());
            filesWritten++;
        }

        return filesWritten;
    }

    private static boolean hasHillsProfile(BiomeDefinition def) {
        String[] profiles = def.terrainProfileIds();
        if (profiles == null) return false;
        for (String p : profiles) {
            if ("hills".equals(p)) return true;
        }
        return false;
    }

    public static void main(String[] args) throws IOException {
        String resourceDir = args.length > 0 ? args[0] : "src/main/resources";
        Path resourceRoot = Paths.get(resourceDir);
        int count = generate(resourceRoot);
        System.out.println("[StructureTagGenerator] Wrote " + count + " structure tag files to "
            + resourceRoot.resolve(TAG_DIR));
    }
}
