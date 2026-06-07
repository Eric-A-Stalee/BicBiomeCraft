package com.bicbiomecraft.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.*;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Dynamic model generator for tinted vanilla tree blocks.
 *
 * Migrated from 1.15.2 to 1.16.5:
 * - Vector3f moved from net.minecraft.client.renderer to net.minecraft.util.math.vector
 * - AtlasTexture.LOCATION_BLOCKS_TEXTURE -> AtlasTexture.LOCATION_BLOCKS
 * - ModelManager.getAtlasTexture() -> ModelManager.getAtlas()
 * - All other APIs (ModelBakeEvent, FaceBakery, SimpleBakedModel, BlockPartFace,
 *   BlockFaceUV, ModelRotation) are unchanged.
 *
 * On each model bake (startup + resource reload), iterates all tinted blocks,
 * builds IBakedModel instances using FaceBakery, and injects them into the registry.
 *
 * This approach:
 * - Generates models at the right lifecycle point (after textures are stitched)
 * - Regenerates on texture pack changes (ModelBakeEvent fires on reload)
 * - Requires ZERO JSON model/blockstate files for tinted blocks
 * - Uses tintindex=0 on all faces so IBlockColor applies zone tint at render time
 *
 * Block types generated:
 * - Logs: cube_column shape with vanilla log side/top textures + tintindex
 * - Leaves: cube_all shape with vanilla leaf texture + tintindex
 * - Saplings: cross shape with vanilla sapling texture + tintindex
 *
 * For log blocks, axis rotation variants (axis=x, axis=y, axis=z) are generated
 * as separate baked models with rotated UV coordinates.
 */
public class TintedBlockModelLoader {

    /** Set of block model base paths this loader handles (without domain prefix). */
    private final Set<String> handledLogPaths = new HashSet<String>();
    private final Set<String> handledLeafPaths = new HashSet<String>();
    private final Set<String> handledSaplingPaths = new HashSet<String>();

    /**
     * Maps a block model path to its texture configuration.
     * Key: path like "blue_acacia_log"
     * Value: TextureConfig with texture overrides
     */
    private final Map<String, TextureConfig> configMap = new HashMap<String, TextureConfig>();

    /** Vanilla tree type texture names (1.13+ paths). */
    private static final Map<String, String[]> VANILLA_TEXTURES = new HashMap<String, String[]>();
    static {
        // { log_side, log_top, leaves, sapling }
        VANILLA_TEXTURES.put("oak",    new String[]{"minecraft:block/oak_log",    "minecraft:block/oak_log_top",    "minecraft:block/oak_leaves",    "minecraft:block/oak_sapling"});
        VANILLA_TEXTURES.put("birch",  new String[]{"minecraft:block/birch_log",  "minecraft:block/birch_log_top",  "minecraft:block/birch_leaves",  "minecraft:block/birch_sapling"});
        VANILLA_TEXTURES.put("spruce", new String[]{"minecraft:block/spruce_log", "minecraft:block/spruce_log_top", "minecraft:block/spruce_leaves", "minecraft:block/spruce_sapling"});
        VANILLA_TEXTURES.put("acacia", new String[]{"minecraft:block/acacia_log", "minecraft:block/acacia_log_top", "minecraft:block/acacia_leaves", "minecraft:block/acacia_sapling"});
    }

    /** Tinted colors: all 7 cosmetic zone colors. */
    private static final String[] TINTED_COLORS = {
        "purple", "white", "yellow", "blue", "green", "orange", "red"
    };

    /** Non-oak vanilla tree types that get color x type matrix (e.g., blue_birch_log). */
    private static final String[] VANILLA_TYPES = { "birch", "spruce", "acacia" };

    /** Colors that get tinted oak blocks (blue_log, green_leaf, etc. -- no "_oak_" infix). */
    private static final String[] OAK_TINTED_COLORS = { "blue", "green", "orange", "red" };

    /** All tree color names that get dynamically-generated saplings. */
    private static final String[] ALL_TREE_COLORS = {
        "tung", "nether", "glass", "purple", "white", "yellow",
        "blue", "green", "orange", "red"
    };

    private static final FaceBakery FACE_BAKERY = new FaceBakery();

