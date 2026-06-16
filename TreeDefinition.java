package com.bicbiomecraft.data;

public final class TreeDefinition {
    private final String id;
    private final String displayName;
    private final String[] consolidatedFrom;
    private final String logBlockId;
    private final String leafBlockId;
    private final String saplingId;
    private final String hugeSaplingId;
    private final int minHeight;
    private final int maxHeight;
    private final int leafRadius;
    private final TreeShape shape;
    private final boolean hasVines;
    private final float branchChance;
    private final int tintColor;
    private final String vanillaTreeType;
    private final String dyeColorName;

    /** 13-param constructor: no tint, no vanilla type. */
    public TreeDefinition(
            String id,
            String displayName,
            String[] consolidatedFrom,
            String logBlockId,
            String leafBlockId,
            String saplingId,
            String hugeSaplingId,
            int minHeight,
            int maxHeight,
            int leafRadius,
            TreeShape shape,
            boolean hasVines,
            float branchChance) {
        this(id, displayName, consolidatedFrom, logBlockId, leafBlockId,
             saplingId, hugeSaplingId, minHeight, maxHeight, leafRadius,
             shape, hasVines, branchChance, 0, null, null);
    }

    /** 14-param constructor: tint but no vanilla type. */
    public TreeDefinition(
            String id,
            String displayName,
            String[] consolidatedFrom,
            String logBlockId,
            String leafBlockId,
            String saplingId,
            String hugeSaplingId,
            int minHeight,
            int maxHeight,
            int leafRadius,
            TreeShape shape,
            boolean hasVines,
            float branchChance,
            int tintColor) {
        this(id, displayName, consolidatedFrom, logBlockId, leafBlockId,
             saplingId, hugeSaplingId, minHeight, maxHeight, leafRadius,
             shape, hasVines, branchChance, tintColor, null, null);
    }

    /** 15-param constructor: tint + vanilla type but no dye color name. */
    public TreeDefinition(
            String id,
            String displayName,
            String[] consolidatedFrom,
            String logBlockId,
            String leafBlockId,
            String saplingId,
            String hugeSaplingId,
            int minHeight,
            int maxHeight,
            int leafRadius,
            TreeShape shape,
            boolean hasVines,
            float branchChance,
            int tintColor,
            String vanillaTreeType) {
        this(id, displayName, consolidatedFrom, logBlockId, leafBlockId,
             saplingId, hugeSaplingId, minHeight, maxHeight, leafRadius,
             shape, hasVines, branchChance, tintColor, vanillaTreeType, null);
    }

    /** Canonical 16-param constructor. */
    public TreeDefinition(
            String id,
            String displayName,
            String[] consolidatedFrom,
            String logBlockId,
            String leafBlockId,
            String saplingId,
            String hugeSaplingId,
            int minHeight,
            int maxHeight,
            int leafRadius,
            TreeShape shape,
            boolean hasVines,
            float branchChance,
            int tintColor,
            String vanillaTreeType,
            String dyeColorName) {
        this.id = id;
        this.displayName = displayName;
        this.consolidatedFrom = consolidatedFrom;
        this.logBlockId = logBlockId;
        this.leafBlockId = leafBlockId;
        this.saplingId = saplingId;
        this.hugeSaplingId = hugeSaplingId;
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
        this.leafRadius = leafRadius;
        this.shape = shape;
        this.hasVines = hasVines;
        this.branchChance = branchChance;
        this.tintColor = tintColor;
        this.vanillaTreeType = vanillaTreeType;
        this.dyeColorName = dyeColorName;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public String[] consolidatedFrom() { return consolidatedFrom; }
    public String logBlockId() { return logBlockId; }
    public String leafBlockId() { return leafBlockId; }
    public String saplingId() { return saplingId; }
    public String hugeSaplingId() { return hugeSaplingId; }
    public int minHeight() { return minHeight; }
    public int maxHeight() { return maxHeight; }
    public int leafRadius() { return leafRadius; }
    public TreeShape shape() { return shape; }
    public boolean hasVines() { return hasVines; }
    public float branchChance() { return branchChance; }

    /** RGB tint applied via colorMultiplier. 0 = no tint (use custom texture). */
    public int tintColor() { return tintColor; }

    /** Whether this tree uses vanilla textures with a color tint instead of custom textures. */
    public boolean isTinted() { return tintColor != 0; }

    /**
     * Vanilla tree type string: "oak", "birch", "acacia", "spruce".
     * Null = custom texture (tung/nether/etc). The impl layer maps this
     * to actual vanilla texture names for dynamic model generation.
     */
    public String vanillaTreeType() { return vanillaTreeType; }

    /**
     * MC DyeColor name for i18n: "blue", "green", etc.
     * Maps to "color.minecraft.{name}" translation key.
     * Null = non-tinted or custom-textured (uses static lang entry).
     */
    public String dyeColorName() { return dyeColorName; }
}
