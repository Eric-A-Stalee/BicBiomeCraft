package com.bicbiomecraft.api;

/**
 * Provides grass/foliage colors for biomes. Fixed schemes return a constant;
 * dynamic schemes (CHROMATIC) derive color from world position using noise.
 */
public interface IColorProvider {
    int getGrassColor(long worldSeed, int x, int z);
    int getFoliageColor(long worldSeed, int x, int z);
    boolean isDynamic();
}