    public TintedBlockModelLoader() {
        // Tinted vanilla type variants (birch/spruce/acacia x 7 colors): log + leaf + sapling
        for (String color : TINTED_COLORS) {
            for (String type : VANILLA_TYPES) {
                String[] textures = VANILLA_TEXTURES.get(type);

                String logPath = color + "_" + type + "_log";
                configMap.put(logPath, new TextureConfig(textures[0], textures[1]));
                handledLogPaths.add(logPath);

                String leafPath = color + "_" + type + "_leaf";
                configMap.put(leafPath, new TextureConfig(textures[2], null));
                handledLeafPaths.add(leafPath);

                String saplingPath = color + "_" + type + "_sapling";
                configMap.put(saplingPath, new TextureConfig(textures[3], null));
                handledSaplingPaths.add(saplingPath);
            }
        }

        // Tinted oak variants (blue/green/orange/red): these use vanilla oak textures
        // with tint. Block names are "blue_log", "blue_leaf" (no "_oak_" infix).
        String[] oakTextures = VANILLA_TEXTURES.get("oak");
        for (String color : OAK_TINTED_COLORS) {
            String logPath = color + "_log";
            configMap.put(logPath, new TextureConfig(oakTextures[0], oakTextures[1]));
            handledLogPaths.add(logPath);

            String leafPath = color + "_leaf";
            configMap.put(leafPath, new TextureConfig(oakTextures[2], null));
            handledLeafPaths.add(leafPath);

            // Saplings handled below in ALL_TREE_COLORS section
        }

        // ALL saplings (including custom-textured trees) use tinted vanilla
        // oak sapling texture -- no custom sapling art exists.
        String oakSaplingTex = VANILLA_TEXTURES.get("oak")[3];
        for (String color : ALL_TREE_COLORS) {
            String saplingPath = color + "_sapling";
            if (!handledSaplingPaths.contains(saplingPath)) {
                configMap.put(saplingPath, new TextureConfig(oakSaplingTex, null));
                handledSaplingPaths.add(saplingPath);
            }
        }

        // Huge saplings: 6 original V7.0 colors use custom artwork
        String[] CUSTOM_HUGE_COLORS = { "tung", "nether", "glass", "purple", "white", "yellow" };
        for (String color : CUSTOM_HUGE_COLORS) {
            String hugePath = "huge_" + color + "_sapling";
            String customTex = "bicbiomecraft:block/huge_" + color + "_sapling";
            if ("yellow".equals(color)) {
                customTex = "bicbiomecraft:block/hugeyellowsapling";  // V7.0 naming inconsistency
            }
            configMap.put(hugePath, new TextureConfig(customTex, null));
            handledSaplingPaths.add(hugePath);
        }
        // Huge saplings: 4 tinted colors use tinted jungle sapling
        String jungleSaplingTex = "minecraft:block/jungle_sapling";
        for (String color : OAK_TINTED_COLORS) {
            String hugePath = "huge_" + color + "_sapling";
            configMap.put(hugePath, new TextureConfig(jungleSaplingTex, null));
            handledSaplingPaths.add(hugePath);
        }
    }

    /**
     * Registers this loader on the mod event bus for ModelBakeEvent.
     * Called from BicBiomeCraft constructor (client side only).
     */
    public void register() {
        System.out.println("[BicBiomeCraft] TintedBlockModelLoader: registered for ModelBakeEvent (dynamic model generation, 1.16.5).");
    }

    /**
     * Maps vanilla tree type to its ModelResourceLocations for transform extraction.
     */
    private static final Map<String, ModelResourceLocation[]> VANILLA_MODEL_KEYS = new HashMap<String, ModelResourceLocation[]>();
    static {
        VANILLA_MODEL_KEYS.put("oak", new ModelResourceLocation[]{
            new ModelResourceLocation("minecraft:oak_log", "axis=y"),
            new ModelResourceLocation("minecraft:oak_leaves", ""),
            new ModelResourceLocation("minecraft:oak_sapling", "stage=0")
        });
        VANILLA_MODEL_KEYS.put("birch", new ModelResourceLocation[]{
            new ModelResourceLocation("minecraft:birch_log", "axis=y"),
            new ModelResourceLocation("minecraft:birch_leaves", ""),
            new ModelResourceLocation("minecraft:birch_sapling", "stage=0")
        });
        VANILLA_MODEL_KEYS.put("spruce", new ModelResourceLocation[]{
            new ModelResourceLocation("minecraft:spruce_log", "axis=y"),
            new ModelResourceLocation("minecraft:spruce_leaves", ""),
            new ModelResourceLocation("minecraft:spruce_sapling", "stage=0")
        });
        VANILLA_MODEL_KEYS.put("acacia", new ModelResourceLocation[]{
            new ModelResourceLocation("minecraft:acacia_log", "axis=y"),
            new ModelResourceLocation("minecraft:acacia_leaves", ""),
            new ModelResourceLocation("minecraft:acacia_sapling", "stage=0")
        });
    }

