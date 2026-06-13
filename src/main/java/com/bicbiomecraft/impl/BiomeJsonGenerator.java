package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates the 36 biome JSON files for 1.19.3+ data-driven biomes.
 *
 * On 1.18.2 the biomes were built in code by ParameterizedBiome.buildBiome() and
 * registered via RegistryEvent.Register<Biome>. On 1.19.3+ the biome registry is a
 * per-world datapack registry (BuiltInRegistries has no BIOME entry; RegisterEvent
 * never fires for biomes), so biomes must ship as JSON in
 * data/bicbiomecraft/worldgen/biome/.
 *
 * This generator emits EXACTLY the values ParameterizedBiome.buildBiome() used on
 * 1.18.2 (traceability):
 *   - has_precipitation: SNOW if (enableSnow || temp < 0.15), NONE if disableRain,
 *     else RAIN  ->  hasPrecip = enableSnow || temp < 0.15 || !disableRain
 *   - temperature / downfall from BiomeDefinition
 *   - effects: waterColor 4159204, waterFogColor 329011, fogColor 12638463,
 *     skyColor = vanilla temperature-derived HSV formula,
 *     grassColorOverride = grassColor (0x99FFFF when -1),
 *     foliageColorOverride = grass scaled by 0.90
 *   - spawners from monster/creature/waterCreature spawn lists
 *     (bicbiome: -> bicbiomecraft:, zombie_pigman -> zombified_piglin)
 *   - generation settings empty (zone features are injected via Forge
 *     biome modifiers; carvers were never added on 1.18.2 either)
 *
 * Pure Java — no Minecraft imports (Mth.hsvToRgb reimplemented verbatim) so it can
 * run standalone against the data layer:
 *   java -cp <classes> com.bicbiomecraft.impl.BiomeJsonGenerator [outputDir]
 * Default outputDir: src/main/resources
 *
 * Two delivery modes:
 *   - generateEntries(): in-memory Map of resource-root-relative path -> JSON text.
 *     Consumed by RuntimeDataPack so the running mod serves freshly generated
 *     biome data at every startup (the data layer is the runtime source of truth;
 *     no committed JSON files that could drift).
 *   - generate(Path): writes the same entries to disk (standalone/inspection mode).
 */
public final class BiomeJsonGenerator {

    private static final String BIOME_DIR = "data/bicbiomecraft/worldgen/biome";
    /** Tag gating the zone-feature biome modifiers — derives from the same definitions. */
    private static final String ZONE_TAG_PATH = "data/bicbiomecraft/tags/worldgen/biome/has_zone_features.json";
    private static final String MOD_ID = "bicbiomecraft";

    private BiomeJsonGenerator() {}

    /**
     * Generates all data-pack entries from BiomeDefinitions, in memory.
     *
     * @return ordered map of resource-root-relative path (e.g.
     *         "data/bicbiomecraft/worldgen/biome/tung_base_surface.json") -> JSON text.
     *         Contains the 36 biome JSONs plus the has_zone_features biome tag.
     */
    public static Map<String, String> generateEntries() {
        Map<String, String> entries = new LinkedHashMap<>();
        List<String> zoneTagValues = new ArrayList<>();

        for (BiomeDefinition def : BiomeDefinitions.REGISTERED_ARCHETYPES) {
            BiomeType type = def.type();
            String baseName = def.id().replace("bicbiome:", "");

            String baseRegName = baseName + "_" + type.baseProfile().id();
            entries.put(BIOME_DIR + "/" + baseRegName + ".json", biomeJson(def));
            zoneTagValues.add(MOD_ID + ":" + baseRegName);

            if (type.hillsProfile() != null && hasHillsProfile(def)) {
                String hillsRegName = baseName + "_" + type.hillsProfile().id();
                entries.put(BIOME_DIR + "/" + hillsRegName + ".json", biomeJson(def));
                zoneTagValues.add(MOD_ID + ":" + hillsRegName);
            }
        }

        entries.put(ZONE_TAG_PATH, tagJson(zoneTagValues));
        return entries;
    }

    /** Number of biome JSON entries in a generateEntries() result (excludes tags). */
    public static int countBiomeEntries(Map<String, String> entries) {
        int n = 0;
        for (String path : entries.keySet()) {
            if (path.startsWith(BIOME_DIR + "/")) n++;
        }
        return n;
    }

    public static int generate(Path resourceRoot) throws IOException {
        int written = 0;
        for (Map.Entry<String, String> entry : generateEntries().entrySet()) {
            Path target = resourceRoot.resolve(entry.getKey());
            Files.createDirectories(target.getParent());
            Files.writeString(target, entry.getValue());
            written++;
        }
        return written;
    }

