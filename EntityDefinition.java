package com.bicbiomecraft.data;

public record EntityDefinition(
    String id,
    String displayName,
    String[] consolidatedFrom,
    EntityCategory category,
    int maxHealth,
    int attackDamage,
    float movementSpeed,
    String texturePath,
    String[] dropItems,
    String[] rareDropItems,
    String heldItem,
    boolean preventsDespawn,
    boolean canFly,
    String ambientSound,
    String hurtSound,
    String deathSound
) {
    public enum EntityCategory {
        HOSTILE, PASSIVE, FRIENDLY, BOSS, MECHANICAL
    }
}
