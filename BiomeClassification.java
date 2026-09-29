package com.bicbiomecraft.data;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** Immutable semantic traits; version-specific tag names belong to the implementation layer. */
public final class BiomeClassification {
    private final Set<BiomeTrait> traits;

    private BiomeClassification(EnumSet<BiomeTrait> traits) {
        this.traits = Collections.unmodifiableSet(traits.clone());
    }

    public static BiomeClassification of(BiomeTrait... traits) {
        EnumSet<BiomeTrait> copy = EnumSet.noneOf(BiomeTrait.class);
        Collections.addAll(copy, traits);
        return new BiomeClassification(copy);
    }

    public Set<BiomeTrait> traits() { return traits; }
    public boolean has(BiomeTrait trait) { return traits.contains(trait); }

    public BiomeClassification with(BiomeTrait... additions) {
        EnumSet<BiomeTrait> copy = EnumSet.noneOf(BiomeTrait.class);
        copy.addAll(traits);
        Collections.addAll(copy, additions);
        return new BiomeClassification(copy);
    }

    /** Climate uses actual definition temperature, never multi-noise placement ranges. */
    public BiomeClassification atTemperature(float temperature) {
        if (!Float.isFinite(temperature)) throw new IllegalArgumentException("Non-finite biome temperature");
        EnumSet<BiomeTrait> copy = EnumSet.noneOf(BiomeTrait.class);
        copy.addAll(traits);
        copy.remove(BiomeTrait.HOT);
        copy.remove(BiomeTrait.TEMPERATE);
        copy.remove(BiomeTrait.COLD);
        copy.add(temperature > 0.8f ? BiomeTrait.HOT
            : temperature < 0.5f ? BiomeTrait.COLD : BiomeTrait.TEMPERATE);
        return new BiomeClassification(copy);
    }

    /** Profile relief does not automatically grant a mountain or Extreme Hills family. */
    public BiomeClassification forTerrain(TerrainProfile profile) {
        if (profile == null) throw new IllegalArgumentException("Missing terrain profile");
        String id = profile.id();
        if ("island".equals(id)) return with(BiomeTrait.ISLAND);
        if ("hills_gentle".equals(id) || "gentle".equals(id)) return with(BiomeTrait.GENTLE_RELIEF);
        if ("hills_jungle".equals(id)) return with(BiomeTrait.JUNGLE_HILLS);
        if ("hills_dramatic".equals(id) || "elevated".equals(id) || "deep".equals(id)) {
            return with(BiomeTrait.DRAMATIC_RELIEF);
        }
        if ("hills_moderate".equals(id) || "hills".equals(id) || "rolling".equals(id)
                || "shallow".equals(id)) return with(BiomeTrait.ROLLING);
        if ("surface".equals(id)) return with(BiomeTrait.SURFACE);
        throw new IllegalArgumentException("Unclassified terrain profile: " + id);
    }
}
