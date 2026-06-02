package com.bicbiomecraft.data;

public record TurretDefinition(
    String id,
    String displayName,
    String[] consolidatedFrom,
    TurretType type,
    int tier,
    int health,
    int fireRateTicks,
    String projectileId,
    float targetRange,
    String texturePath
) {
    public enum TurretType {
        NORMAL, EXPLOSIVE, FIRE, GLASS
    }
}
