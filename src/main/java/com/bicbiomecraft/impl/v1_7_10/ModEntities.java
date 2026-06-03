package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.EntityDefinitions;
import com.bicbiomecraft.data.TurretDefinitions;
import cpw.mods.fml.common.registry.EntityRegistry;

/**
 * Registers all mod entities driven by data definitions.
 *
 * Consolidated from: 44 individual Entity* classes in the original
 * PoisenFox-1.7.10 source (mobs, turrets, projectiles).
 *
 * Entity IDs must be unique per mod instance.  They are allocated sequentially
 * from {@link #FIRST_ENTITY_ID} so the order of EntityDefinitions.ALL and
 * TurretDefinitions.ALL is stable.
 *
 * TODO: implement ParameterizedMobEntity and ParameterizedTurretEntity stubs,
 *       then uncomment the registration loops below.
 */
public class ModEntities {

    /** First entity network ID assigned by this mod. */
    public static final int FIRST_ENTITY_ID = 0;

    private static int nextEntityId = FIRST_ENTITY_ID;

    // -------------------------------------------------------------------------

    public static void registerAll() {
        // TODO: Register mob entities from EntityDefinitions
        //   for (EntityDefinition def : EntityDefinitions.ALL) {
        //       EntityRegistry.registerModEntity(
        //               ParameterizedMobEntity.class,
        //               def.id(), nextEntityId++,
        //               BicBiomeCraft.instance, 64, 3, true);
        //   }

        // TODO: Register turret entities from TurretDefinitions
        //   for (TurretDefinition def : TurretDefinitions.ALL) {
        //       EntityRegistry.registerModEntity(
        //               ParameterizedTurretEntity.class,
        //               def.id(), nextEntityId++,
        //               BicBiomeCraft.instance, 64, 3, true);
        //   }

        // TODO: Register projectile entities from ProjectileDefinitions
    }
}
