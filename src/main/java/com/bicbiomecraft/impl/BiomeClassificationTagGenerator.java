package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeClassification;
import com.bicbiomecraft.data.BiomeTrait;
import com.bicbiomecraft.data.BiomeType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

/** NeoForge 1.21.1 mappings for the reviewed version-neutral biome identities. */
public final class BiomeClassificationTagGenerator {
    private BiomeClassificationTagGenerator() {}

    public static Map<String, String> generateEntries(Predicate<String> modLoaded) {
        Map<String, List<String>> tags = new TreeMap<>();
        for (RegisteredBiomeVariants.Variant variant : RegisteredBiomeVariants.all()) {
            BiomeClassification classification = variant.definition().classification(variant.profile());
            for (BiomeTrait trait : classification.traits()) {
                for (String tag : tagsFor(trait)) add(tags, tag, variant.id());
            }
            addAdapters(tags, variant, classification, modLoaded);
        }
        Map<String, String> entries = new LinkedHashMap<>();
        tags.forEach((tag, values) -> entries.put(BiomeTagJson.path(tag), BiomeTagJson.encode(values, Collections.emptyList())));
        return entries;
    }

    private static List<String> tagsFor(BiomeTrait trait) {
        return switch (trait) {
            case OVERWORLD -> List.of("minecraft:is_overworld", "c:is_overworld");
            case FOREST -> List.of("minecraft:is_forest", "c:is_forest");
            case JUNGLE -> List.of("minecraft:is_jungle", "c:is_jungle");
            case HILL -> List.of("minecraft:is_hill", "c:is_hill");
            case MOUNTAIN -> List.of("minecraft:is_mountain", "c:is_mountain");
            case SAVANNA -> List.of("minecraft:is_savanna", "c:is_savanna");
            case PLAINS -> List.of("c:is_plains");
            case DESERT -> List.of("c:is_desert");
            case SWAMP -> List.of("c:is_swamp");
            case WASTELAND -> List.of("c:is_wasteland");
            case DEAD -> List.of("c:is_dead");
            case ICY -> List.of("c:is_icy");
            case SNOWY -> List.of("c:is_snowy");
            case HOT -> List.of("c:is_hot/overworld");
            case TEMPERATE -> List.of("c:is_temperate/overworld");
            case COLD -> List.of("c:is_cold/overworld");
            case WET -> List.of("c:is_wet/overworld");
            case DRY -> List.of("c:is_dry/overworld");
            case DENSE_VEGETATION -> List.of("c:is_dense_vegetation/overworld");
            case SPARSE_VEGETATION -> List.of("c:is_sparse_vegetation/overworld");
            // No standard 1.21.1 identity is implied by a geometric tree or profile suffix.
            case EXOTIC, SURFACE, ROLLING, GENTLE_RELIEF, JUNGLE_HILLS, DRAMATIC_RELIEF, ISLAND -> List.of();
        };
    }

    private static void addAdapters(Map<String, List<String>> tags, RegisteredBiomeVariants.Variant variant,
                                    BiomeClassification classification, Predicate<String> modLoaded) {
        String id = variant.id();
        BiomeType type = variant.definition().type();
        if (modLoaded.test("betterdungeons") && type != BiomeType.DEATH
                && type != BiomeType.GEOMETRIC_PILLAR && type != BiomeType.GEOMETRIC_TRIANGLE) {
            for (String dungeon : List.of("skeleton_dungeon", "small_dungeon", "spider_dungeon", "zombie_dungeon")) {
                add(tags, "betterdungeons:has_structure/" + dungeon, id);
            }
        }
        if (modLoaded.test("repurposed_structures")) {
            if (type == BiomeType.FOREST && classification.has(BiomeTrait.TEMPERATE)) {
                add(tags, "repurposed_structures:collections/regular_forests", id);
            }
            if (type == BiomeType.WINTER) add(tags, "repurposed_structures:collections/snowy_forests", id);
        }
        if (modLoaded.test("block_factorys_bosses")) {
            if (type == BiomeType.DESERT_MOUNTAIN) add(tags, "block_factorys_bosses:sandworm_nest", id);
            if (classification.has(BiomeTrait.PLAINS) || classification.has(BiomeTrait.JUNGLE)
                    || classification.has(BiomeTrait.SWAMP) || classification.has(BiomeTrait.SAVANNA)
                    || classification.has(BiomeTrait.HILL)) {
                add(tags, "block_factorys_bosses:dragon_tower", id);
            }
        }
        if (modLoaded.test("dungeons_arise") && classification.has(BiomeTrait.PLAINS)) {
            add(tags, "dungeons_arise:has_structure/giant_mushroom_biomes", id);
        }
    }

    private static void add(Map<String, List<String>> tags, String tag, String id) {
        tags.computeIfAbsent(tag, unused -> new ArrayList<>()).add(id);
    }
}
