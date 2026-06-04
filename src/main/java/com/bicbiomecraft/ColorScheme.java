package com.bicbiomecraft.data;

public enum ColorScheme {
    TUNG(0x99FFFF, "Tung"),
    NETHER(0xFF0000, "Nether"),
    GLASS(0x0033FF, "Glass"),
    PURPLE(0xCC33FF, "Purple"),
    WHITE(0xFFFFFF, "White"),
    YELLOW(0xFFFF00, "Yellow"),
    BLUE(0x0000FF, "Blue"),
    GREEN(0x66CC00, "Green"),
    ORANGE(0xFF6600, "Orange"),
    RED(0x993300, "Red"),
    DEAD(0xFF0000, "Death"),
    CHROMATIC(-1, "Chromatic");

    private final int baseColor;
    private final String displayName;

    ColorScheme(int baseColor, String displayName) {
        this.baseColor = baseColor;
        this.displayName = displayName;
    }

    public int baseColor() { return baseColor; }
    public String displayName() { return displayName; }
    public boolean isDynamic() { return baseColor == -1; }
}
