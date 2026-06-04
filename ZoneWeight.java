package com.bicbiomecraft.data;

/**
 * A weighted zone entry for probability-based zone selection.
 * Used by BiomeType to define per-archetype zone distribution tables.
 */
public final class ZoneWeight {
    final ZoneType zone;
    final double weight;

    public ZoneWeight(ZoneType zone, double weight) {
        this.zone = zone;
        this.weight = weight;
    }

    public ZoneType zone() { return zone; }
    public double weight() { return weight; }
}
