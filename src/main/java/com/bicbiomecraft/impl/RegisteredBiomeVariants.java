package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.TerrainProfile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The existing registration expansion shared by resource generators, not a new biome registry. */
public final class RegisteredBiomeVariants {
    private RegisteredBiomeVariants() {}

    public record Variant(String id, BiomeDefinition definition, TerrainProfile profile) {
        public String path() { return id.substring(id.indexOf(':') + 1); }
    }

    public static List<Variant> all() {
        List<Variant> variants = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (BiomeDefinition def : BiomeDefinitions.REGISTERED_ARCHETYPES) {
            add(variants, ids, def, def.type().baseProfile());
            if (def.type().hillsProfile() != null && hasHillsProfile(def)) {
                add(variants, ids, def, def.type().hillsProfile());
            }
        }
        return List.copyOf(variants);
    }

    private static void add(List<Variant> variants, Set<String> ids, BiomeDefinition def, TerrainProfile profile) {
        if (!def.id().startsWith("bicbiome:")) throw new IllegalArgumentException("Unexpected biome ID: " + def.id());
        String id = "bicbiomecraft:" + def.id().substring("bicbiome:".length()) + "_" + profile.id();
        if (!ids.add(id)) throw new IllegalArgumentException("Duplicate biome ID: " + id);
        variants.add(new Variant(id, def, profile));
    }

    private static boolean hasHillsProfile(BiomeDefinition def) {
        if (def.terrainProfileIds() == null) return false;
        for (String profile : def.terrainProfileIds()) {
            if ("hills".equals(profile)) return true;
        }
        return false;
    }
}