    /**
     * ModelBakeEvent handler: generates and injects baked models for all tinted blocks.
     * This fires during resource reload (including texture pack changes), ensuring
     * models are always regenerated with the correct textures.
     */
    @SubscribeEvent
    public void onModelBake(ModelBakeEvent event) {
        Map<ResourceLocation, IBakedModel> registry = event.getModelRegistry();
        // 1.16.5: getAtlas() instead of getAtlasTexture(), LOCATION_BLOCKS instead of LOCATION_BLOCKS_TEXTURE
        AtlasTexture blockAtlas = Minecraft.getInstance().getModelManager()
            .getAtlas(AtlasTexture.LOCATION_BLOCKS);

        // Extract ItemCameraTransforms from vanilla models for correct inventory/hand rendering
        Map<String, ItemCameraTransforms> logTransforms = new HashMap<String, ItemCameraTransforms>();
        Map<String, ItemCameraTransforms> leafTransforms = new HashMap<String, ItemCameraTransforms>();
        Map<String, ItemCameraTransforms> saplingTransforms = new HashMap<String, ItemCameraTransforms>();

        for (Map.Entry<String, ModelResourceLocation[]> entry : VANILLA_MODEL_KEYS.entrySet()) {
            String type = entry.getKey();
            ModelResourceLocation[] keys = entry.getValue();

            IBakedModel logModel = registry.get(keys[0]);
            if (logModel != null) logTransforms.put(type, logModel.getTransforms());

            IBakedModel leafModel = registry.get(keys[1]);
            if (leafModel != null) {
                leafTransforms.put(type, leafModel.getTransforms());
            } else {
                for (Map.Entry<ResourceLocation, IBakedModel> regEntry : registry.entrySet()) {
                    ResourceLocation rl = regEntry.getKey();
                    if (rl instanceof ModelResourceLocation) {
                        ModelResourceLocation mrl = (ModelResourceLocation) rl;
                        if (mrl.getNamespace().equals(keys[1].getNamespace())
                                && mrl.getPath().equals(keys[1].getPath())
                                && !mrl.getVariant().equals("inventory")) {
                            leafTransforms.put(type, regEntry.getValue().getTransforms());
                            break;
                        }
                    }
                }
            }

            IBakedModel saplingModel = registry.get(keys[2]);
            if (saplingModel != null) saplingTransforms.put(type, saplingModel.getTransforms());
        }

        int logCount = 0;
        int leafCount = 0;
        int saplingCount = 0;

        // Generate log models (3 axis variants each)
        for (String logPath : handledLogPaths) {
            TextureConfig config = configMap.get(logPath);
            if (config == null) continue;

            TextureAtlasSprite sideSprite = blockAtlas.getSprite(parseTextureLocation(config.texture1));
            TextureAtlasSprite topSprite = blockAtlas.getSprite(parseTextureLocation(config.texture2));
            if (sideSprite == null || topSprite == null) continue;

            String type = findSourceType(logPath);
            ItemCameraTransforms logXform = logTransforms.containsKey(type) ? logTransforms.get(type) : ItemCameraTransforms.NO_TRANSFORMS;

            // axis=y (default upright)
            IBakedModel yModel = buildCubeColumnModel(sideSprite, topSprite, ModelRotation.X0_Y0, logXform);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + logPath, "axis=y"), yModel);

