package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.*;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagFile;
import net.minecraft.tags.TagLoader;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.*;

/** Pure-data, generated-resource and actual NeoForge tag-merging checks. No server launch. */
public final class BiomeClassificationTest {
    private static int checks;
    private static final Set<String> MODS = Set.of("betterdungeons", "repurposed_structures", "block_factorys_bosses", "dungeons_arise");

    public static void main(String[] args) throws Exception {
        var variants = RegisteredBiomeVariants.all();
        require(variants.size() == 36, "36 actual registered variants");
        var ids = new TreeSet<String>();
        for (var variant : variants) {
            require(ids.add(variant.id()), "unique registry ID");
            var c = variant.definition().classification(variant.profile());
            require(c.has(BiomeTrait.OVERWORLD), "Overworld identity " + variant.id());
            require(c.traits().stream().filter(t -> t == BiomeTrait.HOT || t == BiomeTrait.COLD || t == BiomeTrait.TEMPERATE).count() == 1,
                "one actual-temperature class " + variant.id());
        }
        String[] expected = {
            "tung_base", "tung_jungle", "tung_mega_jungle", "tung_sforest", "tung_gswamp", "tung_ghills", "tung_tmountain",
            "tung_dmountain", "tung_pillar", "tung_triangle", "tung_death", "tung_fisland", "tung_meadow", "tung_savanna",
            "tung_wland", "tung_glacier", "tung_rainforest", "sall_trees", "swinter"
        };
        require(Arrays.stream(expected).allMatch(name -> variants.stream().anyMatch(v -> v.definition().id().equals("bicbiome:" + name))), "all19 archetypes");
        var c = BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.FOREST);
        try { c.traits().clear(); throw new AssertionError("mutable traits"); } catch (UnsupportedOperationException expectedException) { checks++; }
        BiomeTrait[] input = {BiomeTrait.OVERWORLD};
        var copied = BiomeClassification.of(input); input[0] = BiomeTrait.DEAD;
        require(copied.has(BiomeTrait.OVERWORLD) && !copied.has(BiomeTrait.DEAD), "defensive array copy");
        require(c.with(BiomeTrait.WET).has(BiomeTrait.WET) && !c.has(BiomeTrait.WET), "immutable with");
        for (float t : new float[]{0.49f, 0.5f, 0.8f, 0.81f}) {
            require(c.atTemperature(t).has(t < 0.5f ? BiomeTrait.COLD : t > 0.8f ? BiomeTrait.HOT : BiomeTrait.TEMPERATE), "documented temperature boundary");
        }
        require(BiomeDefinitions.TUNG_TMOUNTAIN.classification().has(BiomeTrait.HOT), "hot mountain despite cool placement");
        require(BiomeDefinitions.TUNG_GLACIER.classification().has(BiomeTrait.ICY), "ice-bearing glacier");
        require(BiomeDefinitions.SWINTER.classification().has(BiomeTrait.FOREST), "winter forest not plains");
        require(!BiomeDefinitions.SWINTER.classification().has(BiomeTrait.PLAINS), "no snowy-plains proxy");
        require(!BiomeDefinitions.TUNG_DEATH.classification().has(BiomeTrait.WET), "rain-disabled death not wet despite rainfall3");
        require(BiomeDefinitions.TUNG_SLAND.classification().has(BiomeTrait.WASTELAND)
            && !BiomeDefinitions.TUNG_SLAND.classification().has(BiomeTrait.PLAINS), "definition override replaces archetype ecology");
        require(BiomeDefinitions.TUNG_GSWAMP.classification(TerrainProfile.HILLS_GENTLE).has(BiomeTrait.GENTLE_RELIEF), "gentle variant metadata");
        require(!BiomeDefinitions.TUNG_GSWAMP.classification(TerrainProfile.HILLS_GENTLE).has(BiomeTrait.HILL), "gentle swamp not Extreme Hills");
        require(BiomeDefinitions.TUNG_TMOUNTAIN.classification(TerrainProfile.HILLS_DRAMATIC).has(BiomeTrait.DRAMATIC_RELIEF), "dramatic variant");
        require(BiomeDefinitions.TUNG_FISLAND.classification(TerrainProfile.ISLAND).has(BiomeTrait.ISLAND), "island variant");
        require(BiomeDefinitions.SALL_TREES.classification(TerrainProfile.HILLS_JUNGLE).has(BiomeTrait.FOREST)
            && !BiomeDefinitions.SALL_TREES.classification(TerrainProfile.HILLS_JUNGLE).has(BiomeTrait.JUNGLE), "profile not ecology");
        for (TerrainProfile profile : TerrainProfile.ALL) c.forTerrain(profile);

