package com.bicbiomecraft.impl;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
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
    }

    /** Tinted colors: all 7 cosmetic zone colors. */
    private static final String[] TINTED_COLORS = {
        "purple", "white", "yellow", "blue", "green", "orange", "red"
    };

    /** Non-oak vanilla tree types that need tinted blocks. */
    private static final String[] VANILLA_TYPES = { "birch", "spruce", "acacia" };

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

        // ALL saplings (including custom-textured trees) use tinted vanilla
        // oak sapling texture -- no custom sapling art exists.
        for (String color : ALL_TREE_COLORS) {
            String saplingPath = color + "_sapling";
            if (!handledSaplingPaths.contains(saplingPath)) {
                sourceTypeMap.put(saplingPath, "oak");
                handledSaplingPaths.add(saplingPath);
            }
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

        // Pre-extract sprites from vanilla baked models.
        // The vanilla models are already baked with correct sprites at this point.
        Map<String, TextureAtlasSprite> logSideSprites = new HashMap<>();
        Map<String, TextureAtlasSprite> logTopSprites = new HashMap<>();
        Map<String, TextureAtlasSprite> leafSprites = new HashMap<>();
        Map<String, TextureAtlasSprite> saplingSprites = new HashMap<>();

        for (Map.Entry<String, ModelResourceLocation[]> entry : VANILLA_MODEL_KEYS.entrySet()) {
            String type = entry.getKey();
            ModelResourceLocation[] keys = entry.getValue();

            // Extract log sprites: side from NORTH face, top from UP face
            BakedModel logModel = registry.get(keys[0]);
            if (logModel != null) {
                logSideSprites.put(type, extractSprite(logModel, Direction.NORTH));
                logTopSprites.put(type, extractSprite(logModel, Direction.UP));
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
                                break;
                            }
                        }
                    }
                }
                if (!leafSprites.containsKey(type)) {
                    System.out.println("[BicBiomeCraft] WARN: Vanilla leaf model not found for type " + type + " (tried " + keys[1] + ")");
                }
            }

            // Extract sapling sprite: from general quads (cross model)
            BakedModel saplingModel = registry.get(keys[2]);
            if (saplingModel != null) {
                saplingSprites.put(type, extractGeneralSprite(saplingModel));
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

            // axis=y (default upright)
            BakedModel yModel = buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X0_Y0);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", logPath), "axis=y"), yModel);

            // axis=x (rotated 90 around Z)
            BakedModel xModel = buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X90_Y90);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", logPath), "axis=x"), xModel);

            // axis=z (rotated 90 around X)
            BakedModel zModel = buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X90_Y0);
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

            BakedModel leafModel = buildCubeAllModel(leafSprite);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", leafPath), ""), leafModel);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", leafPath), "inventory"), leafModel);

            leafCount++;
        }

        // Generate sapling models (cross shape with tintindex)
        for (String saplingPath : handledSaplingPaths) {
            String type = sourceTypeMap.get(saplingPath);
            if (type == null) continue;

            TextureAtlasSprite sapSprite = saplingSprites.get(type);
            if (sapSprite == null) {
                System.out.println("[BicBiomeCraft] WARN: Could not extract sapling sprite for " + saplingPath + " (type=" + type + ")");
                continue;
            }

            BakedModel crossModel = buildCrossModel(sapSprite);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", saplingPath), "stage=0"), crossModel);
            registry.put(new ModelResourceLocation(new ResourceLocation("bicbiomecraft", saplingPath), "stage=1"), crossModel);

            // Inventory model: flat sprite (generated item model style)
            BakedModel itemModel = buildFlatItemModel(sapSprite);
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
                                             ModelState rotation) {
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
            ItemTransforms.NO_TRANSFORMS,
            ItemOverrides.EMPTY
        );
    }

    /**
     * Builds a cube_all baked model (like leaves): same texture on all 6 faces.
     * All faces have tintindex=0.
     */
    private BakedModel buildCubeAllModel(TextureAtlasSprite sprite) {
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
            ItemTransforms.NO_TRANSFORMS,
            ItemOverrides.EMPTY
        );
    }

    /**
     * Builds a cross model (like saplings): two crossed quads at 45-degree angles.
     * Both quads have tintindex=0.
     */
    private BakedModel buildCrossModel(TextureAtlasSprite sprite) {
        List<BakedQuad> generalQuads = new ArrayList<>();
        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, Collections.<BakedQuad>emptyList());
        }

        BlockFaceUV crossUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);

        // Diagonal 1: (0.8, 0, 0.8) to (15.2, 16, 15.2)
        Vector3f from1 = new Vector3f(0.8F, 0.0F, 0.8F);
        Vector3f to1 = new Vector3f(15.2F, 16.0F, 15.2F);
        BlockElementFace face1 = new BlockElementFace(null, 0, "#cross", crossUV);
        BakedQuad quad1 = FACE_BAKERY.bakeQuad(from1, to1, face1, sprite, Direction.NORTH, BlockModelRotation.X0_Y0, null, true, DYNAMIC_MODEL_LOC);
        generalQuads.add(quad1);
        // Back face of diagonal 1
        BakedQuad quad1b = FACE_BAKERY.bakeQuad(from1, to1, face1, sprite, Direction.SOUTH, BlockModelRotation.X0_Y0, null, true, DYNAMIC_MODEL_LOC);
        generalQuads.add(quad1b);

        // Diagonal 2: (0.8, 0, 15.2) to (15.2, 16, 0.8)
        Vector3f from2 = new Vector3f(0.8F, 0.0F, 15.2F);
        Vector3f to2 = new Vector3f(15.2F, 16.0F, 0.8F);
        BlockElementFace face2 = new BlockElementFace(null, 0, "#cross", crossUV);
        BakedQuad quad2 = FACE_BAKERY.bakeQuad(from2, to2, face2, sprite, Direction.WEST, BlockModelRotation.X0_Y0, null, true, DYNAMIC_MODEL_LOC);
        generalQuads.add(quad2);
        // Back face of diagonal 2
        BakedQuad quad2b = FACE_BAKERY.bakeQuad(from2, to2, face2, sprite, Direction.EAST, BlockModelRotation.X0_Y0, null, true, DYNAMIC_MODEL_LOC);
        generalQuads.add(quad2b);

        return new SimpleBakedModel(
            generalQuads,
            faceQuads,
            false,  // ambientOcclusion
            false,  // gui3d (cross models are flat in 3D)
            false,  // usesBlockLight
            sprite, // particle texture
            ItemTransforms.NO_TRANSFORMS,
            ItemOverrides.EMPTY
        );
    }

    /**
     * Builds a flat item model (like vanilla's generated item):
     * a single quad facing the camera with the full texture.
     * Used for sapling items in inventory/hand.
     */
    private BakedModel buildFlatItemModel(TextureAtlasSprite sprite) {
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
            ItemTransforms.NO_TRANSFORMS,
            ItemOverrides.EMPTY
        );
    }

    @Override
    public String toString() {
        return "TintedBlockModelLoader";
    }
}