            // axis=x (rotated 90 around Z)
            IBakedModel xModel = buildCubeColumnModel(sideSprite, topSprite, ModelRotation.X90_Y90, logXform);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + logPath, "axis=x"), xModel);

            // axis=z (rotated 90 around X)
            IBakedModel zModel = buildCubeColumnModel(sideSprite, topSprite, ModelRotation.X90_Y0, logXform);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + logPath, "axis=z"), zModel);

            // inventory model (same as axis=y)
            registry.put(new ModelResourceLocation("bicbiomecraft:" + logPath, "inventory"), yModel);

            logCount++;
        }

        // Generate leaf models (cube_all with tintindex)
        for (String leafPath : handledLeafPaths) {
            TextureConfig config = configMap.get(leafPath);
            if (config == null) continue;

            TextureAtlasSprite leafSprite = blockAtlas.getSprite(parseTextureLocation(config.texture1));
            if (leafSprite == null) continue;

            String type = findSourceType(leafPath);
            ItemCameraTransforms leafXform = leafTransforms.containsKey(type) ? leafTransforms.get(type) : ItemCameraTransforms.NO_TRANSFORMS;

            IBakedModel leafModel = buildCubeAllModel(leafSprite, leafXform);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + leafPath, ""), leafModel);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + leafPath, "inventory"), leafModel);

            leafCount++;
        }

        // Generate sapling models (cross shape with tintindex)
        for (String saplingPath : handledSaplingPaths) {
            TextureConfig config = configMap.get(saplingPath);
            if (config == null) continue;

            TextureAtlasSprite saplingSprite = blockAtlas.getSprite(parseTextureLocation(config.texture1));
            if (saplingSprite == null) continue;

            String type = findSourceType(saplingPath);
            ItemCameraTransforms sapXform = saplingTransforms.containsKey(type) ? saplingTransforms.get(type) : ItemCameraTransforms.NO_TRANSFORMS;

            IBakedModel crossModel = buildCrossModel(saplingSprite, sapXform);

            // Huge saplings use "ready=false/true" variants; normal saplings use "stage=0/1"
            if (saplingPath.startsWith("huge_")) {
                registry.put(new ModelResourceLocation("bicbiomecraft:" + saplingPath, "ready=false"), crossModel);
                registry.put(new ModelResourceLocation("bicbiomecraft:" + saplingPath, "ready=true"), crossModel);
            } else {
                registry.put(new ModelResourceLocation("bicbiomecraft:" + saplingPath, "stage=0"), crossModel);
                registry.put(new ModelResourceLocation("bicbiomecraft:" + saplingPath, "stage=1"), crossModel);
            }

            // Inventory model: flat sprite (generated item model style)
            IBakedModel itemModel = buildFlatItemModel(saplingSprite, sapXform);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + saplingPath, "inventory"), itemModel);

            saplingCount++;
        }

        System.out.println("[BicBiomeCraft] ModelBakeEvent: generated " + logCount + " log models (x3 axes), "
            + leafCount + " leaf models, " + saplingCount + " sapling models -- all with tintindex=0.");
    }

    /**
     * Finds the vanilla source type for a given block path by looking it up
     * in the configMap. Returns type name or "oak" as fallback.
     */
    private String findSourceType(String path) {
        TextureConfig config = configMap.get(path);
        if (config == null) return "oak";
        for (Map.Entry<String, String[]> entry : VANILLA_TEXTURES.entrySet()) {
            for (String tex : entry.getValue()) {
                if (tex.equals(config.texture1) || (config.texture2 != null && tex.equals(config.texture2))) {
                    return entry.getKey();
                }
            }
        }
        return "oak";
    }

    // =========================================================================
    // Model building methods
    // =========================================================================

    /**
     * Builds a cube_column baked model (like a log block): side texture on 4 sides,
     * top/bottom texture on UP/DOWN. All faces have tintindex=0.
     *
     * The rotation parameter handles axis variants: Y=default, X/Z=rotated.
     */
    private IBakedModel buildCubeColumnModel(TextureAtlasSprite sideSprite, TextureAtlasSprite topSprite,
                                              IModelTransform rotation, ItemCameraTransforms transforms) {
        Vector3f from = new Vector3f(0.0F, 0.0F, 0.0F);
        Vector3f to = new Vector3f(16.0F, 16.0F, 16.0F);

        Map<Direction, BlockPartFace> faces = new EnumMap<Direction, BlockPartFace>(Direction.class);
        BlockFaceUV fullUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);

        faces.put(Direction.NORTH, new BlockPartFace(Direction.NORTH, 0, "#side", fullUV));
        faces.put(Direction.SOUTH, new BlockPartFace(Direction.SOUTH, 0, "#side", fullUV));
        faces.put(Direction.EAST, new BlockPartFace(Direction.EAST, 0, "#side", fullUV));
        faces.put(Direction.WEST, new BlockPartFace(Direction.WEST, 0, "#side", fullUV));
        faces.put(Direction.UP, new BlockPartFace(Direction.UP, 0, "#end", fullUV));
        faces.put(Direction.DOWN, new BlockPartFace(Direction.DOWN, 0, "#end", fullUV));

        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, new ArrayList<BakedQuad>());
        }

        ResourceLocation fakeModelLoc = new ResourceLocation("bicbiomecraft", "dynamic_log");

        for (Direction dir : Direction.values()) {
            TextureAtlasSprite sprite = (dir == Direction.UP || dir == Direction.DOWN) ? topSprite : sideSprite;
            BakedQuad quad = FACE_BAKERY.bakeQuad(from, to, faces.get(dir), sprite, dir, rotation, null, true, fakeModelLoc);
            faceQuads.get(dir).add(quad);
        }

        return new SimpleBakedModel(
            Collections.<BakedQuad>emptyList(),
            faceQuads,
            true,   // ambientOcclusion
            true,   // gui3d
            false,  // usesBlockLight
            sideSprite, // particle texture
            transforms,
            ItemOverrideList.EMPTY
        );
    }

    /**
     * Builds a cube_all baked model (like leaves): same texture on all 6 faces.
     * All faces have tintindex=0.
     */
    private IBakedModel buildCubeAllModel(TextureAtlasSprite sprite, ItemCameraTransforms transforms) {
        Vector3f from = new Vector3f(0.0F, 0.0F, 0.0F);
        Vector3f to = new Vector3f(16.0F, 16.0F, 16.0F);
        BlockFaceUV fullUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);

        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, new ArrayList<BakedQuad>());
        }

        ResourceLocation fakeModelLoc = new ResourceLocation("bicbiomecraft", "dynamic_leaf");

        for (Direction dir : Direction.values()) {
            BlockPartFace face = new BlockPartFace(dir, 0, "#all", fullUV);
            BakedQuad quad = FACE_BAKERY.bakeQuad(from, to, face, sprite, dir, ModelRotation.X0_Y0, null, true, fakeModelLoc);
            faceQuads.get(dir).add(quad);
        }

        return new SimpleBakedModel(
            Collections.<BakedQuad>emptyList(),
            faceQuads,
            false,  // ambientOcclusion (leaves are non-solid)
            true,   // gui3d
            false,  // usesBlockLight
            sprite, // particle texture
            transforms,
            ItemOverrideList.EMPTY
        );
    }

    /**
     * Builds a cross model (like saplings): two crossed quads at 45-degree angles.
     * Both quads have tintindex=0.
     *
     * FaceBakery cannot produce diagonal quads (it only does axis-aligned boxes),
     * so we build raw vertex data matching vanilla's cross model geometry:
     * - Diagonal 1: (0.8, 0, 0.8) -- (15.2, 0, 15.2) -- (15.2, 16, 15.2) -- (0.8, 16, 0.8)
     * - Diagonal 2: (15.2, 0, 0.8) -- (0.8, 0, 15.2) -- (0.8, 16, 15.2) -- (15.2, 16, 0.8)
     * Each diagonal has front + back faces (4 quads total).
     */
    private IBakedModel buildCrossModel(TextureAtlasSprite sprite, ItemCameraTransforms transforms) {
        List<BakedQuad> generalQuads = new ArrayList<BakedQuad>();
        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, Collections.<BakedQuad>emptyList());
        }

        float p0 = 0.8F / 16.0F;  // 0.05
        float p1 = 15.2F / 16.0F; // 0.95

        // Diagonal 1 front
        generalQuads.add(buildCrossQuad(sprite,
            p0, 0, p0,   p1, 0, p1,   p1, 1, p1,   p0, 1, p0));
        // Diagonal 1 back: reverse winding
        generalQuads.add(buildCrossQuad(sprite,
            p1, 0, p1,   p0, 0, p0,   p0, 1, p0,   p1, 1, p1));
        // Diagonal 2 front
        generalQuads.add(buildCrossQuad(sprite,
            p1, 0, p0,   p0, 0, p1,   p0, 1, p1,   p1, 1, p0));
        // Diagonal 2 back: reverse winding
        generalQuads.add(buildCrossQuad(sprite,
            p0, 0, p1,   p1, 0, p0,   p1, 1, p0,   p0, 1, p1));

        return new SimpleBakedModel(
            generalQuads,
            faceQuads,
            false,  // ambientOcclusion
            false,  // gui3d (cross models are flat in 3D)
            false,  // usesBlockLight
            sprite, // particle texture
            transforms,
            ItemOverrideList.EMPTY
        );
    }

    /**
     * Builds a single quad with 4 arbitrary vertices for cross model geometry.
     * Vertices are specified in counter-clockwise order (v0..v3).
     * UV maps full texture (0,0) to (16,16). tintindex=0.
     */
    private static BakedQuad buildCrossQuad(TextureAtlasSprite sprite,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3) {
        int[] vertexData = new int[32]; // 4 vertices x 8 ints each
        float uMin = sprite.getU0();
        float uMax = sprite.getU1();
        float vMin = sprite.getV0();
        float vMax = sprite.getV1();

        putVertex(vertexData, 0, x0, y0, z0, uMin, vMax, sprite);
        putVertex(vertexData, 1, x1, y1, z1, uMax, vMax, sprite);
        putVertex(vertexData, 2, x2, y2, z2, uMax, vMin, sprite);
        putVertex(vertexData, 3, x3, y3, z3, uMin, vMin, sprite);

        return new BakedQuad(vertexData, 0, Direction.UP, sprite, false);
    }

    /**
     * Packs a single vertex into the vertex data array.
     * Format: x, y, z, color, u, v, light, normal (8 ints per vertex).
     */
    private static void putVertex(int[] data, int index, float x, float y, float z,
                                   float u, float v, TextureAtlasSprite sprite) {
        int i = index * 8;
        data[i]     = Float.floatToRawIntBits(x);
        data[i + 1] = Float.floatToRawIntBits(y);
        data[i + 2] = Float.floatToRawIntBits(z);
        data[i + 3] = 0xFFFFFFFF; // color (white, full alpha -- tint applied by IBlockColor)
        data[i + 4] = Float.floatToRawIntBits(u);
        data[i + 5] = Float.floatToRawIntBits(v);
        data[i + 6] = 0;          // lightmap (will be filled by engine)
        data[i + 7] = 0;          // normal (unused for general quads)
    }

    /**
     * Builds a flat item model (like vanilla's generated item):
     * a single quad facing the camera with the full texture.
     * Used for sapling items in inventory/hand.
     */
    private IBakedModel buildFlatItemModel(TextureAtlasSprite sprite, ItemCameraTransforms transforms) {
        List<BakedQuad> generalQuads = new ArrayList<BakedQuad>();
        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, Collections.<BakedQuad>emptyList());
        }

        ResourceLocation fakeModelLoc = new ResourceLocation("bicbiomecraft", "dynamic_item");
        BlockFaceUV fullUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);

        // Flat quad on the Z=8 plane (facing south/north) for item rendering
        Vector3f from = new Vector3f(0.0F, 0.0F, 7.5F);
        Vector3f to = new Vector3f(16.0F, 16.0F, 8.5F);

        BlockPartFace face = new BlockPartFace(null, 0, "#layer0", fullUV);
        BakedQuad quadSouth = FACE_BAKERY.bakeQuad(from, to, face, sprite, Direction.SOUTH, ModelRotation.X0_Y0, null, true, fakeModelLoc);
        generalQuads.add(quadSouth);
        BakedQuad quadNorth = FACE_BAKERY.bakeQuad(from, to, face, sprite, Direction.NORTH, ModelRotation.X0_Y0, null, true, fakeModelLoc);
        generalQuads.add(quadNorth);

        return new SimpleBakedModel(
            generalQuads,
            faceQuads,
            false,  // ambientOcclusion
            false,  // gui3d
            false,  // usesBlockLight
            sprite, // particle texture
            transforms,
            ItemOverrideList.EMPTY
        );
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    /**
     * Parses a texture string like "minecraft:block/oak_log" into a ResourceLocation.
     */
    private static ResourceLocation parseTextureLocation(String texture) {
        if (texture == null) return new ResourceLocation("minecraft", "missingno");
        int colon = texture.indexOf(':');
        if (colon >= 0) {
            return new ResourceLocation(texture.substring(0, colon), texture.substring(colon + 1));
        }
        return new ResourceLocation("minecraft", texture);
    }

    @Override
    public String toString() {
        return "TintedBlockModelLoader";
    }

    /** Simple config holder for texture parameters. */
    private static final class TextureConfig {
        final String texture1; // side (log) or all (leaf/sapling)
        final String texture2; // end (log) or null (leaf/sapling)

        TextureConfig(String texture1, String texture2) {
            this.texture1 = texture1;
            this.texture2 = texture2;
        }
    }
}
