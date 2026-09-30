package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.StructureAffinity;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Vanilla structure suitability, independent of broad biome identity tags. */
public final class StructureTagGenerator {
    private StructureTagGenerator() {}

    public static Map<String, String> generateEntries() {
        Map<String, String> entries = new LinkedHashMap<>();
        List<RegisteredBiomeVariants.Variant> variants = RegisteredBiomeVariants.all();
        for (StructureAffinity affinity : StructureAffinity.values()) {
            List<String> values = new ArrayList<>();
            List<String> removals = new ArrayList<>();
            for (RegisteredBiomeVariants.Variant variant : variants) {
                if (variant.definition().type().structureAffinities().contains(affinity)) {
                    values.add(variant.id());
                } else {
                    // Broad forest/hill/mountain tags can otherwise re-add an excluded BBC biome.
                    removals.add(variant.id());
                }
            }
            entries.put(BiomeTagJson.path("minecraft:has_structure/" + affinity.tagFilename()),
                BiomeTagJson.encode(values, removals));
        }
        return entries;
    }

    public static int generate(Path resourceRoot) throws IOException {
        Map<String, String> entries = generateEntries();
        for (Map.Entry<String, String> entry : entries.entrySet()) {
            Path target = resourceRoot.resolve(entry.getKey());
            Files.createDirectories(target.getParent());
            Files.writeString(target, entry.getValue());
        }
        return entries.size();
    }

    public static void main(String[] args) throws IOException {
        Path resourceRoot = Paths.get(args.length > 0 ? args[0] : "src/main/resources");
        System.out.println("[StructureTagGenerator] Wrote " + generate(resourceRoot) + " structure tags under " + resourceRoot);
    }
}
