package com.bicbiomecraft.data;

/**
 * A weighted entry pairing a vanilla tree type name with a selection probability.
 * Used by BiomeType.treeTypeWeights to control tree shape diversity per archetype.
 *
 * The type string corresponds to vanilla tree families: "oak", "birch", "acacia", "spruce".
 * Weights within a BiomeType's array should sum to 1.0.
 */
public final class TreeTypeWeight {
    private final String type;
    private final double weight;

    public TreeTypeWeight(String type, double weight) {
        this.type = type;
        this.weight = weight;
    }

    /** Tree type name: "oak", "birch", "acacia", "spruce". */
    public String type() { return type; }

    /** Selection weight, 0.0-1.0. Weights in the array sum to 1.0. */
    public double weight() { return weight; }
}
