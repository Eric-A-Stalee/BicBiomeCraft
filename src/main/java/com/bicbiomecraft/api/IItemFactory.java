package com.bicbiomecraft.api;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.StaffDefinition;

/**
 * Creates and registers items from definitions.
 *
 * @param <T> the version-specific item type
 */
public interface IItemFactory<T> {
    T createSword(MaterialDefinition material);
    T createPickaxe(MaterialDefinition material);
    T createAxe(MaterialDefinition material);
    T createSpade(MaterialDefinition material);
    T createHoe(MaterialDefinition material);
    T createHelmet(MaterialDefinition material);
    T createChestplate(MaterialDefinition material);
    T createLeggings(MaterialDefinition material);
    T createBoots(MaterialDefinition material);
    T createIngot(MaterialDefinition material);
    T createStaff(StaffDefinition staff);
    void registerAll();
}
