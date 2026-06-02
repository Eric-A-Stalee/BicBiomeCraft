package com.bicbiomecraft.api;

import com.bicbiomecraft.data.EntityDefinition;
import com.bicbiomecraft.data.TurretDefinition;
import com.bicbiomecraft.data.ProjectileDefinition;

/**
 * Creates and registers entities from definitions.
 *
 * @param <T> the version-specific entity type
 */
public interface IEntityFactory<T> {
    T createMob(EntityDefinition definition);
    T createTurret(TurretDefinition definition);
    T createProjectile(ProjectileDefinition definition);
    void registerAll();
}
