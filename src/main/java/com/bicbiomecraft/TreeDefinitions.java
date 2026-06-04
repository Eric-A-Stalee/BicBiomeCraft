package com.bicbiomecraft.data;

import java.util.HashMap;
import java.util.Map;

/**
 * All 6 tree color variants consolidated from the original mod's individual WorldGen classes.
 *
 * Original pattern: Each color had separate WorldGen classes for normal, huge, shrub, pillar, and triangle
 * shapes — 6 colors × 5 shapes = 30 WorldGen classes. Consolidated here into 6 TreeDefinition records
 * with shape handled as a parameter.
 *
 * Values extracted from: WorldGenTungTree, WorldGenTNetherTree, etc. (V7.0 decompile)
 */
public final class TreeDefinitions {

    private TreeDefinitions() {}

    // === Tung Trees (mod's signature tree) ===
    // Consolidated from: WorldGenTungTree, WorldGenTTungHugeTrees, WorldGenTungShrub,
    //   WorldGenTungPillarTrees, WorldGenTungTriangleTree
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
    // Consolidated from: WorldGenTNetherTree, WorldGenTNetherHugeTrees, WorldGenNetherShrub,
    //   WorldGenNetherPillarTrees, WorldGenNetherTriangleTree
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

    // === Blue Trees (tinted vanilla oak texture) ===
    public static final TreeDefinition BLUE_NORMAL = new TreeDefinition(
        "bicbiome:blue_tree", "Blue Tree",
        new String[]{"Tinted oak — completing V7.0 dead-code BiomeGenBlueGrass/BlueJungle"},
        "bicbiome:blue_log", "bicbiome:blue_leaf", "bicbiome:blue_sapling", "bicbiome:huge_blue_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f, 0x4488FF
    );

    // === Green Trees (tinted vanilla oak texture) ===
    public static final TreeDefinition GREEN_NORMAL = new TreeDefinition(
        "bicbiome:green_tree", "Green Tree",
        new String[]{"Tinted oak — completing V7.0 dead-code BiomeGenGreenGrass/GreenJungle"},
        "bicbiome:green_log", "bicbiome:green_leaf", "bicbiome:green_sapling", "bicbiome:huge_green_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f, 0x66CC00
    );

    // === Orange Trees (tinted vanilla oak texture) ===
    public static final TreeDefinition ORANGE_NORMAL = new TreeDefinition(
        "bicbiome:orange_tree", "Orange Tree",
        new String[]{"Tinted birch — completing V7.0 dead-code BiomeGenOrangeGrass/OrangeJungle"},
        "bicbiome:orange_log", "bicbiome:orange_leaf", "bicbiome:orange_sapling", "bicbiome:huge_orange_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f, 0xFF8800
    );

    // === Red Trees (tinted vanilla birch texture) ===
    public static final TreeDefinition RED_NORMAL = new TreeDefinition(
        "bicbiome:red_tree", "Red Tree",
        new String[]{"Tinted birch — completing V7.0 dead-code BiomeGenRedGrass/RedJungle"},
        "bicbiome:red_log", "bicbiome:red_leaf", "bicbiome:red_sapling", "bicbiome:huge_red_sapling",
        5, 8, 2, TreeShape.NORMAL, false, 0.2f, 0xCC3300
    );

    // === Archetype-specific shape variants ===
    // Swamp trees: short, with vines (mimics vanilla swamp tree feel)
    public static final TreeDefinition TUNG_SWAMP = new TreeDefinition(
        "bicbiome:tung_swamp_tree", "Tung Swamp Tree",
        new String[]{"Swamp-adapted short tung tree"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        3, 5, 2, TreeShape.NORMAL, true, 0.1f
    );

    // Mountain/alpine trees: stunted, no vines, sparse branching
    public static final TreeDefinition TUNG_ALPINE = new TreeDefinition(
        "bicbiome:tung_alpine_tree", "Tung Alpine Tree",
        new String[]{"Mountain-adapted stunted tung tree"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        3, 5, 1, TreeShape.NORMAL, false, 0.05f
    );

    // Jungle trees: tall with vines and branches (standard jungle feel)
    public static final TreeDefinition TUNG_JUNGLE = new TreeDefinition(
        "bicbiome:tung_jungle_tree", "Tung Jungle Tree",
        new String[]{"Jungle-adapted tall tung tree with vines"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", "bicbiome:huge_tung_sapling",
        7, 12, 2, TreeShape.NORMAL, true, 0.35f
    );

    // Savanna/wasteland trees: medium, no vines, moderate
    public static final TreeDefinition TUNG_SPARSE = new TreeDefinition(
        "bicbiome:tung_sparse_tree", "Tung Sparse Tree",
        new String[]{"Sparse/savanna-adapted tung tree"},
        "bicbiome:tung_log", "bicbiome:tung_leaf", "bicbiome:tung_sapling", null,
        4, 6, 1, TreeShape.NORMAL, false, 0.1f
    );

    public static final TreeDefinition[] ALL = {
        TUNG_NORMAL, TUNG_HUGE, TUNG_PILLAR, TUNG_TRIANGLE,
        TUNG_SWAMP, TUNG_ALPINE, TUNG_JUNGLE, TUNG_SPARSE,
        NETHER_NORMAL, NETHER_HUGE, NETHER_PILLAR, NETHER_TRIANGLE,
        GLASS_NORMAL, GLASS_HUGE, GLASS_PILLAR, GLASS_TRIANGLE,
        PURPLE_NORMAL, PURPLE_HUGE, PURPLE_PILLAR, PURPLE_TRIANGLE,
        WHITE_NORMAL, WHITE_HUGE, WHITE_PILLAR, WHITE_TRIANGLE,
        YELLOW_NORMAL, YELLOW_HUGE, YELLOW_PILLAR, YELLOW_TRIANGLE,
        BLUE_NORMAL,
        GREEN_NORMAL,
        ORANGE_NORMAL,
        RED_NORMAL
    };

    private static final Map<String, TreeDefinition> BY_ID = new HashMap<String, TreeDefinition>();
    static {
        for (TreeDefinition def : ALL) {
            BY_ID.put(def.id(), def);
        }
    }

    public static TreeDefinition byId(String id) {
        return BY_ID.get(id);
    }
}
