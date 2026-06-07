package com.bicbiomecraft.impl;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Dynamic model generator for tinted vanilla tree blocks.
 *
 * Migrated to 1.20.1:
 * - ModelEvent.ModifyBakingResult (Forge 47.x) fires on a WORKER THREAD
 * - org.joml.Vector3f (same as 1.19.3+)
 * - event.getModels() returns Map<ResourceLocation, BakedModel>
 *
 * IMPORTANT: ModifyBakingResult fires before the ModelManager has updated its atlases.
 * Minecraft.getInstance().getModelManager().getAtlas() returns stale/empty data.
 * Sprites must be extracted from already-baked vanilla models in the registry instead.
 *
 * This approach:
 * - Extracts sprites from vanilla baked models (oak_log, birch_log, etc.)
 * - Builds tinted copies with tintindex=0 on all faces
 * - Regenerates on texture pack changes (ModelEvent fires on reload)
 * - Requires ZERO JSON model/blockstate files for tinted blocks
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
    private final Set<String> handledLogPaths = new HashSet<>();
    private final Set<String> handledLeafPaths = new HashSet<>();
    private final Set<String> handledSaplingPaths = new HashSet<>();

    /**
     * Maps huge sapling paths to their custom texture ResourceLocations.
     * Only populated for V7.0 custom-art huge saplings; tinted ones use jungle sapling.
     */
    private final Map<String, ResourceLocation> hugeSaplingTextures = new HashMap<>();

    /**
     * Maps a block model path to its vanilla source type (oak/birch/spruce/acacia).
     * Key: path like "blue_acacia_log"
     * Value: vanilla tree type name
     */
    private final Map<String, String> sourceTypeMap = new HashMap<>();

    /**
     * Maps vanilla tree type to its ModelResourceLocations for sprite extraction.
     * Key: type name (e.g., "birch")
     * Value: { log_model_key, leaf_model_key, sapling_model_key }
     */
    private static final Map<String, ModelResourceLocation[]> VANILLA_MODEL_KEYS = new HashMap<>();
    static {
        // ModelResourceLocations for vanilla block models in the baked registry
        VANILLA_MODEL_KEYS.put("oak", new ModelResourceLocation[]{
            new ModelResourceLocation(new ResourceLocation("minecraft", "oak_log"), "axis=y"),
            new ModelResourceLocation(new ResourceLocation("minecraft", "oak_leaves"), ""),
            new ModelResourceLocation(new ResourceLocation("minecraft", "oak_sapling"), "stage=0")
        });
        VANILLA_MODEL_KEYS.put("birch", new ModelResourceLocation[]{
            new ModelResourceLocation(new ResourceLocation("minecraft", "birch_log"), "axis=y"),
            new ModelResourceLocation(new ResourceLocation("minecraft", "birch_leaves"), ""),
            new ModelResourceLocation(new ResourceLocation("minecraft", "birch_sapling"), "stage=0")
        });
        VANILLA_MODEL_KEYS.put("spruce", new ModelResourceLocation[]{
            new ModelResourceLocation(new ResourceLocation("minecraft", "spruce_log"), "axis=y"),
            new ModelResourceLocation(new ResourceLocation("minecraft", "spruce_leaves"), ""),
            new ModelResourceLocation(new ResourceLocation("minecraft", "spruce_sapling"), "stage=0")
        });
        VANILLA_MODEL_KEYS.put("acacia", new ModelResourceLocation[]{
            new ModelResourceLocation(new ResourceLocation("minecraft", "acacia_log"), "axis=y"),
            new ModelResourceLocation(new ResourceLocation("minecraft", "acacia_leaves"), ""),
            new ModelResourceLocation(new ResourceLocation("minecraft", "acacia_sapling"), "stage=0")
        });
        VANILLA_MODEL_KEYS.put("jungle", new ModelResourceLocation[]{
            new ModelResourceLocation(new ResourceLocation("minecraft", "jungle_log"), "axis=y"),
            new ModelResourceLocation(new ResourceLocation("minecraft", "jungle_leaves"), ""),
            new ModelResourceLocation(new ResourceLocation("minecraft", "jungle_sapling"), "stage=0")
        });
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
    private static final ResourceLocation DYNAMIC_MODEL_LOC = new ResourceLocation("bicbiomecraft", "dynamic_tinted");

    public TintedBlockModelLoader() {
        // Tinted vanilla type variants (birch/spruce/acacia x 7 colors): log + leaf + sapling
        for (String color : TINTED_COLORS) {
            for (String type : VANILLA_TYPES) {
                String logPath = color + "_" + type + "_log";
                sourceTypeMap.put(logPath, type);
                handledLogPaths.add(logPath);

                String leafPath = color + "_" + type + "_leaf";
                sourceTypeMap.put(leafPath, type);
                handledLeafPaths.add(leafPath);

                String saplingPath = color + "_" + type + "_sapling";
                sourceTypeMap.put(saplingPath, type);
                handledSaplingPaths.add(saplingPath);
            }
        }

        // Tinted oak variants (blue/green/orange/red): these use vanilla oak textures
        // with tint. Block names are "blue_log", "blue_leaf" (no "_oak_" infix).
        for (String color : OAK_TINTED_COLORS) {
            String logPath = color + "_log";
            sourceTypeMap.put(logPath, "oak");
            handledLogPaths.add(logPath);

            String leafPath = color + "_leaf";
            sourceTypeMap.put(leafPath, "oak");
            handledLeafPaths.add(leafPath);

            // Saplings handled below in ALL_TREE_COLORS section
        }

        // ALL saplings (including custom-textured trees) use tinted vanilla
        // oak sapling texture -- no custom sapling art exists.
        for (String color : ALL_TREE_COLORS) {
            String saplingPath = color + "_sapling";
            if (!handledSaplingPaths.contains(saplingPath)) {
                sourceTypeMap.put(saplingPath, "oak");
                handledSaplingPaths.add(saplingPath);
            }
        }

        // Huge saplings: 6 original V7.0 colors use custom artwork
        String[] CUSTOM_HUGE_COLORS = { "tung", "nether", "glass", "purple", "white", "yellow" };
        for (String color : CUSTOM_HUGE_COLORS) {
            String hugePath = "huge_" + color + "_sapling";
            String texPath = "block/huge_" + color + "_sapling";
            if ("yellow".equals(color)) {
                texPath = "block/hugeyellowsapling";  // V7.0 naming inconsistency
            }
            hugeSaplingTextures.put(hugePath, new ResourceLocation("bicbiomecraft", texPath));
            handledSaplingPaths.add(hugePath);
        }
        // Huge saplings: 4 tinted colors use tinted jungle sapling
        for (String color : OAK_TINTED_COLORS) {
            String hugePath = "huge_" + color + "_sapling";
            sourceTypeMap.put(hugePath, "jungle");
            handledSaplingPaths.add(hugePath);
        }
    }

    /**
     * Registers this loader on the mod event bus for ModelEvent.ModifyBakingResult.
     * Called from RegistrationHandler during model registration.
     */
    public void register() {
        System.out.println("[BicBiomeCraft] TintedBlockModelLoader: registered for ModelEvent.ModifyBakingResult (dynamic model generation, 1.20.1).");
    }

    /**
     * ModelEvent.ModifyBakingResult handler: generates and injects baked models for all tinted blocks.
     *
     * This fires on a WORKER THREAD during resource reload. The ModelManager's atlases are NOT
     * yet updated at this point, so Minecraft.getInstance().getModelManager().getAtlas() returns
     * stale data. Instead, we extract sprites from already-baked vanilla models in the registry.
     */
    @SubscribeEvent
    public void onModelBake(ModelEvent.ModifyBakingResult event) {
        Map<ResourceLocation, BakedModel> registry = event.getModels();

        // Pre-extract sprites and ItemTransforms from vanilla baked models.
        // The vanilla models are already baked with correct sprites at this point.
        Map<String, TextureAtlasSprite> logSideSprites = new HashMap<>();
        Map<String, TextureAtlasSprite> logTopSprites = new HashMap<>();
        Map<String, TextureAtlasSprite> leafSprites = new HashMap<>();
        Map<String, TextureAtlasSprite> saplingSprites = new HashMap<>();
        // Extract ItemTransforms from vanilla models so tinted blocks render correctly in inventory/hand
        Map<String, ItemTransforms> logTransforms = new HashMap<>();
        Map<String, ItemTransforms> leafTransforms = new HashMap<>();
        Map<String, ItemTransforms> saplingTransforms = new HashMap<>();

        for (Map.Entry<String, ModelResourceLocation[]> entry : VANILLA_MODEL_KEYS.entrySet()) {
            String type = entry.getKey();
            ModelResourceLocation[] keys = entry.getValue();

            // Extract log sprites and transforms: side from NORTH face, top from UP face
            BakedModel logModel = registry.get(keys[0]);
            if (logModel != null) {
                logSideSprites.put(type, extractSprite(logModel, Direction.NORTH));
                logTopSprites.put(type, extractSprite(logModel, Direction.UP));
                logTransforms.put(type, logModel.getTransforms());
            } else {
                System.out.println("[BicBiomeCraft] WARN: Vanilla log model not found: " + keys[0]);
            }

            // Extract leaf sprite: try the model, then use particle icon as fallback.
            // Vanilla leaf models may have different variant strings depending on block properties.
            BakedModel leafModel = registry.get(keys[1]);
            if (leafModel != null) {
                TextureAtlasSprite ls = extractSprite(leafModel, Direction.NORTH);
                if (ls == null) ls = leafModel.getParticleIcon();
                leafSprites.put(type, ls);
                leafTransforms.put(type, leafModel.getTransforms());
            } else {
                // Leaf model not found with empty variant; search the registry for any matching leaf model
                for (Map.Entry<ResourceLocation, BakedModel> regEntry : registry.entrySet()) {
                    ResourceLocation rl = regEntry.getKey();
                    if (rl instanceof ModelResourceLocation) {
                        ModelResourceLocation mrl = (ModelResourceLocation) rl;
                        if (mrl.getNamespace().equals(keys[1].getNamespace())
                                && mrl.getPath().equals(keys[1].getPath())
                                && !mrl.getVariant().equals("inventory")) {
                            BakedModel found = regEntry.getValue();
                            TextureAtlasSprite ls = extractSprite(found, Direction.NORTH);
                            if (ls == null) ls = found.getParticleIcon();
                            if (ls != null) {
                                leafSprites.put(type, ls);
                                leafTransforms.put(type, found.getTransforms());
                                break;
                            }
                        }
                    }
                }
                if (!leafSprites.containsKey(type)) {
                    System.out.println("[BicBiomeCraft] WARN: Vanilla leaf model not found for type " + type + " (tried " + keys[1] + ")");
                }
            }

            // Extract sapling sprite and transforms: from general quads (cross model)
            BakedModel saplingModel = registry.get(keys[2]);
            if (saplingModel != null) {
                saplingSprites.put(type, extractGeneralSprite(saplingModel));
                saplingTransforms.put(type, saplingModel.getTransforms());
            } else {
                System.out.println("[BicBiomeCraft] WARN: Vanilla sapling model not found: " + keys[2]);
            }
        }

        int logCount = 0;
        int leafCount = 0;
        int saplingCount = 0;

        // Generate log models (3 axis variants each)
        for (String logPath : handledLogPaths) {
            String type = sourceTypeMap.get(logPath);
            if (type == null) continue;

            TextureAtlasSprite sideSprite = logSideSprites.get(type);
            TextureAtlasSprite topSprite = logTopSprites.get(type);
            if (sideSprite == null || topSprite == null) {
                System.out.println("[BicBiomeCraft] WARN: Could not extract log sprites for " + logPath
                    + " (type=" + type + ", side=" + sideSprite + ", top=" + topSprite + ")");
                continue;
            }

            ItemTransforms logXform = logTransforms.getOrDefault(type, ItemTransforms.NO_TRANSFORMS);

            // axis=y (default upright)
            BakedModel yModel = buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X0_Y0, logXform);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", logPath), "axis=y"), yModel);

            // axis=x (rotated 90 around Z)
            BakedModel xModel = buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X90_Y90, logXform);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", logPath), "axis=x"), xModel);

            // axis=z (rotated 90 around X)
            BakedModel zModel = buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X90_Y0, logXform);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", logPath), "axis=z"), zModel);

            // inventory model (same as axis=y)
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", logPath), "inventory"), yModel);

            logCount++;
        }

        // Generate leaf models (cube_all with tintindex)
        for (String leafPath : handledLeafPaths) {
            String type = sourceTypeMap.get(leafPath);
            if (type == null) continue;

            TextureAtlasSprite leafSprite = leafSprites.get(type);
            if (leafSprite == null) {
                System.out.println("[BicBiomeCraft] WARN: Could not extract leaf sprite for " + leafPath + " (type=" + type + ")");
                continue;
            }

            ItemTransforms leafXform = leafTransforms.getOrDefault(type, ItemTransforms.NO_TRANSFORMS);
            BakedModel leafModel = buildCubeAllModel(leafSprite, leafXform);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", leafPath), ""), leafModel);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", leafPath), "inventory"), leafModel);

            leafCount++;
        }

        // Get block atlas for loading custom huge sapling textures
        TextureAtlas blockAtlas = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS);

        // Generate sapling models (cross shape with tintindex)
        for (String saplingPath : handledSaplingPaths) {
            TextureAtlasSprite sapSprite = null;

            // Huge saplings with custom V7.0 artwork: load texture from atlas directly
            if (hugeSaplingTextures.containsKey(saplingPath)) {
                sapSprite = blockAtlas.getSprite(hugeSaplingTextures.get(saplingPath));
            } else {
                // Normal saplings and tinted huge saplings: use extracted vanilla sprite
                String type = sourceTypeMap.get(saplingPath);
                if (type == null) continue;
                sapSprite = saplingSprites.get(type);
            }

            if (sapSprite == null) {
                System.out.println("[BicBiomeCraft] WARN: Could not get sapling sprite for " + saplingPath);
                continue;
            }

            String type = sourceTypeMap.get(saplingPath);
            ItemTransforms sapXform = (type != null) ? saplingTransforms.getOrDefault(type, ItemTransforms.NO_TRANSFORMS) : ItemTransforms.NO_TRANSFORMS;
            BakedModel crossModel = buildCrossModel(sapSprite, sapXform);

            // Huge saplings use "ready=false/true" variants; normal saplings use empty variant
            if (saplingPath.startsWith("huge_")) {
                registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", saplingPath), "ready=false"), crossModel);
                registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", saplingPath), "ready=true"), crossModel);
            } else {
                registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", saplingPath), ""), crossModel);
            }

            // Inventory model: flat sprite (generated item model style)
            BakedModel itemModel = buildFlatItemModel(sapSprite, sapXform);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", saplingPath), "inventory"), itemModel);

            saplingCount++;
        }

        System.out.println("[BicBiomeCraft] ModelEvent.ModifyBakingResult: generated " + logCount + " log models (x3 axes), "
            + leafCount + " leaf models, " + saplingCount + " sapling models -- all with tintindex=0.");
    }

    // =========================================================================
    // Sprite extraction from baked vanilla models
    // =========================================================================

    /**
     * Extracts a TextureAtlasSprite from a face-culled quad of a baked model.
     * Used for cube-shaped models (logs, leaves) where each Direction has quads.
     */
    private static TextureAtlasSprite extractSprite(BakedModel model, Direction face) {
        List<BakedQuad> quads = model.getQuads(null, face, net.minecraft.util.RandomSource.create(0));
        if (quads != null && !quads.isEmpty()) {
            return quads.get(0).getSprite();
        }
        // Fallback: try particle sprite
        return model.getParticleIcon();
    }

    /**
     * Extracts a TextureAtlasSprite from general (non-culled) quads of a baked model.
     * Used for cross-shaped models (saplings) where quads are in the general list.
     */
    private static TextureAtlasSprite extractGeneralSprite(BakedModel model) {
        List<BakedQuad> quads = model.getQuads(null, null, net.minecraft.util.RandomSource.create(0));
        if (quads != null && !quads.isEmpty()) {
            return quads.get(0).getSprite();
        }
        // Fallback: try particle sprite
        return model.getParticleIcon();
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
    private BakedModel buildCubeColumnModel(TextureAtlasSprite sideSprite, TextureAtlasSprite topSprite,
                                             ModelState rotation, ItemTransforms transforms) {
        Vector3f from = new Vector3f(0.0F, 0.0F, 0.0F);
        Vector3f to = new Vector3f(16.0F, 16.0F, 16.0F);
        BlockFaceUV fullUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);

        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, new ArrayList<>());
        }

        for (Direction dir : Direction.values()) {
            TextureAtlasSprite sprite = (dir == Direction.UP || dir == Direction.DOWN) ? topSprite : sideSprite;
            BlockElementFace face = new BlockElementFace(dir, 0, "#side", fullUV);
            BakedQuad quad = FACE_BAKERY.bakeQuad(from, to, face, sprite, dir, rotation, null, true, DYNAMIC_MODEL_LOC);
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
            ItemOverrides.EMPTY
        );
    }

    /**
     * Builds a cube_all baked model (like leaves): same texture on all 6 faces.
     * All faces have tintindex=0.
     */
    private BakedModel buildCubeAllModel(TextureAtlasSprite sprite, ItemTransforms transforms) {
        Vector3f from = new Vector3f(0.0F, 0.0F, 0.0F);
        Vector3f to = new Vector3f(16.0F, 16.0F, 16.0F);
        BlockFaceUV fullUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);

        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, new ArrayList<>());
        }

        for (Direction dir : Direction.values()) {
            BlockElementFace face = new BlockElementFace(dir, 0, "#all", fullUV);
            BakedQuad quad = FACE_BAKERY.bakeQuad(from, to, face, sprite, dir, BlockModelRotation.X0_Y0, null, true, DYNAMIC_MODEL_LOC);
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
            ItemOverrides.EMPTY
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
    private BakedModel buildCrossModel(TextureAtlasSprite sprite, ItemTransforms transforms) {
        List<BakedQuad> generalQuads = new ArrayList<>();
        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, Collections.<BakedQuad>emptyList());
        }

        float p0 = 0.8F / 16.0F;  // 0.05
        float p1 = 15.2F / 16.0F; // 0.95

        // Diagonal 1 front: SW-bottom, SE-bottom, NE-top, NW-top  (facing NW)
        generalQuads.add(buildCrossQuad(sprite,
            p0, 0, p0,   p1, 0, p1,   p1, 1, p1,   p0, 1, p0));
        // Diagonal 1 back: reverse winding
        generalQuads.add(buildCrossQuad(sprite,
            p1, 0, p1,   p0, 0, p0,   p0, 1, p0,   p1, 1, p1));
        // Diagonal 2 front: NE-bottom, NW-bottom, SW-top, SE-top  (facing NE)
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
            ItemOverrides.EMPTY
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
        // Pack light=0 and normal pointing up (for general quads, direction is irrelevant)
        int light = 0;
        int normal = 0; // general quads don't use packed normal for rendering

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
    private BakedModel buildFlatItemModel(TextureAtlasSprite sprite, ItemTransforms transforms) {
        List<BakedQuad> generalQuads = new ArrayList<>();
        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, Collections.<BakedQuad>emptyList());
        }

        BlockFaceUV fullUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);

        // Flat quad on the Z=8 plane (facing south/north) for item rendering
        Vector3f from = new Vector3f(0.0F, 0.0F, 7.5F);
        Vector3f to = new Vector3f(16.0F, 16.0F, 8.5F);

        BlockElementFace face = new BlockElementFace(null, 0, "#layer0", fullUV);
        BakedQuad quadSouth = FACE_BAKERY.bakeQuad(from, to, face, sprite, Direction.SOUTH, BlockModelRotation.X0_Y0, null, true, DYNAMIC_MODEL_LOC);
        generalQuads.add(quadSouth);
        BakedQuad quadNorth = FACE_BAKERY.bakeQuad(from, to, face, sprite, Direction.NORTH, BlockModelRotation.X0_Y0, null, true, DYNAMIC_MODEL_LOC);
        generalQuads.add(quadNorth);

        return new SimpleBakedModel(
            generalQuads,
            faceQuads,
            false,  // ambientOcclusion
            false,  // gui3d
            false,  // usesBlockLight
            sprite, // particle texture
            transforms,
            ItemOverrides.EMPTY
        );
    }

    @Override
    public String toString() {
        return "TintedBlockModelLoader";
    }
}
