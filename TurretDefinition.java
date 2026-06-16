package com.bicbiomecraft.data;

public final class TurretDefinition {
    private final String id;
    private final String displayName;
    private final String[] consolidatedFrom;
    private final TurretType type;
    private final int tier;
    private final int health;
    private final int fireRateTicks;
    private final String projectileId;
    private final float targetRange;
    private final String texturePath;

    public TurretDefinition(String id, String displayName, String[] consolidatedFrom, TurretType type, int tier, int health, int fireRateTicks, String projectileId, float targetRange, String texturePath) {
        this.id = id;
        this.displayName = displayName;
        this.consolidatedFrom = consolidatedFrom;
        this.type = type;
        this.tier = tier;
        this.health = health;
        this.fireRateTicks = fireRateTicks;
        this.projectileId = projectileId;
        this.targetRange = targetRange;
        this.texturePath = texturePath;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public String[] consolidatedFrom() { return consolidatedFrom; }
    public TurretType type() { return type; }
    public int tier() { return tier; }
    public int health() { return health; }
    public int fireRateTicks() { return fireRateTicks; }
    public String projectileId() { return projectileId; }
    public float targetRange() { return targetRange; }
    public String texturePath() { return texturePath; }

    public enum TurretType {
        NORMAL, EXPLOSIVE, FIRE, GLASS
    }
}
