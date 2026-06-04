package com.bicbiomecraft.data;

/**
 * A weighted zone entry for probability-based zone selection.
 * Used by BiomeType to define per-archetype zone distribution tables.
 */
public final class ZoneWeight {
    private final ZoneType zone;
    private final double weight;

    public ZoneWeight(ZoneType zone, double weight) {
        this.zone = zone;
        this.weight = weight;
    }

    public ZoneType zone() { return zone; }
    public double weight() { return weight; }
}
