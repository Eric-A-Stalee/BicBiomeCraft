package com.bicbiomecraft.data;

public final class StaffDefinition {
    private final String id;
    private final String displayName;
    private final String[] consolidatedFrom;
    private final StaffLine line;
    private final StaffTier tier;
    private final String projectileId;
    private final String ammoItemId;
    private final int maxDurability;
    private final String craftFrom;

    public StaffDefinition(String id, String displayName, String[] consolidatedFrom, StaffLine line, StaffTier tier, String projectileId, String ammoItemId, int maxDurability, String craftFrom) {
        this.id = id;
        this.displayName = displayName;
        this.consolidatedFrom = consolidatedFrom;
        this.line = line;
        this.tier = tier;
        this.projectileId = projectileId;
        this.ammoItemId = ammoItemId;
        this.maxDurability = maxDurability;
        this.craftFrom = craftFrom;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public String[] consolidatedFrom() { return consolidatedFrom; }
    public StaffLine line() { return line; }
    public StaffTier tier() { return tier; }
    public String projectileId() { return projectileId; }
    public String ammoItemId() { return ammoItemId; }
    public int maxDurability() { return maxDurability; }
    public String craftFrom() { return craftFrom; }

    public enum StaffLine {
        BONGIKA, FIRERAR, GLASSIUM, TELEPORIUM, FORBIDDEN
    }

    public enum StaffTier {
        BASE, WARSONG, LEGENDARY, OMEGA
    }
}
