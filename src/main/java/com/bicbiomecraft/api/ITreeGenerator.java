package com.bicbiomecraft.api;

import com.bicbiomecraft.data.TreeDefinition;

/**
 * Generates trees in the world from definitions.
 * The actual generation algorithm is version-specific, but the tree parameters come from data.
 *
 * @param <W> the version-specific world type
 * @param <B> the version-specific block type
 */
public interface ITreeGenerator<W, B> {
    boolean generate(W world, java.util.Random rand, int x, int y, int z, TreeDefinition definition);
}
