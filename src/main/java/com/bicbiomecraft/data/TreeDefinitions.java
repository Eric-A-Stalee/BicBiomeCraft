package com.bicbiomecraft.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * All tree color variants consolidated from the original mod's individual WorldGen classes.
 *
 * Original pattern: Each color had separate WorldGen classes for normal, huge, shrub, pillar, and triangle
 * shapes -- 6 colors x 5 shapes = 30 WorldGen classes. Consolidated here into TreeDefinition records
 * with shape handled as a parameter.
 *
 * Tinted vanilla tree entries (birch/spruce/acacia variants per color) are generated programmatically
 * to avoid 21 manual entries. Custom-textured blocks (tung, nether, glass, purple, white, yellow)
 * serve as the OAK TYPE variant for their respective colors. Existing tinted oak blocks (blue, green,
 * orange, red) continue as the oak type for those 4 tinted colors.
 *
 * Values extracted from: WorldGenTungTree, WorldGenTNetherTree, etc. (V7.0 decompile)
 */
public final class TreeDefinitions {

    private TreeDefinitions() {}

    // === Tung Trees (mod's signature tree) ===
    public static final TreeDefinition TUNG_NORMAL = new TreeDefinition(
        "bicbiome:tung_tree", "Tung Tree",
        new String[]{"WorldGenTungTree"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", "bicbiome:huge_tung_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f
    );

    public static final TreeDefinition TUNG_HUGE = new TreeDefinition(
        "bicbiome:tung_huge_tree", "Huge Tung Tree",
        new String[]{"WorldGenTTungHugeTrees"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", "bicbiome:huge_tung_sapling",
        10, 20, 3, TreeShape.HUGE, true, 0.4f
    );

    public static final TreeDefinition TUNG_PILLAR = new TreeDefinition(
        "bicbiome:tung_pillar_tree", "Tung Pillar Tree",
        new String[]{"WorldGenTungPillarTrees"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        8, 16, 1, TreeShape.PILLAR, false, 0.0f
    );

    public static final TreeDefinition TUNG_TRIANGLE = new TreeDefinition(
        "bicbiome:tung_triangle_tree", "Tung Triangle Tree",
        new String[]{"WorldGenTungTriangleTree"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        8, 16, 2, TreeShape.TRIANGLE, false, 0.0f
    );

    // === Nether Trees ===
    public static final TreeDefinition NETHER_NORMAL = new TreeDefinition(
        "bicbiome:nether_tree", "Nether Tree",
        new String[]{"WorldGenTNetherTree"},
        "bicbiome:nether_log", "bicbiome:nether_leaf", "bicbiome:nether_sapling", "bicbiome:huge_nether_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f
    );

    public static final TreeDefinition NETHER_HUGE = new TreeDefinition(
        "bicbiome:nether_huge_tree", "Huge Nether Tree",
        new String[]{"WorldGenTNetherHugeTrees"},
        "bicbiome:nether_log", "bicbiome:nether_leaf", "bicbiome:nether_sapling", "bicbiome:huge_nether_sapling",
        10, 20, 3, TreeShape.HUGE, true, 0.4f
    );

    public static final TreeDefinition NETHER_PILLAR = new TreeDefinition(
        "bicbiome:nether_pillar_tree", "Nether Pillar Tree",
        new String[]{"WorldGenNetherPillarTrees"},
        "bicbiome:nether_log", "bicbiome:nether_leaf", "bicbiome:nether_sapling", null,
        8, 16, 1, TreeShape.PILLAR, false, 0.0f
    );

    public static final TreeDefinition NETHER_TRIANGLE = new TreeDefinition(
        "bicbiome:nether_triangle_tree", "Nether Triangle Tree",
        new String[]{"WorldGenNetherTriangleTree"},
        "bicbiome:nether_log", "bicbiome:nether_leaf", "bicbiome:nether_sapling", null,
        8, 16, 2, TreeShape.TRIANGLE, false, 0.0f
    );

    // === Glass Trees ===
    public static final TreeDefinition GLASS_NORMAL = new TreeDefinition(
        "bicbiome:glass_tree", "Glass Tree",
        new String[]{"WorldGenTGlassTree"},
        "bicbiome:glass_log", "bicbiome:glass_leaf", "bicbiome:glass_sapling", "bicbiome:huge_glass_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f
    );

    public static final TreeDefinition GLASS_HUGE = new TreeDefinition(
        "bicbiome:glass_huge_tree", "Huge Glass Tree",
        new String[]{"WorldGenTGlassHugeTrees"},
        "bicbiome:glass_log", "bicbiome:glass_leaf", "bicbiome:glass_sapling", "bicbiome:huge_glass_sapling",
        10, 20, 3, TreeShape.HUGE, true, 0.4f
    );

    public static final TreeDefinition GLASS_PILLAR = new TreeDefinition(
        "bicbiome:glass_pillar_tree", "Glass Pillar Tree",
        new String[]{"WorldGenGlassPillarTrees"},
        "bicbiome:glass_log", "bicbiome:glass_leaf", "bicbiome:glass_sapling", null,
        8, 16, 1, TreeShape.PILLAR, false, 0.0f
    );

    public static final TreeDefinition GLASS_TRIANGLE = new TreeDefinition(
        "bicbiome:glass_triangle_tree", "Glass Triangle Tree",
        new String[]{"WorldGenGlassTriangleTree"},
        "bicbiome:glass_log", "bicbiome:glass_leaf", "bicbiome:glass_sapling", null,
        8, 16, 2, TreeShape.TRIANGLE, false, 0.0f
    );

    // === Purple Trees ===
    public static final TreeDefinition PURPLE_NORMAL = new TreeDefinition(
        "bicbiome:purple_tree", "Purple Tree",
        new String[]{"WorldGenTPurpleTree"},
        "bicbiome:purple_log", "bicbiome:purple_leaf", "bicbiome:purple_sapling", "bicbiome:huge_purple_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f
    );

    public static final TreeDefinition PURPLE_HUGE = new TreeDefinition(
        "bicbiome:purple_huge_tree", "Huge Purple Tree",
        new String[]{"WorldGenTPurpleHugeTrees"},
        "bicbiome:purple_log", "bicbiome:purple_leaf", "bicbiome:purple_sapling", "bicbiome:huge_purple_sapling",
        10, 20, 3, TreeShape.HUGE, true, 0.4f
    );

    public static final TreeDefinition PURPLE_PILLAR = new TreeDefinition(
        "bicbiome:purple_pillar_tree", "Purple Pillar Tree",
        new String[]{"WorldGenPurplePillarTrees"},
        "bicbiome:purple_log", "bicbiome:purple_leaf", "bicbiome:purple_sapling", null,
        8, 16, 1, TreeShape.PILLAR, false, 0.0f
    );

    public static final TreeDefinition PURPLE_TRIANGLE = new TreeDefinition(
        "bicbiome:purple_triangle_tree", "Purple Triangle Tree",
        new String[]{"WorldGenPurpleTriangleTree"},
        "bicbiome:purple_log", "bicbiome:purple_leaf", "bicbiome:purple_sapling", null,
        8, 16, 2, TreeShape.TRIANGLE, false, 0.0f
    );

    // === White Trees ===
    public static final TreeDefinition WHITE_NORMAL = new TreeDefinition(
        "bicbiome:white_tree", "White Tree",
        new String[]{"WorldGenTWhiteTree"},
        "bicbiome:white_log", "bicbiome:white_leaf", "bicbiome:white_sapling", "bicbiome:huge_white_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f
    );

    public static final TreeDefinition WHITE_HUGE = new TreeDefinition(
        "bicbiome:white_huge_tree", "Huge White Tree",
        new String[]{"WorldGenTWhiteHugeTrees"},
        "bicbiome:white_log", "bicbiome:white_leaf", "bicbiome:white_sapling", "bicbiome:huge_white_sapling",
        10, 20, 3, TreeShape.HUGE, true, 0.4f
    );

    public static final TreeDefinition WHITE_PILLAR = new TreeDefinition(
        "bicbiome:white_pillar_tree", "White Pillar Tree",
        new String[]{"WorldGenWhitePillarTrees"},
        "bicbiome:white_log", "bicbiome:white_leaf", "bicbiome:white_sapling", null,
        8, 16, 1, TreeShape.PILLAR, false, 0.0f
    );

    public static final TreeDefinition WHITE_TRIANGLE = new TreeDefinition(
        "bicbiome:white_triangle_tree", "White Triangle Tree",
        new String[]{"WorldGenWhiteTriangleTree"},
        "bicbiome:white_log", "bicbiome:white_leaf", "bicbiome:white_sapling", null,
        8, 16, 2, TreeShape.TRIANGLE, false, 0.0f
    );

    // === Yellow Trees ===
    public static final TreeDefinition YELLOW_NORMAL = new TreeDefinition(
        "bicbiome:yellow_tree", "Yellow Tree",
        new String[]{"WorldGenTYellowTree"},
        "bicbiome:yellow_log", "bicbiome:yellow_leaf", "bicbiome:yellow_sapling", "bicbiome:huge_yellow_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f
    );

    public static final TreeDefinition YELLOW_HUGE = new TreeDefinition(
        "bicbiome:yellow_huge_tree", "Huge Yellow Tree",
        new String[]{"WorldGenTYellowHugeTrees"},
        "bicbiome:yellow_log", "bicbiome:yellow_leaf", "bicbiome:yellow_sapling", "bicbiome:huge_yellow_sapling",
        10, 20, 3, TreeShape.HUGE, true, 0.4f
    );

    public static final TreeDefinition YELLOW_PILLAR = new TreeDefinition(
        "bicbiome:yellow_pillar_tree", "Yellow Pillar Tree",
        new String[]{"WorldGenYellowPillarTrees"},
        "bicbiome:yellow_log", "bicbiome:yellow_leaf", "bicbiome:yellow_sapling", null,
        8, 16, 1, TreeShape.PILLAR, false, 0.0f
    );

    public static final TreeDefinition YELLOW_TRIANGLE = new TreeDefinition(
        "bicbiome:yellow_triangle_tree", "Yellow Triangle Tree",
        new String[]{"WorldGenYellowTriangleTree"},
        "bicbiome:yellow_log", "bicbiome:yellow_leaf", "bicbiome:yellow_sapling", null,
        8, 16, 2, TreeShape.TRIANGLE, false, 0.0f
    );

    // === Tinted Oak Trees (renamed from BLUE_NORMAL etc.) ===
    // These use vanilla oak textures with a color tint applied at runtime.
    // IDs kept as "blue_tree" etc. to preserve block registration names and
    // existing blockstate/model JSON compatibility.

    public static final TreeDefinition BLUE_OAK = new TreeDefinition(
        "bicbiome:blue_tree", "Blue Oak Tree",
        new String[]{"Tinted oak -- completing V7.0 dead-code BiomeGenBlueGrass/BlueJungle"},
        "bicbiome:blue_log", "bicbiome:blue_leaf", "bicbiome:blue_sapling", "bicbiome:huge_blue_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f, 0x4488FF, "oak"
    );

    public static final TreeDefinition GREEN_OAK = new TreeDefinition(
        "bicbiome:green_tree", "Green Oak Tree",
        new String[]{"Tinted oak -- completing V7.0 dead-code BiomeGenGreenGrass/GreenJungle"},
        "bicbiome:green_log", "bicbiome:green_leaf", "bicbiome:green_sapling", "bicbiome:huge_green_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f, 0x66CC00, "oak"
    );

    public static final TreeDefinition ORANGE_OAK = new TreeDefinition(
        "bicbiome:orange_tree", "Orange Oak Tree",
        new String[]{"Tinted oak -- completing V7.0 dead-code BiomeGenOrangeGrass/OrangeJungle"},
        "bicbiome:orange_log", "bicbiome:orange_leaf", "bicbiome:orange_sapling", "bicbiome:huge_orange_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f, 0xFF8800, "oak"
    );

    public static final TreeDefinition RED_OAK = new TreeDefinition(
        "bicbiome:red_tree", "Red Oak Tree",
        new String[]{"Tinted oak -- completing V7.0 dead-code BiomeGenRedGrass/RedJungle"},
        "bicbiome:red_log", "bicbiome:red_leaf", "bicbiome:red_sapling", "bicbiome:huge_red_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f, 0xCC3300, "oak"
    );

    // === Tinted huge tree variants (blue/green/orange/red) ===
    public static final TreeDefinition BLUE_HUGE = new TreeDefinition(
        "bicbiome:blue_huge_tree", "Huge Blue Tree",
        new String[]{"Tinted huge -- zone-added variant"},
        "bicbiome:blue_log", "bicbiome:blue_leaf", "bicbiome:blue_sapling", "bicbiome:huge_blue_sapling",
        10, 20, 3, TreeShape.HUGE, true, 0.4f, 0x4488FF, "oak"
    );

    public static final TreeDefinition GREEN_HUGE = new TreeDefinition(
        "bicbiome:green_huge_tree", "Huge Green Tree",
        new String[]{"Tinted huge -- zone-added variant"},
        "bicbiome:green_log", "bicbiome:green_leaf", "bicbiome:green_sapling", "bicbiome:huge_green_sapling",
        10, 20, 3, TreeShape.HUGE, true, 0.4f, 0x66CC00, "oak"
    );

    public static final TreeDefinition ORANGE_HUGE = new TreeDefinition(
        "bicbiome:orange_huge_tree", "Huge Orange Tree",
        new String[]{"Tinted huge -- zone-added variant"},
        "bicbiome:orange_log", "bicbiome:orange_leaf", "bicbiome:orange_sapling", "bicbiome:huge_orange_sapling",
        10, 20, 3, TreeShape.HUGE, true, 0.4f, 0xFF8800, "oak"
    );

    public static final TreeDefinition RED_HUGE = new TreeDefinition(
        "bicbiome:red_huge_tree", "Huge Red Tree",
        new String[]{"Tinted huge -- zone-added variant"},
        "bicbiome:red_log", "bicbiome:red_leaf", "bicbiome:red_sapling", "bicbiome:huge_red_sapling",
        10, 20, 3, TreeShape.HUGE, true, 0.4f, 0xCC3300, "oak"
    );

    // === Archetype-specific shape variants ===
    public static final TreeDefinition TUNG_SWAMP = new TreeDefinition(
        "bicbiome:tung_swamp_tree", "Tung Swamp Tree",
        new String[]{"Swamp-adapted short tung tree"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        3, 5, 2, TreeShape.NORMAL, true, 0.1f
    );

    public static final TreeDefinition TUNG_ALPINE = new TreeDefinition(
        "bicbiome:tung_alpine_tree", "Tung Alpine Tree",
        new String[]{"Mountain-adapted stunted tung tree"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        3, 5, 1, TreeShape.NORMAL, false, 0.05f
    );

    public static final TreeDefinition TUNG_JUNGLE = new TreeDefinition(
        "bicbiome:tung_jungle_tree", "Tung Jungle Tree",
        new String[]{"Jungle-adapted tall tung tree with vines"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", "bicbiome:huge_tung_sapling",
        7, 12, 2, TreeShape.NORMAL, true, 0.35f
    );

    public static final TreeDefinition TUNG_SPARSE = new TreeDefinition(
        "bicbiome:tung_sparse_tree", "Tung Sparse Tree",
        new String[]{"Sparse/savanna-adapted tung tree"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        4, 6, 1, TreeShape.NORMAL, false, 0.1f
    );

    // === Shape template definitions for vanilla tree types ===
    // Used as the SHAPE source in combineShapeAndColor(). Tung blocks are placeholders;
    // the color source provides the actual log/leaf blocks.

    /** Acacia shape template: flat-topped with diagonal trunk. */
    public static final TreeDefinition TUNG_ACACIA = new TreeDefinition(
        "bicbiome:tung_acacia_tree", "Tung Acacia Tree",
        new String[]{"Shape template for acacia-type trees"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        5, 8, 2, TreeShape.ACACIA, false, 0.0f
    );

    /** Spruce shape template: layered conical (Christmas tree). */
    public static final TreeDefinition TUNG_SPRUCE = new TreeDefinition(
        "bicbiome:tung_spruce_tree", "Tung Spruce Tree",
        new String[]{"Shape template for spruce-type trees"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        6, 10, 2, TreeShape.SPRUCE, false, 0.0f
    );

    /** Birch shape template: taller/thinner normal tree. */
    public static final TreeDefinition TUNG_BIRCH = new TreeDefinition(
        "bicbiome:tung_birch_tree", "Tung Birch Tree",
        new String[]{"Shape template for birch-type trees"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        5, 8, 1, TreeShape.NORMAL, false, 0.0f
    );

    // === Programmatically generated tinted vanilla tree entries ===
    // 7 colors x 3 non-oak vanilla types = 21 entries.
    // Colors: purple(0xAA00FF), white(0xEEEEFF), yellow(0xFFFF00),
    //         blue(0x4488FF), green(0x66CC00), orange(0xFF8800), red(0xCC3300)
    // Types:  birch, spruce, acacia

    private static final String[][] TINTED_COLORS = {
        // { colorName, hexColor }
        { "purple", "0xAA00FF" },
        { "white",  "0xEEEEFF" },
        { "yellow", "0xFFFF00" },
        { "blue",   "0x4488FF" },
        { "green",  "0x66CC00" },
        { "orange", "0xFF8800" },
        { "red",    "0xCC3300" },
    };

    private static final int[] TINTED_COLOR_VALUES = {
        0xAA00FF, 0xEEEEFF, 0xFFFF00, 0x4488FF, 0x66CC00, 0xFF8800, 0xCC3300
    };

    private static final String[] VANILLA_TYPES = { "birch", "spruce", "acacia" };

    /** Generated tinted vanilla tree entries. 21 entries total. */
    public static final TreeDefinition[] TINTED_VANILLA;

    static {
        TINTED_VANILLA = new TreeDefinition[TINTED_COLORS.length * VANILLA_TYPES.length];
        int idx = 0;
        for (int c = 0; c < TINTED_COLORS.length; c++) {
            String colorName = TINTED_COLORS[c][0];
            int tintColor = TINTED_COLOR_VALUES[c];
            for (String vanillaType : VANILLA_TYPES) {
                String capColor = capitalize(colorName);
                String capType = capitalize(vanillaType);
                TINTED_VANILLA[idx] = new TreeDefinition(
                    "bicbiome:" + colorName + "_" + vanillaType + "_tree",
                    capColor + " " + capType + " Tree",
                    new String[]{"Tinted " + vanillaType + " -- " + colorName + " zone variant"},
                    "bicbiome:" + colorName + "_" + vanillaType + "_log",
                    "bicbiome:" + colorName + "_" + vanillaType + "_leaf",
                    "bicbiome:" + colorName + "_" + vanillaType + "_sapling",
                    null,
                    5, 8, 2, TreeShape.NORMAL, false, 0.2f,
                    tintColor, vanillaType
                );
                idx++;
            }
        }
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // === ALL array: every tree definition including generated tinted entries ===
    public static final TreeDefinition[] ALL;

    static {
        List<TreeDefinition> all = new ArrayList<TreeDefinition>();

        // Custom-textured trees (manually defined above)
        all.add(TUNG_NORMAL);  all.add(TUNG_HUGE);  all.add(TUNG_PILLAR);  all.add(TUNG_TRIANGLE);
        all.add(TUNG_SWAMP);   all.add(TUNG_ALPINE); all.add(TUNG_JUNGLE); all.add(TUNG_SPARSE);
        all.add(TUNG_ACACIA);  all.add(TUNG_SPRUCE); all.add(TUNG_BIRCH);
        all.add(NETHER_NORMAL); all.add(NETHER_HUGE); all.add(NETHER_PILLAR); all.add(NETHER_TRIANGLE);
        all.add(GLASS_NORMAL);  all.add(GLASS_HUGE);  all.add(GLASS_PILLAR);  all.add(GLASS_TRIANGLE);
        all.add(PURPLE_NORMAL); all.add(PURPLE_HUGE);  all.add(PURPLE_PILLAR);  all.add(PURPLE_TRIANGLE);
        all.add(WHITE_NORMAL);  all.add(WHITE_HUGE);   all.add(WHITE_PILLAR);   all.add(WHITE_TRIANGLE);
        all.add(YELLOW_NORMAL); all.add(YELLOW_HUGE);  all.add(YELLOW_PILLAR);  all.add(YELLOW_TRIANGLE);

        // Tinted oak entries (4 tinted colors, oak type)
        all.add(BLUE_OAK);
        all.add(GREEN_OAK);
        all.add(ORANGE_OAK);
        all.add(RED_OAK);
        all.add(BLUE_HUGE);
        all.add(GREEN_HUGE);
        all.add(ORANGE_HUGE);
        all.add(RED_HUGE);

        // Programmatically generated tinted vanilla entries (21 entries)
        for (TreeDefinition tinted : TINTED_VANILLA) {
            all.add(tinted);
        }

        ALL = all.toArray(new TreeDefinition[0]);
    }

    private static final Map<String, TreeDefinition> BY_ID = new HashMap<String, TreeDefinition>();
    static {
        for (TreeDefinition def : ALL) {
            BY_ID.put(def.id(), def);
        }
    }

    public static TreeDefinition byId(String id) {
        return BY_ID.get(id);
    }

    // Backward compat aliases for old field names
    /** @deprecated Use BLUE_OAK */
    public static final TreeDefinition BLUE_NORMAL = BLUE_OAK;
    /** @deprecated Use GREEN_OAK */
    public static final TreeDefinition GREEN_NORMAL = GREEN_OAK;
    /** @deprecated Use ORANGE_OAK */
    public static final TreeDefinition ORANGE_NORMAL = ORANGE_OAK;
    /** @deprecated Use RED_OAK */
    public static final TreeDefinition RED_NORMAL = RED_OAK;
}
