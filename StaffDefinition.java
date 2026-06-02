package com.bicbiomecraft.data;

public record StaffDefinition(
    String id,
    String displayName,
    String[] consolidatedFrom,
    StaffLine line,
    StaffTier tier,
    String projectileId,
    String ammoItemId,
    int maxDurability,
    String craftFrom
) {
    public enum StaffLine {
        BONGIKA, FIRERAR, GLASSIUM, TELEPORIUM, FORBIDDEN
    }

    public enum StaffTier {
        BASE, WARSONG, LEGENDARY, OMEGA
    }
}
