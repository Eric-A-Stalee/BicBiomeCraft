package com.bicbiomecraft.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Static checks that shipped datapack JSON uses 1.21.1 locations and formats. Older names and
 * shapes load silently as nothing (or, for unknown predicate keys, as "always true").
 */
public final class DataPackFormatTest {
    // Renamed to singular in 1.21; worldgen and neoforge/* paths were not affected.
    private static final Set<String> LEGACY_DATA_DIRS = Set.of(
        "recipes", "loot_tables", "advancements", "structures", "functions", "predicates", "item_modifiers");
    private static final Set<String> LEGACY_TAG_DIRS = Set.of(
        "blocks", "items", "entity_types", "fluids", "game_events", "functions");
    // Item predicate fields replaced by "predicates"/components in 1.20.5+.
    private static final Set<String> LEGACY_ITEM_PREDICATE_KEYS = Set.of(
        "item", "tag", "nbt", "enchantments", "stored_enchantments", "potion");

    private static int checks;

    private DataPackFormatTest() {
    }

    public static void main(String[] args) throws IOException {
        Path data = Path.of(args.length > 0 ? args[0] : "src/main/resources/data");
        require(Files.isDirectory(data), "data root exists: " + data.toAbsolutePath());
        int recipes = 0;
        int lootTables = 0;
        try (Stream<Path> namespaces = Files.list(data)) {
            for (Path namespace : namespaces.toList()) {
                for (String legacy : LEGACY_DATA_DIRS) {
                    require(!Files.exists(namespace.resolve(legacy)), "pre-1.21 folder " + namespace.resolve(legacy));
                }
                for (String legacy : LEGACY_TAG_DIRS) {
                    require(!Files.exists(namespace.resolve("tags").resolve(legacy)),
                        "pre-1.21 tag folder " + namespace.resolve("tags").resolve(legacy));
                }
                for (Path file : jsonFiles(namespace.resolve("recipe"))) {
                    checkRecipe(file, JsonParser.parseString(Files.readString(file)).getAsJsonObject());
                    recipes++;
                }
                for (Path file : jsonFiles(namespace.resolve("loot_table"))) {
                    checkPredicates(file, JsonParser.parseString(Files.readString(file)));
                    lootTables++;
                }
            }
        }
        require(recipes > 0 && lootTables > 0, "found recipes and loot tables under 1.21 folders");
        System.out.println("DataPackFormatTest PASS: " + checks + " checks, " + recipes + " recipes, "
            + lootTables + " loot tables");
    }

    private static void checkRecipe(Path file, JsonObject recipe) {
        JsonElement result = recipe.get("result");
        if (result == null) return; // special recipes (armor_dye, smithing_trim, ...) have no result
        require(result.isJsonObject(), "recipe result is an item stack object: " + file);
        require(result.getAsJsonObject().has("id"), "recipe result uses \"id\": " + file);
        require(!result.getAsJsonObject().has("item"), "recipe result has no legacy \"item\": " + file);
    }

    private static void checkPredicates(Path file, JsonElement element) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(child -> checkPredicates(file, child));
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("condition") && "minecraft:match_tool".equals(object.get("condition").getAsString())) {
                for (String key : object.getAsJsonObject("predicate").keySet()) {
                    require(!LEGACY_ITEM_PREDICATE_KEYS.contains(key), "legacy match_tool key \"" + key + "\": " + file);
                }
            }
            object.entrySet().forEach(entry -> checkPredicates(file, entry.getValue()));
        }
    }

    private static List<Path> jsonFiles(Path root) throws IOException {
        if (!Files.isDirectory(root)) return List.of();
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(path -> path.toString().endsWith(".json")).sorted().toList();
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }
}