        Map<String, String> general = BiomeClassificationTagGenerator.generateEntries(mod -> false);
        Map<String, String> integrated = BiomeClassificationTagGenerator.generateEntries(MODS::contains);
        require(general.equals(BiomeClassificationTagGenerator.generateEntries(mod -> false)), "deterministic tags");
        require(integrated.equals(BiomeClassificationTagGenerator.generateEntries(MODS::contains)), "deterministic adapters");
        require(general.keySet().stream().noneMatch(p -> p.startsWith("data/repurposed_structures/") || p.startsWith("data/betterdungeons/")
            || p.startsWith("data/block_factorys_bosses/") || p.startsWith("data/dungeons_arise/")), "absent mods receive no adapters");
        require(integrated.keySet().stream().noneMatch(p -> p.contains("is_nether") || p.contains("is_end") || p.contains("is_ocean")
            || p.contains("is_beach") || p.contains("is_birch_forest") || p.contains("is_snowy_plains") || p.contains("yeti_hideout")
            || p.contains("underworld_arena") || p.contains("kraken_ship")), "negative identity and structure mappings");
        require(values(general, "minecraft:is_overworld").equals(ids), "complete Overworld membership");
        require(values(general, "c:is_plains").size() == 4, "grassland/meadow only");
        require(values(general, "minecraft:is_forest").size() == 10, "five forest archetypes");
        require(values(general, "minecraft:is_jungle").size() == 6, "three jungle archetypes");
        require(values(general, "minecraft:is_mountain").size() == 4, "two mountain archetypes");
        require(values(general, "minecraft:is_hill").size() == 2, "only explicit HILLS family");
        require(values(general, "c:is_icy").size() == 2 && values(general, "c:is_snowy").size() == 4, "glacier/winter distinction");
        require(values(integrated, "betterdungeons:has_structure/small_dungeon").size() == 32, "deliberate dungeon adapter exclusions");
        require(values(integrated, "repurposed_structures:collections/regular_forests").size() == 2, "narrow temperate forest adapter");
        require(values(integrated, "repurposed_structures:collections/snowy_forests").size() == 2, "snowy forest adapter");
        require(values(integrated, "block_factorys_bosses:sandworm_nest").size() == 2, "desert sandworm adapter");
        require(values(integrated, "block_factorys_bosses:dragon_tower").size() == 16, "reviewed dragon habitats");
        require(values(integrated, "dungeons_arise:has_structure/giant_mushroom_biomes").size() == 4, "open-land adapter");
        Map<String, String> resources = new LinkedHashMap<>(integrated);
        resources.putAll(StructureTagGenerator.generateEntries());
        for (var resource : resources.entrySet()) {
            var json = JsonParser.parseString(resource.getValue()).getAsJsonObject();
            require(!json.get("replace").getAsBoolean(), "additive " + resource.getKey());
            Set<String> values = new TreeSet<>();
            for (var element : json.getAsJsonArray("values")) {
                String id = element.getAsString();
                require(ids.contains(id) && values.add(id), "only unique real BBC IDs");
            }
            if (json.has("remove")) for (var element : json.getAsJsonArray("remove")) {
                require(ids.contains(element.getAsString()) && !values.contains(element.getAsString()), "only excluded own IDs removed");
            }
        }
        actualTagLoader(resources, variants);
        if (args.length == 1) compareBaseline(Path.of(args[0]));
        else if (args.length == 0) System.out.println("Original-jar parity not requested; supply classificationBaselineJar to execute it.");
        else throw new IllegalArgumentException("Expected at most one original BBC jar path");
        System.out.println("BiomeClassificationTest PASS: " + checks + " checks; no server/game launch");
    }

    private static Set<String> values(Map<String, String> entries, String tag) {
        Set<String> values = new TreeSet<>();
        for (var element : JsonParser.parseString(entries.get(BiomeTagJson.path(tag))).getAsJsonObject().getAsJsonArray("values")) {
            values.add(element.getAsString());
        }
        return values;
    }

    private static void actualTagLoader(Map<String, String> resources, List<RegisteredBiomeVariants.Variant> variants) {
        Map<ResourceLocation, List<TagLoader.EntryWithSource>> raw = new HashMap<>();
        // Simulate broad inheritance including a foreign member; real NeoForge removal semantics must preserve it.
        for (StructureAffinity affinity : StructureAffinity.values()) {
            var entries = new ArrayList<TagLoader.EntryWithSource>();
            for (var variant : variants) entries.add(new TagLoader.EntryWithSource(TagEntry.element(ResourceLocation.parse(variant.id())), "base"));
            entries.add(new TagLoader.EntryWithSource(TagEntry.element(ResourceLocation.parse("minecraft:plains")), "base"));
            raw.put(ResourceLocation.parse("minecraft:has_structure/" + affinity.tagFilename()), entries);
        }
        for (var resource : resources.entrySet()) {
            String[] parts = resource.getKey().split("/", 5);
            String path = parts[4].substring("biome/".length(), parts[4].length() - ".json".length());
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(parts[1], path);
            TagFile file = TagFile.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(resource.getValue())).getOrThrow();
            var entries = raw.computeIfAbsent(id, unused -> new ArrayList<>());
            if (file.replace()) entries.clear();
            file.entries().forEach(entry -> entries.add(new TagLoader.EntryWithSource(entry, "BBC")));
            var json = JsonParser.parseString(resource.getValue()).getAsJsonObject();
            if (json.has("remove")) json.getAsJsonArray("remove").forEach(entry -> entries.add(new TagLoader.EntryWithSource(
                TagEntry.optionalElement(ResourceLocation.parse(entry.getAsString())), "BBC", true)));
        }
        var loader = new TagLoader<String>(id -> Optional.of(id.toString()), "tags/worldgen/biome");
        Map<ResourceLocation, Collection<String>> resolved = loader.build(raw);
        for (StructureAffinity affinity : StructureAffinity.values()) {
            var members = resolved.get(ResourceLocation.parse("minecraft:has_structure/" + affinity.tagFilename()));
            require(members != null && members.contains("minecraft:plains"), "foreign member preserved");
            for (var variant : variants) require(members.contains(variant.id()) == variant.definition().type().structureAffinities().contains(affinity),
                "effective affinity " + affinity + " " + variant.id());
        }
    }

    private static void compareBaseline(Path jar) throws Exception {
        try (URLClassLoader baseline = new URLClassLoader(new java.net.URL[]{jar.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            Class<?> oldDefinitions = baseline.loadClass("com.bicbiomecraft.data.BiomeDefinitions");
            Object oldForest = oldDefinitions.getField("TUNG_SFOREST").get(null);
            Field temperature = oldForest.getClass().getDeclaredField("temperature");
            temperature.setAccessible(true);
            require(temperature.getFloat(oldForest) == 0.0f && BiomeDefinitions.TUNG_SFOREST.temperature() == 0.5f,
                "explicit approved installed/source forest-temperature delta");
            // User approved the existing June V7.0 correction on September29. Normalize ONLY
            // this field in the isolated baseline loader before demanding all other data/JSON parity.
            temperature.setFloat(oldForest, 0.5f);
            System.out.println("Approved baseline delta: TUNG_SFOREST temperature 0.0 -> 0.5 and derived sky colour; all other values must match.");
            Class<?> oldGenerator = baseline.loadClass("com.bicbiomecraft.impl.BiomeJsonGenerator");
            @SuppressWarnings("unchecked")
            Map<String, String> oldEntries = (Map<String, String>) oldGenerator.getMethod("generateEntries").invoke(null);
            Map<String, String> currentEntries = BiomeJsonGenerator.generateEntries();
            for (String path : oldEntries.keySet()) {
                if (!Objects.equals(oldEntries.get(path), currentEntries.get(path))) {
                    System.out.println("JSON parity mismatch: " + path + "\nBASELINE:\n" + oldEntries.get(path) + "\nCURRENT:\n" + currentEntries.get(path));
                    break;
                }
            }
            require(oldEntries.equals(currentEntries), "biome JSONs and zone tag byte-identical except approved forest temperature/sky delta");
            require(snapshot(oldDefinitions.getField("ALL").get(null)).equals(snapshot(BiomeDefinitions.ALL)), "all original definition fields unchanged");
            require(snapshot(oldDefinitions.getField("REGISTERED_ARCHETYPES").get(null)).equals(snapshot(BiomeDefinitions.REGISTERED_ARCHETYPES)), "registered definitions unchanged");
            Class<?> oldType = baseline.loadClass("com.bicbiomecraft.data.BiomeType");
            for (BiomeType type : BiomeType.values()) {
                Object old = oldType.getField(type.name()).get(null);
                require(fields(old).equals(fields(type)), "all original archetype fields unchanged " + type);
            }
            require(snapshot(baseline.loadClass("com.bicbiomecraft.data.TerrainProfile").getField("ALL").get(null)).equals(snapshot(TerrainProfile.ALL)), "terrain values unchanged");
        }
    }

    private static Object snapshot(Object value) throws Exception {
        if (value == null || value instanceof Number || value instanceof Boolean || value instanceof String) return value;
        if (value instanceof Enum<?> e) return e.name();
        if (value.getClass().isArray()) {
            List<Object> result = new ArrayList<>();
            for (int i = 0; i < Array.getLength(value); i++) result.add(snapshot(Array.get(value, i)));
            return result;
        }
        if (value instanceof Collection<?> collection) {
            List<Object> result = new ArrayList<>();
            for (Object element : collection) result.add(snapshot(element));
            return result;
        }
        return fields(value);
    }

    private static Map<String, Object> fields(Object value) throws Exception {
        Map<String, Object> result = new TreeMap<>();
        for (Field field : value.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic() || field.getName().equals("classificationOverride")) continue;
            field.setAccessible(true);
            result.put(field.getName(), snapshot(field.get(value)));
        }
        return result;
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        checks++;
    }
}
