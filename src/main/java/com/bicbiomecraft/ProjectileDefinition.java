package com.bicbiomecraft.data;

public final class ProjectileDefinition {
    private final String id;
    private final String displayName;
    private final String[] consolidatedFrom;
    private final float baseDamage;
    private final ProjectileEffect onHitEffect;
    private final float effectSize;
    private final String particleType;
    private final boolean destroysTarget;
    private final String summonEntityId;

    public ProjectileDefinition(String id, String displayName, String[] consolidatedFrom, float baseDamage, ProjectileEffect onHitEffect, float effectSize, String particleType, boolean destroysTarget, String summonEntityId) {
        this.id = id;
        this.displayName = displayName;
        this.consolidatedFrom = consolidatedFrom;
        this.baseDamage = baseDamage;
        this.onHitEffect = onHitEffect;
        this.effectSize = effectSize;
        this.particleType = particleType;
        this.destroysTarget = destroysTarget;
        this.summonEntityId = summonEntityId;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public String[] consolidatedFrom() { return consolidatedFrom; }
    public float baseDamage() { return baseDamage; }
    public ProjectileEffect onHitEffect() { return onHitEffect; }
    public float effectSize() { return effectSize; }
    public String particleType() { return particleType; }
    public boolean destroysTarget() { return destroysTarget; }
    public String summonEntityId() { return summonEntityId; }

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
