package com.bicbiomecraft.data;

public record ProjectileDefinition(
    String id,
    String displayName,
    String[] consolidatedFrom,
    float baseDamage,
    ProjectileEffect onHitEffect,
    float effectSize,
    String particleType,
    boolean destroysTarget,
    String summonEntityId
) {
    public enum ProjectileEffect {
        NONE,
        EXPLOSION,
        CUSTOM_EXPLOSION,
        FIRE,
        PLACE_BLOCK,
        TELEPORT,
        DESTROY_AND_REPLACE,
        SUMMON_ENTITY
    }
}
