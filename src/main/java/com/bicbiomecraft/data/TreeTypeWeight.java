package com.bicbiomecraft.data;

/**
 * Weighted tree type selection per zone type.
 *
 * Each zone has a default tree family (e.g., NETHER zones use nether trees).
 * This class provides weighted random selection when multiple tree types
 * should appear in a zone (e.g., ALL_TREES biome mixes all families).
 *
 * Used by ParameterizedBiome.getTreeDefinitionForPosition() to select
 * zone-appropriate trees with weighted randomness.
 */
public final class TreeTypeWeight {

    private final String treeFamily;
    private final int weight;

    public TreeTypeWeight(String treeFamily, int weight) {
        this.treeFamily = treeFamily;
        this.weight = weight;
    }

    public String treeFamily() { return treeFamily; }
    public int weight() { return weight; }

    /**
     * Selects a tree family from a weighted list using the given random value.
     *
     * @param weights array of tree type weights
     * @param roll random value in [0, totalWeight)
     * @return the selected tree family string, or "tung" if weights is empty
     */
    public static String selectWeighted(TreeTypeWeight[] weights, int roll) {
        if (weights == null || weights.length == 0) return "tung";
        int cumulative = 0;
        for (TreeTypeWeight w : weights) {
            cumulative += w.weight;
            if (roll < cumulative) {
                return w.treeFamily;
            }
        }
        return weights[weights.length - 1].treeFamily;
    }

    /**
     * Computes total weight for use with Random.nextInt().
     */
    public static int totalWeight(TreeTypeWeight[] weights) {
        if (weights == null || weights.length == 0) return 1;
        int total = 0;
        for (TreeTypeWeight w : weights) {
            total += w.weight;
        }
        return Math.max(1, total);
    }

    // =========================================================================
    // Standard weight tables
    // =========================================================================

    /** All tree families equally weighted -- used by ALL_TREES biome. */
    public static final TreeTypeWeight[] ALL_FAMILIES = {
        new TreeTypeWeight("tung", 3),
        new TreeTypeWeight("nether", 2),
        new TreeTypeWeight("glass", 2),
        new TreeTypeWeight("purple", 2),
        new TreeTypeWeight("white", 2),
        new TreeTypeWeight("yellow", 2),
        new TreeTypeWeight("blue", 1),
        new TreeTypeWeight("green", 1),
        new TreeTypeWeight("orange", 1),
        new TreeTypeWeight("red", 1)
    };
}