    private static String tagJson(List<String> values) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"replace\": false,\n");
        sb.append("  \"values\": [\n");
        for (int i = 0; i < values.size(); i++) {
            sb.append("    \"").append(values.get(i)).append("\"");
            if (i < values.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    private static String biomeJson(BiomeDefinition def) {
        // ParameterizedBiome.buildBiome (1.18.2): SNOW if enableSnow||temp<0.15,
        // NONE if disableRain, else RAIN.
        boolean hasPrecipitation = def.enableSnow() || def.temperature() < 0.15f || !def.disableRain();
        int grassColor = def.grassColor() != -1 ? def.grassColor() : 0x99FFFF;
        int foliageColor = scaleColor(grassColor, 0.90);
        int skyColor = getSkyColor(def.temperature());

        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"has_precipitation\": ").append(hasPrecipitation).append(",\n");
        sb.append("  \"temperature\": ").append(floatStr(def.temperature())).append(",\n");
        sb.append("  \"downfall\": ").append(floatStr(def.rainfall())).append(",\n");
        sb.append("  \"effects\": {\n");
        sb.append("    \"fog_color\": 12638463,\n");
        sb.append("    \"water_color\": 4159204,\n");
        sb.append("    \"water_fog_color\": 329011,\n");
        sb.append("    \"sky_color\": ").append(skyColor).append(",\n");
        sb.append("    \"grass_color\": ").append(grassColor).append(",\n");
        sb.append("    \"foliage_color\": ").append(foliageColor).append("\n");
        sb.append("  },\n");
        sb.append("  \"carvers\": {},\n");
        sb.append("  \"features\": [],\n");
        sb.append("  \"spawners\": {\n");
        sb.append("    \"monster\": ").append(spawnList(def.monsterSpawns())).append(",\n");
        sb.append("    \"creature\": ").append(spawnList(def.creatureSpawns())).append(",\n");
        sb.append("    \"ambient\": [],\n");
        sb.append("    \"axolotls\": [],\n");
        sb.append("    \"underground_water_creature\": [],\n");
        sb.append("    \"water_creature\": ").append(spawnList(def.waterCreatureSpawns())).append(",\n");
        sb.append("    \"water_ambient\": [],\n");
        sb.append("    \"misc\": []\n");
        sb.append("  },\n");
        sb.append("  \"spawn_costs\": {}\n");
        sb.append("}\n");
        return sb.toString();
    }

    private static String spawnList(List<BiomeDefinition.SpawnEntry> entries) {
        if (entries == null || entries.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < entries.size(); i++) {
            BiomeDefinition.SpawnEntry e = entries.get(i);
            sb.append("      {\"type\": \"").append(remapEntityId(e.entityId()))
              .append("\", \"weight\": ").append(e.weight())
              .append(", \"minCount\": ").append(e.minGroupSize())
              .append(", \"maxCount\": ").append(e.maxGroupSize()).append("}");
            if (i < entries.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("    ]");
        return sb.toString();
    }

    /** Same remaps as ParameterizedBiome.resolveEntityType on 1.18.2. */
    private static String remapEntityId(String entityId) {
        if ("minecraft:zombie_pigman".equals(entityId)) return "minecraft:zombified_piglin";
        if (entityId.startsWith("bicbiome:")) return "bicbiomecraft:" + entityId.substring("bicbiome:".length());
        return entityId;
    }

    /** ParameterizedBiome.getSkyColor — vanilla OverworldBiomes.calculateSkyColor. */
    private static int getSkyColor(float temperature) {
        float t = temperature / 3.0F;
        t = Math.max(-1.0F, Math.min(1.0F, t));
        return hsvToRgb(0.62222224F - t * 0.05F, 0.5F + t * 0.1F, 1.0F);
    }

    /** Verbatim reimplementation of net.minecraft.util.Mth.hsvToRgb. */
    private static int hsvToRgb(float hue, float saturation, float value) {
        int i = (int) (hue * 6.0F) % 6;
        float f = hue * 6.0F - (float) i;
        float f1 = value * (1.0F - saturation);
        float f2 = value * (1.0F - f * saturation);
        float f3 = value * (1.0F - (1.0F - f) * saturation);
        float r, g, b;
        switch (i) {
            case 0: r = value; g = f3; b = f1; break;
            case 1: r = f2; g = value; b = f1; break;
            case 2: r = f1; g = value; b = f3; break;
            case 3: r = f1; g = f2; b = value; break;
            case 4: r = f3; g = f1; b = value; break;
            case 5: r = value; g = f1; b = f2; break;
            default: throw new IllegalStateException("HSV out of range");
        }
        int j = clamp((int) (r * 255.0F), 0, 255);
        int k = clamp((int) (g * 255.0F), 0, 255);
        int l = clamp((int) (b * 255.0F), 0, 255);
        return j << 16 | k << 8 | l;
    }

    private static int clamp(int v, int min, int max) { return v < min ? min : (v > max ? max : v); }

    /** ParameterizedBiome.scaleColor. */
    private static int scaleColor(int color, double factor) {
        int r = Math.min(255, Math.max(0, (int) (((color >> 16) & 0xFF) * factor)));
        int g = Math.min(255, Math.max(0, (int) (((color >> 8) & 0xFF) * factor)));
        int b = Math.min(255, Math.max(0, (int) ((color & 0xFF) * factor)));
        return (r << 16) | (g << 8) | b;
    }

    private static String floatStr(float f) {
        if (f == Math.floor(f) && !Float.isInfinite(f)) return String.format(java.util.Locale.ROOT, "%.1f", f);
        return Float.toString(f);
    }

    private static boolean hasHillsProfile(BiomeDefinition def) {
        String[] profiles = def.terrainProfileIds();
        if (profiles == null) return false;
        for (String p : profiles) {
            if ("hills".equals(p)) return true;
        }
        return false;
    }

    public static void main(String[] args) throws IOException {
        String resourceDir = args.length > 0 ? args[0] : "src/main/resources";
        Path resourceRoot = Paths.get(resourceDir);
        int count = generate(resourceRoot);
        System.out.println("[BiomeJsonGenerator] Wrote " + count + " JSON files (biomes + zone tag) under "
            + resourceRoot);
    }
}
