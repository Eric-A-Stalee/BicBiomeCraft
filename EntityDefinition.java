package com.bicbiomecraft.data;

public final class EntityDefinition {
    private final String id;
    private final String displayName;
    private final String[] consolidatedFrom;
    private final EntityCategory category;
    private final int maxHealth;
    private final int attackDamage;
    private final float movementSpeed;
    private final String texturePath;
    private final String[] dropItems;
    private final String[] rareDropItems;
    private final String heldItem;
    private final boolean preventsDespawn;
    private final boolean canFly;
    private final String ambientSound;
    private final String hurtSound;
    private final String deathSound;

    public EntityDefinition(String id, String displayName, String[] consolidatedFrom, EntityCategory category, int maxHealth, int attackDamage, float movementSpeed, String texturePath, String[] dropItems, String[] rareDropItems, String heldItem, boolean preventsDespawn, boolean canFly, String ambientSound, String hurtSound, String deathSound) {
        this.id = id;
        this.displayName = displayName;
        this.consolidatedFrom = consolidatedFrom;
        this.category = category;
        this.maxHealth = maxHealth;
        this.attackDamage = attackDamage;
        this.movementSpeed = movementSpeed;
        this.texturePath = texturePath;
        this.dropItems = dropItems;
        this.rareDropItems = rareDropItems;
        this.heldItem = heldItem;
        this.preventsDespawn = preventsDespawn;
        this.canFly = canFly;
        this.ambientSound = ambientSound;
        this.hurtSound = hurtSound;
        this.deathSound = deathSound;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public String[] consolidatedFrom() { return consolidatedFrom; }
    public EntityCategory category() { return category; }
    public int maxHealth() { return maxHealth; }
    public int attackDamage() { return attackDamage; }
    public float movementSpeed() { return movementSpeed; }
    public String texturePath() { return texturePath; }
    public String[] dropItems() { return dropItems; }
    public String[] rareDropItems() { return rareDropItems; }
    public String heldItem() { return heldItem; }
    public boolean preventsDespawn() { return preventsDespawn; }
    public boolean canFly() { return canFly; }
    public String ambientSound() { return ambientSound; }
    public String hurtSound() { return hurtSound; }
    public String deathSound() { return deathSound; }

    public enum EntityCategory {
        HOSTILE, PASSIVE, FRIENDLY, BOSS, MECHANICAL
    }
}
