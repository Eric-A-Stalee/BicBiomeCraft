package com.bicbiomecraft.api;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.TreeDefinition;

/**
 * Creates and registers blocks from definitions.
 *
 * @param <T> the version-specific block type
 */
public interface IBlockFactory<T> {
    T createOreBlock(MaterialDefinition material);
    T createLogBlock(TreeDefinition tree);
    T createLeafBlock(TreeDefinition tree);
    T createSaplingBlock(TreeDefinition tree);
    T createGrassBlock(String id, int color);
    void registerAll();
}
