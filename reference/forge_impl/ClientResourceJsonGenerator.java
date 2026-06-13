package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Generates the client resource JSONs (blockstates + item models) for the 8
 * per-zone tinted grass blocks (ParameterizedGrassBlock variants).
 *
 * These JSONs only ever point at the VANILLA grass block models (the per-zone
 * color comes from the BlockColor handler / MaterialColor, not from textures),
 * so they are pure boilerplate derived from the zone list. Shipping them as
 * committed files would drift whenever the grass-zone set changes; instead they
 * are generated at runtime from the same data layer that drives block
 * registration (ZoneType), exactly like BiomeJsonGenerator does for biome data.
 *
 * The generated text is byte-identical to the static files this generator
 * replaced (assets/bicbiomecraft/blockstates/<zone>_grass_block.json and
 * assets/bicbiomecraft/models/item/<zone>_grass_block.json, removed in the same
 * commit that introduced this class).
 *
 * Pure Java — no Minecraft imports — so it can run standalone:
 *   java -cp <classes> com.bicbiomecraft.impl.ClientResourceJsonGenerator [outputDir]
 * Default outputDir: src/main/resources
 *
 * Two delivery modes (same pattern as BiomeJsonGenerator):
 *   - generateEntries(): in-memory Map of resource-root-relative path -> JSON
 *     text, consumed by RuntimeDataPack's CLIENT_RESOURCES pack.
 *   - generate(Path): writes the same entries to disk (standalone/inspection).
 */
public final class ClientResourceJsonGenerator {

    private static final String MOD_ID = "bicbiomecraft";

    private ClientResourceJsonGenerator() {}

    /**
     * The zones that get tinted grass blocks, derived from the data layer:
     * non-hybrid zones whose surface is the canonical "bicbiome:tung_grass".
     * Yields exactly the set registered by ModBlocks.registerTintedGrassBlocks
     * (TUNG, PURPLE, WHITE, YELLOW, BLUE, GREEN, ORANGE, RED — hybrids share
     * the TUNG block; exotic zones have non-grass surfaces).
     */
    private static boolean hasTintedGrassBlock(ZoneType zone) {
        return !zone.isHybrid() && "bicbiome:tung_grass".equals(zone.surfaceBlock());
    }

    /**
     * Generates all client resource entries, in memory.
     *
     * @return ordered map of resource-root-relative path (e.g.
     *         "assets/bicbiomecraft/blockstates/blue_grass_block.json") -> JSON text.
     */
    public static Map<String, String> generateEntries() {
        Map<String, String> entries = new LinkedHashMap<>();
        for (ZoneType zone : ZoneType.values()) {
            if (!hasTintedGrassBlock(zone)) continue;
            String name = zone.name().toLowerCase(Locale.ROOT) + "_grass_block";
            entries.put("assets/" + MOD_ID + "/blockstates/" + name + ".json", grassBlockstateJson());
            entries.put("assets/" + MOD_ID + "/models/item/" + name + ".json", grassItemModelJson());
        }
        return entries;
    }

    /**
     * Blockstate: delegate both snowy variants to the vanilla grass block models.
     * The zone tint is applied by the BlockColor handler at render time.
     */
    private static String grassBlockstateJson() {
        return "{\n"
            + "    \"variants\": {\n"
            + "        \"snowy=false\": {\n"
            + "            \"model\": \"minecraft:block/grass_block\"\n"
            + "        },\n"
            + "        \"snowy=true\": {\n"
            + "            \"model\": \"minecraft:block/grass_block_snow\"\n"
            + "        }\n"
            + "    }\n"
            + "}\n";
    }

    /** Item model: vanilla grass block model; ItemColors applies the zone tint. */
    private static String grassItemModelJson() {
        return "{\n"
            + "    \"parent\": \"minecraft:block/grass_block\"\n"
            + "}\n";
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

    public static void main(String[] args) throws IOException {
        String resourceDir = args.length > 0 ? args[0] : "src/main/resources";
        Path resourceRoot = Paths.get(resourceDir);
        int count = generate(resourceRoot);
        System.out.println("[ClientResourceJsonGenerator] Wrote " + count
            + " JSON files (tinted grass blockstates + item models) under " + resourceRoot);
    }
}
