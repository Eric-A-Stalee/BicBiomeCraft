package com.bicbiomecraft.data;

/**
 * Consolidated from the M/MM/MS/D/MD/MSD prefix system in xz.java (V7.0 BiomeGenBase).
 * Each prefix registered the same biome class at a different height tier.
 */
public final class TerrainProfile {
    private final String id;
    private final float baseHeight;
    private final float heightVariation;
    private final String displaySuffix;

    public TerrainProfile(String id, float baseHeight, float heightVariation, String displaySuffix) {
        this.id = id;
        this.baseHeight = baseHeight;
        this.heightVariation = heightVariation;
        this.displaySuffix = displaySuffix;
    }

    public String id() { return id; }
    public float baseHeight() { return baseHeight; }
    public float heightVariation() { return heightVariation; }
    public String displaySuffix() { return displaySuffix; }

    public static final TerrainProfile SURFACE = new TerrainProfile("surface", 0.1f, 0.3f, "");
    public static final TerrainProfile HILLS = new TerrainProfile("hills", 0.2f, 1.7f, "Hills");
    public static final TerrainProfile SHALLOW = new TerrainProfile("shallow", 0.1f, 0.8f, "Shallow");
    public static final TerrainProfile ELEVATED = new TerrainProfile("elevated", 6.0f, 7.0f, "Elevated");
    public static final TerrainProfile DEEP = new TerrainProfile("deep", 0.1f, 4.0f, "Deep");
    public static final TerrainProfile ROLLING = new TerrainProfile("rolling", 0.1f, 1.7f, "Rolling");
    public static final TerrainProfile GENTLE = new TerrainProfile("gentle", 0.1f, 0.5f, "Gentle");

    public static final TerrainProfile[] ALL = {SURFACE, HILLS, SHALLOW, ELEVATED, DEEP, ROLLING, GENTLE};
}
