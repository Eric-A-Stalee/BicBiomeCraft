package com.bicbiomecraft.impl;

import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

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
 * Migrated to 1.18.2:
 * - ModelBakeEvent still exists (Forge 40.x), fires on mod bus.
 * - IBakedModel -> BakedModel
 * - ModelRotation -> BlockModelRotation
 * - IModelTransform -> ModelState
 * - BlockPartFace -> BlockElementFace
 * - AtlasTexture -> TextureAtlas
 * - ItemCameraTransforms -> ItemTransforms
 * - ItemOverrideList -> ItemOverrides
 * - Vector3f -> com.mojang.math.Vector3f
 * - ResourceLocation: net.minecraft.resources (same as 1.16.5)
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

    /** Non-oak vanilla tree types that need tinted blocks. */
    private static final String[] VANILLA_TYPES = { "birch", "spruce", "acacia" };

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
    }

    /**
     * Registers this loader on the mod event bus for ModelBakeEvent.
     * Called from RegistrationHandler during model registration.
     */
    public void register() {
        System.out.println("[BicBiomeCraft] TintedBlockModelLoader: registered for ModelBakeEvent (dynamic model generation, 1.18.2).");
    }

    /**
     * ModelBakeEvent handler: generates and injects baked models for all tinted blocks.
     * This fires during resource reload (including texture pack changes), ensuring
     * models are always regenerated with the correct textures.
     */
    @SubscribeEvent
    public void onModelBake(ModelBakeEvent event) {
        Map<ResourceLocation, BakedModel> registry = event.getModelRegistry();
        TextureAtlas blockAtlas = Minecraft.getInstance().getModelManager()
            .getAtlas(TextureAtlas.LOCATION_BLOCKS);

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

            // axis=y (default upright)
            BakedModel yModel = buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X0_Y0);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + logPath, "axis=y"), yModel);

            // axis=x (rotated 90 around Z)
            BakedModel xModel = buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X90_Y90);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + logPath, "axis=x"), xModel);

            // axis=z (rotated 90 around X)
            BakedModel zModel = buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X90_Y0);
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

            BakedModel leafModel = buildCubeAllModel(leafSprite);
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

            BakedModel crossModel = buildCrossModel(saplingSprite);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + saplingPath, "stage=0"), crossModel);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + saplingPath, "stage=1"), crossModel);

            // Inventory model: flat sprite (generated item model style)
            BakedModel itemModel = buildFlatItemModel(saplingSprite);
            registry.put(new ModelResourceLocation("bicbiomecraft:" + saplingPath, "inventory"), itemModel);

            saplingCount++;
        }

        System.out.println("[BicBiomeCraft] ModelBakeEvent: generated " + logCount + " log models (x3 axes), "
            + leafCount + " leaf models, " + saplingCount + " sapling models -- all with tintindex=0.");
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

        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, new ArrayList<BakedQuad>());
        }

        ResourceLocation fakeModelLoc = new ResourceLocation("bicbiomecraft", "dynamic_log");

        for (Direction dir : Direction.values()) {
            TextureAtlasSprite sprite = (dir == Direction.UP || dir == Direction.DOWN) ? topSprite : sideSprite;
            BlockElementFace face = new BlockElementFace(dir, 0, "#side", fullUV);
            BakedQuad quad = FACE_BAKERY.bakeQuad(from, to, face, sprite, dir, rotation, null, true, fakeModelLoc);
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

        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, new ArrayList<BakedQuad>());
        }

        ResourceLocation fakeModelLoc = new ResourceLocation("bicbiomecraft", "dynamic_leaf");

        for (Direction dir : Direction.values()) {
            BlockElementFace face = new BlockElementFace(dir, 0, "#all", fullUV);
            BakedQuad quad = FACE_BAKERY.bakeQuad(from, to, face, sprite, dir, BlockModelRotation.X0_Y0, null, true, fakeModelLoc);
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
        List<BakedQuad> generalQuads = new ArrayList<BakedQuad>();
        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
        for (Direction dir : Direction.values()) {
            faceQuads.put(dir, Collections.<BakedQuad>emptyList());
        }

        ResourceLocation fakeModelLoc = new ResourceLocation("bicbiomecraft", "dynamic_cross");
        BlockFaceUV crossUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);

        // Diagonal 1: (0.8, 0, 0.8) to (15.2, 16, 15.2)
        Vector3f from1 = new Vector3f(0.8F, 0.0F, 0.8F);
        Vector3f to1 = new Vector3f(15.2F, 16.0F, 15.2F);
        BlockElementFace face1 = new BlockElementFace(null, 0, "#cross", crossUV);
        BakedQuad quad1 = FACE_BAKERY.bakeQuad(from1, to1, face1, sprite, Direction.NORTH, BlockModelRotation.X0_Y0, null, true, fakeModelLoc);
        generalQuads.add(quad1);
        // Back face of diagonal 1
        BakedQuad quad1b = FACE_BAKERY.bakeQuad(from1, to1, face1, sprite, Direction.SOUTH, BlockModelRotation.X0_Y0, null, true, fakeModelLoc);
        generalQuads.add(quad1b);

        // Diagonal 2: (0.8, 0, 15.2) to (15.2, 16, 0.8)
        Vector3f from2 = new Vector3f(0.8F, 0.0F, 15.2F);
        Vector3f to2 = new Vector3f(15.2F, 16.0F, 0.8F);
        BlockElementFace face2 = new BlockElementFace(null, 0, "#cross", crossUV);
        BakedQuad quad2 = FACE_BAKERY.bakeQuad(from2, to2, face2, sprite, Direction.WEST, BlockModelRotation.X0_Y0, null, true, fakeModelLoc);
        generalQuads.add(quad2);
        // Back face of diagonal 2
        BakedQuad quad2b = FACE_BAKERY.bakeQuad(from2, to2, face2, sprite, Direction.EAST, BlockModelRotation.X0_Y0, null, true, fakeModelLoc);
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

        BlockElementFace face = new BlockElementFace(null, 0, "#layer0", fullUV);
        BakedQuad quadSouth = FACE_BAKERY.bakeQuad(from, to, face, sprite, Direction.SOUTH, BlockModelRotation.X0_Y0, null, true, fakeModelLoc);
        generalQuads.add(quadSouth);
        BakedQuad quadNorth = FACE_BAKERY.bakeQuad(from, to, face, sprite, Direction.NORTH, BlockModelRotation.X0_Y0, null, true, fakeModelLoc);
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
