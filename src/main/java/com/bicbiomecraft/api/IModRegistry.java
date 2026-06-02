package com.bicbiomecraft.api;

/**
 * Central registration coordinator. Orchestrates all factories to register
 * the complete mod content from data definitions.
 *
 * Each MC version provides an implementation that calls the version-specific
 * factories in the correct lifecycle order.
 */
public interface IModRegistry {
    void registerBlocks();
    void registerItems();
    void registerBiomes();
    void registerEntities();
    void registerRecipes();
    void registerAll();
}
