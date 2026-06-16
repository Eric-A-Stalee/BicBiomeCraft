package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import com.bicbiomecraft.data.ZoneType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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
        // Tinted tree blocks: leaf, log, sapling models that reference vanilla
        // textures with tintindex applied by the BlockColor handler at render time.
        // These replace the Forge TintedBlockModelLoader which dynamically bakes
        // vanilla models with tintindex=0.
        generateTintedTreeEntries(entries);
        return entries;
    }

    /**
     * Generates blockstate, block model, and item model JSONs for all tinted
     * tree blocks (leaf, log, sapling). Each tinted tree definition has a
     * vanillaTreeType ("oak", "birch", "spruce", "acacia") that determines
     * which vanilla textures to reference.
     */
    private static void generateTintedTreeEntries(Map<String, String> entries) {
        Set<String> handledLogs = new HashSet<>();
        Set<String> handledLeaves = new HashSet<>();
        Set<String> handledSaplings = new HashSet<>();

        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            if (!tree.isTinted()) continue;
            String vanillaType = tree.vanillaTreeType();
            if (vanillaType == null) vanillaType = "oak";

            // Leaf
            if (tree.leafBlockId() != null && handledLeaves.add(tree.leafBlockId())) {
                String leafName = tree.leafBlockId().replace("bicbiome:", "");
                entries.put("assets/" + MOD_ID + "/blockstates/" + leafName + ".json",
                    tintedLeafBlockstateJson(leafName));
                entries.put("assets/" + MOD_ID + "/models/block/" + leafName + ".json",
                    tintedLeafBlockModelJson(vanillaType));
                entries.put("assets/" + MOD_ID + "/models/item/" + leafName + ".json",
                    tintedLeafItemModelJson(leafName));
            }

            // Log
            if (tree.logBlockId() != null && handledLogs.add(tree.logBlockId())) {
                String logName = tree.logBlockId().replace("bicbiome:", "");
                entries.put("assets/" + MOD_ID + "/blockstates/" + logName + ".json",
                    tintedLogBlockstateJson(logName));
                entries.put("assets/" + MOD_ID + "/models/block/" + logName + ".json",
                    tintedLogBlockModelJson(vanillaType));
                entries.put("assets/" + MOD_ID + "/models/block/" + logName + "_horizontal.json",
                    tintedLogHorizontalBlockModelJson(vanillaType));
                entries.put("assets/" + MOD_ID + "/models/item/" + logName + ".json",
                    tintedLogItemModelJson(logName));
            }

            // Sapling
            if (tree.saplingId() != null && handledSaplings.add(tree.saplingId())) {
                String sapName = tree.saplingId().replace("bicbiome:", "");
                entries.put("assets/" + MOD_ID + "/blockstates/" + sapName + ".json",
                    tintedSaplingBlockstateJson(sapName));
                entries.put("assets/" + MOD_ID + "/models/block/" + sapName + ".json",
                    tintedSaplingBlockModelJson(vanillaType));
                entries.put("assets/" + MOD_ID + "/models/item/" + sapName + ".json",
                    tintedSaplingItemModelJson(vanillaType));
            }
        }
    }

    private static String tintedLeafBlockstateJson(String leafName) {
        return "{\"variants\":{\"\":{\"model\":\"" + MOD_ID + ":block/" + leafName + "\"}}}\n";
    }

    private static String tintedLeafBlockModelJson(String vanillaType) {
        return "{\n"
            + "    \"parent\": \"minecraft:block/leaves\",\n"
            + "    \"textures\": {\n"
            + "        \"all\": \"minecraft:block/" + vanillaType + "_leaves\"\n"
            + "    }\n"
            + "}\n";
    }

    private static String tintedLeafItemModelJson(String leafName) {
        return "{\"parent\":\"" + MOD_ID + ":block/" + leafName + "\"}\n";
    }

    private static String tintedLogBlockstateJson(String logName) {
        return "{\n"
            + "    \"variants\": {\n"
            + "        \"axis=x\": {\"model\": \"" + MOD_ID + ":block/" + logName + "_horizontal\", \"x\": 90, \"y\": 90},\n"
            + "        \"axis=y\": {\"model\": \"" + MOD_ID + ":block/" + logName + "\"},\n"
            + "        \"axis=z\": {\"model\": \"" + MOD_ID + ":block/" + logName + "_horizontal\", \"x\": 90}\n"
            + "    }\n"
            + "}\n";
    }

    private static String tintedLogBlockModelJson(String vanillaType) {
        // cube_column parent does NOT include tintindex on its element faces, so
        // the BlockColor handler is never called and logs render untinted.
        // Use explicit elements with tintindex=0 on all faces instead.
        return "{\n"
            + "    \"textures\": {\n"
            + "        \"end\": \"minecraft:block/" + vanillaType + "_log_top\",\n"
            + "        \"side\": \"minecraft:block/" + vanillaType + "_log\",\n"
            + "        \"particle\": \"minecraft:block/" + vanillaType + "_log\"\n"
            + "    },\n"
            + "    \"elements\": [{\n"
            + "        \"from\": [0, 0, 0],\n"
            + "        \"to\": [16, 16, 16],\n"
            + "        \"faces\": {\n"
            + "            \"down\":  {\"texture\": \"#end\",  \"cullface\": \"down\",  \"tintindex\": 0},\n"
            + "            \"up\":    {\"texture\": \"#end\",  \"cullface\": \"up\",    \"tintindex\": 0},\n"
            + "            \"north\": {\"texture\": \"#side\", \"cullface\": \"north\", \"tintindex\": 0},\n"
            + "            \"south\": {\"texture\": \"#side\", \"cullface\": \"south\", \"tintindex\": 0},\n"
            + "            \"west\":  {\"texture\": \"#side\", \"cullface\": \"west\",  \"tintindex\": 0},\n"
            + "            \"east\":  {\"texture\": \"#side\", \"cullface\": \"east\",  \"tintindex\": 0}\n"
            + "        }\n"
            + "    }]\n"
            + "}\n";
    }

    private static String tintedLogHorizontalBlockModelJson(String vanillaType) {
        // Horizontal variant: end faces go on N/S, side faces go on E/W/top/bottom.
        // West/east side faces use rotation=90 so the grain runs along the log axis.
        return "{\n"
            + "    \"textures\": {\n"
            + "        \"end\": \"minecraft:block/" + vanillaType + "_log_top\",\n"
            + "        \"side\": \"minecraft:block/" + vanillaType + "_log\",\n"
            + "        \"particle\": \"minecraft:block/" + vanillaType + "_log\"\n"
            + "    },\n"
            + "    \"elements\": [{\n"
            + "        \"from\": [0, 0, 0],\n"
            + "        \"to\": [16, 16, 16],\n"
            + "        \"faces\": {\n"
            + "            \"down\":  {\"texture\": \"#side\", \"cullface\": \"down\",  \"tintindex\": 0},\n"
            + "            \"up\":    {\"texture\": \"#side\", \"cullface\": \"up\",    \"tintindex\": 0},\n"
            + "            \"north\": {\"texture\": \"#end\",  \"cullface\": \"north\", \"tintindex\": 0},\n"
            + "            \"south\": {\"texture\": \"#end\",  \"cullface\": \"south\", \"tintindex\": 0},\n"
            + "            \"west\":  {\"texture\": \"#side\", \"cullface\": \"west\",  \"tintindex\": 0, \"rotation\": 90},\n"
            + "            \"east\":  {\"texture\": \"#side\", \"cullface\": \"east\",  \"tintindex\": 0, \"rotation\": 90}\n"
            + "        }\n"
            + "    }]\n"
            + "}\n";
    }

    private static String tintedLogItemModelJson(String logName) {
        return "{\"parent\":\"" + MOD_ID + ":block/" + logName + "\"}\n";
    }

    private static String tintedSaplingBlockstateJson(String sapName) {
        // ParameterizedSaplingBlock extends BushBlock (not SaplingBlock), so it
        // has no 'stage' blockstate property -- use empty variant key.
        return "{\"variants\":{\"\":{\"model\":\"" + MOD_ID + ":block/" + sapName + "\"}}}\n";
    }

    private static String tintedSaplingBlockModelJson(String vanillaType) {
        return "{\n"
            + "    \"parent\": \"minecraft:block/cross\",\n"
            + "    \"textures\": {\n"
            + "        \"cross\": \"minecraft:block/" + vanillaType + "_sapling\"\n"
            + "    }\n"
            + "}\n";
    }

    private static String tintedSaplingItemModelJson(String vanillaType) {
        return "{\n"
            + "    \"parent\": \"minecraft:item/generated\",\n"
            + "    \"textures\": {\n"
            + "        \"layer0\": \"minecraft:block/" + vanillaType + "_sapling\"\n"
            + "    }\n"
            + "}\n";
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
