package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import com.bicbiomecraft.data.ZoneWeight;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure-data checks for the explicit zone decoration table, archetype zone overrides and
 * region variant selection. No game classes; invoke with java -ea after compilation.
 */
public final class ZoneVariantTableTest {
    private static final long SEED = 503584864489552398L;
    private static int checks;

    private ZoneVariantTableTest() {
    }

    public static void main(String[] args) {
        checkPrimaryMatchesLegacyColorKey();
        checkAlternates();
        checkEveryDefinitionReachable();
        checkRegionSelection();
        checkArchetypeZoneOverrides();
        System.out.println("ZoneVariantTableTest PASS: " + checks + " checks");
    }

    /** The primary candidate must equal the old first-match (type, ColorScheme) lookup. */
    private static void checkPrimaryMatchesLegacyColorKey() {
        for (BiomeType type : BiomeType.values()) {
            for (ZoneType zone : ZoneType.values()) {
                BiomeDefinition legacy = null;
                ColorScheme color = zone.colorScheme();
                if (color != null) {
                    for (BiomeDefinition def : BiomeDefinitions.ALL) {
                        if (def.type() == type && def.colorScheme() == color) {
                            legacy = def;
                            break;
                        }
                    }
                }
                require(BiomeDefinitions.forZone(type, zone) == legacy, "primary " + type + ":" + zone);
                List<BiomeDefinition> variants = BiomeDefinitions.zoneVariants(type, zone);
                require(variants.isEmpty() == (legacy == null), "variants presence " + type + ":" + zone);
            }
        }
    }

    private static void checkAlternates() {
        Map<ZoneType, BiomeDefinition[]> expected = Map.of(
            ZoneType.WHITE, new BiomeDefinition[] {BiomeDefinitions.WHITE_MEGA_JUNGLE, BiomeDefinitions.SSNOW_BIG_JUNGLE},
            ZoneType.GREEN, new BiomeDefinition[] {BiomeDefinitions.SBIG_JUNGLE, BiomeDefinitions.GREEN_JUNGLE},
            ZoneType.PURPLE, new BiomeDefinition[] {BiomeDefinitions.PURPLE_MEGA_JUNGLE, BiomeDefinitions.PURPLE_JUNGLE},
            ZoneType.YELLOW, new BiomeDefinition[] {BiomeDefinitions.YELLOW_MEGA_JUNGLE, BiomeDefinitions.YELLOW_JUNGLE});
        int multi = 0;
        for (BiomeType type : BiomeType.values()) {
            for (ZoneType zone : ZoneType.values()) {
                List<BiomeDefinition> variants = BiomeDefinitions.zoneVariants(type, zone);
                if (variants.size() > 1) {
                    multi++;
                    BiomeDefinition[] want = type == BiomeType.MEGA_JUNGLE ? expected.get(zone) : null;
                    require(want != null && variants.equals(List.of(want)), "expected alternates " + type + ":" + zone);
                }
            }
        }
        require(multi == expected.size(), "exactly the four shared mega-jungle slots");
        try {
            BiomeDefinitions.zoneVariants(BiomeType.MEGA_JUNGLE, ZoneType.WHITE).clear();
            throw new AssertionError("mutable zone variants");
        } catch (UnsupportedOperationException expectedException) {
            checks++;
        }
    }

    /** Every definition is registered, or used by a zone that its registered archetype can roll. */
    private static void checkEveryDefinitionReachable() {
        Set<BiomeDefinition> reachable = new HashSet<>();
        Set<BiomeType> registeredTypes = new HashSet<>();
        for (BiomeDefinition def : BiomeDefinitions.REGISTERED_ARCHETYPES) {
            reachable.add(def);
            registeredTypes.add(def.type());
        }
        for (BiomeType type : registeredTypes) {
            if (type.fixedZone() != null) continue;
            for (ZoneWeight weight : type.zoneWeights()) {
                if (weight.weight() > 0) reachable.addAll(BiomeDefinitions.zoneVariants(type, weight.zone()));
            }
        }
        for (BiomeDefinition def : BiomeDefinitions.ALL) {
            require(reachable.contains(def), "reachable definition " + def.id());
        }
    }

    private static void checkRegionSelection() {
        BiomeType type = BiomeType.MEGA_JUNGLE;
        List<BiomeDefinition> white = BiomeDefinitions.zoneVariants(type, ZoneType.WHITE);
        int[] counts = new int[white.size()];
        for (int gx = -100; gx < 100; gx++) {
            for (int gz = -100; gz < 100; gz++) {
                int x = gx * 1700 + 13;
                int z = gz * 1700 - 7;
                BiomeDefinition picked = BiomeDefinitions.forZone(type, ZoneType.WHITE, SEED, x, z);
                require(picked == BiomeDefinitions.forZone(type, ZoneType.WHITE, SEED, x, z), "deterministic pick");
                int index = white.indexOf(picked);
                require(index >= 0, "pick is a listed candidate");
                counts[index]++;
            }
        }
        for (int count : counts) {
            double share = count / 40000.0;
            require(share > 0.4 && share < 0.6, "balanced alternates, share=" + share);
        }
        require(BiomeDefinitions.forZone(type, ZoneType.BLUE, SEED, 12345, -999) == BiomeDefinitions.BLUE_JUNGLE,
            "single candidate slot");
        require(BiomeDefinitions.forZone(BiomeType.HILLS, ZoneType.TUNG, SEED, 0, 0) == null, "empty slot uses archetype");

        // Picks follow ~2000-block zone cells: along a line they change only at cell borders.
        int changes = 0;
        int steps = 4000;
        int previous = ZoneResolver.regionVariant(SEED, 0, 777, 2);
        for (int i = 1; i <= steps; i++) {
            int current = ZoneResolver.regionVariant(SEED, i * 16, 777, 2);
            if (current != previous) changes++;
            previous = current;
        }
        require(changes > 0 && changes <= steps * 16 / 2000 * 2, "region-coherent picks, changes=" + changes);
        require(ZoneResolver.regionVariant(SEED, 5, 5, 1) == 0, "single choice index");
    }

    private static void checkArchetypeZoneOverrides() {
        for (BiomeType type : BiomeType.values()) {
            ZoneType fixed = type.fixedZone();
            require((fixed != null) == (type == BiomeType.DEATH), "only DEATH fixes its zone: " + type);
            if (fixed != null) {
                for (ZoneWeight weight : type.zoneWeights()) {
                    require(weight.zone() == fixed, "fixed archetype rolls only its zone: " + type);
                }
            }
        }
        require(BiomeType.DEATH.fixedZone() == ZoneType.NETHER, "DEATH is nether");
        ZoneWeight[] rainbow = BiomeType.ALL_TREES.zoneWeights();
        require(rainbow.length == 1 && rainbow[0].zone() == ZoneType.TUNG && rainbow[0].weight() == 1.0,
            "rainbow biome is one chromatic TUNG zone");
        require(BiomeDefinitions.SALL_TREES.colorScheme() == ColorScheme.CHROMATIC, "rainbow biome is chromatic");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }
}
