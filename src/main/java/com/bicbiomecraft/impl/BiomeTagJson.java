package com.bicbiomecraft.impl;

import java.util.Collection;
import java.util.TreeSet;

/** Additive NeoForge biome tags; removals only express this mod's explicit suitability policy. */
final class BiomeTagJson {
    private BiomeTagJson() {}

    static String path(String id) {
        if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) throw new IllegalArgumentException("Invalid tag ID: " + id);
        int colon = id.indexOf(':');
        return "data/" + id.substring(0, colon) + "/tags/worldgen/biome/" + id.substring(colon + 1) + ".json";
    }

    static String encode(Collection<String> values, Collection<String> removals) {
        StringBuilder json = new StringBuilder("{\n  \"replace\": false,\n  \"values\": ");
        append(json, values);
        if (!removals.isEmpty()) {
            json.append(",\n  \"remove\": ");
            append(json, removals);
        }
        return json.append("\n}\n").toString();
    }

    private static void append(StringBuilder json, Collection<String> values) {
        json.append('[');
        boolean first = true;
        for (String value : new TreeSet<>(values)) {
            if (!value.matches("bicbiomecraft:[a-z0-9_./-]+")) {
                throw new IllegalArgumentException("Not a BBC biome ID: " + value);
            }
            if (!first) json.append(',');
            json.append("\n    \"").append(value).append('"');
            first = false;
        }
        if (!first) json.append("\n  ");
        json.append(']');
    }
}
