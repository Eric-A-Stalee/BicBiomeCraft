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
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.bus.api.SubscribeEvent;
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
 * Migrated to 1.19.4:
 * - ModelEvent.ModifyBakingResult (Forge 45.x) fires on a WORKER THREAD
 * - org.joml.Vector3f (same as 1.19.3+)
 * - event.getModels() returns Map<ResourceLocation, BakedModel>
 *
 * IMPORTANT: ModifyBakingResult fires before the ModelManager has updated its atlases.
 * Minecraft.getInstance().getModelManager().getAtlas() returns stale/empty data.
 * Sprites must be extracted from already-baked vanilla models in the registry instead.
 */
public class TintedBlockModelLoader {

    private final Set<String> handledLogPaths = new HashSet<>();
    private final Set<String> handledLeafPaths = new HashSet<>();
    private final Set<String> handledSaplingPaths = new HashSet<>();
    private final Map<String, String> sourceTypeMap = new HashMap<>();
    private final Map<String, ResourceLocation> hugeSaplingTextures = new HashMap<>();

    private static final Map<String, ModelResourceLocation[]> VANILLA_MODEL_KEYS = new HashMap<>();
    static {
        VANILLA_MODEL_KEYS.put("oak", new ModelResourceLocation[]{
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "oak_log"), "axis=y"),
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "oak_leaves"), ""),
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "oak_sapling"), "stage=0")
        });
        VANILLA_MODEL_KEYS.put("birch", new ModelResourceLocation[]{
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "birch_log"), "axis=y"),
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "birch_leaves"), ""),
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "birch_sapling"), "stage=0")
        });
        VANILLA_MODEL_KEYS.put("spruce", new ModelResourceLocation[]{
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "spruce_log"), "axis=y"),
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "spruce_leaves"), ""),
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "spruce_sapling"), "stage=0")
        });
        VANILLA_MODEL_KEYS.put("acacia", new ModelResourceLocation[]{
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "acacia_log"), "axis=y"),
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "acacia_leaves"), ""),
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "acacia_sapling"), "stage=0")
        });
        VANILLA_MODEL_KEYS.put("jungle", new ModelResourceLocation[]{
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "jungle_log"), "axis=y"),
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "jungle_leaves"), ""),
            new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minecraft", "jungle_sapling"), "stage=0")
        });
    }

    private static final String[] TINTED_COLORS = {
        "purple", "white", "yellow", "blue", "green", "orange", "red"
    };
    private static final String[] VANILLA_TYPES = { "birch", "spruce", "acacia" };
    private static final String[] OAK_TINTED_COLORS = { "blue", "green", "orange", "red" };
    private static final String[] ALL_TREE_COLORS = {
        "tung", "nether", "glass", "purple", "white", "yellow",
        "blue", "green", "orange", "red"
    };
    /**
     * Regular saplings that ship genuine V7.0 art via static JSON models
     * (models/block+item/<color>_sapling.json) instead of dynamically
     * generated tinted oak-sprite models. Traceability (mod_tung.java sprite
     * indices, per the texture audit): glass=32 (image_part_033),
     * nether=33 (034), purple=34 (035), tung=35 (036), yellow=36 (037),
     * white=37 (038) — each copied to textures/block/<color>_sapling.png.
     */
    private static final Set<String> STATIC_ART_SAPLING_COLORS = new HashSet<>(java.util.Arrays.asList(
        "tung", "nether", "glass", "purple", "white", "yellow"
    ));

    private static final FaceBakery FACE_BAKERY = new FaceBakery();
    private static final ResourceLocation DYNAMIC_MODEL_LOC = ResourceLocation.fromNamespaceAndPath("bicbiomecraft", "dynamic_tinted");

    public TintedBlockModelLoader() {
        for (String color : TINTED_COLORS) {
            for (String type : VANILLA_TYPES) {
                sourceTypeMap.put(color + "_" + type + "_log", type);
                handledLogPaths.add(color + "_" + type + "_log");
                sourceTypeMap.put(color + "_" + type + "_leaf", type);
                handledLeafPaths.add(color + "_" + type + "_leaf");
                sourceTypeMap.put(color + "_" + type + "_sapling", type);
                handledSaplingPaths.add(color + "_" + type + "_sapling");
            }
        }
        for (String color : OAK_TINTED_COLORS) {
            sourceTypeMap.put(color + "_log", "oak");
            handledLogPaths.add(color + "_log");
            sourceTypeMap.put(color + "_leaf", "oak");
            handledLeafPaths.add(color + "_leaf");
        }
        for (String color : ALL_TREE_COLORS) {
            // USER DECISION (playtest 2026-06-12, started with white): the six
            // custom tree families have genuine V7.0 REGULAR sapling art
            // (image_part_033..038) — a tint multiplied over the green vanilla
            // oak sapling sprite can never reproduce it. These saplings use
            // static JSON models referencing the named texture copies (see
            // STATIC_ART_SAPLING_COLORS for the sprite-index traceability) and
            // are excluded from dynamic oak-sprite generation here. NOT the
            // huge-sapling art — regular and huge saplings are distinct items
            // with distinct art.
            if (STATIC_ART_SAPLING_COLORS.contains(color)) continue;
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
            hugeSaplingTextures.put(hugePath, ResourceLocation.fromNamespaceAndPath("bicbiomecraft", texPath));
            handledSaplingPaths.add(hugePath);
        }
        // Huge saplings: 4 tinted colors use tinted jungle sapling
        for (String color : OAK_TINTED_COLORS) {
            String hugePath = "huge_" + color + "_sapling";
            sourceTypeMap.put(hugePath, "jungle");
            handledSaplingPaths.add(hugePath);
        }
    }

    public void register() {
        System.out.println("[BicBiomeCraft] TintedBlockModelLoader: registered for ModelEvent.ModifyBakingResult (dynamic model generation, 1.19.4).");
    }

    @SubscribeEvent
    public void onModelBake(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> registry = event.getModels();

        Map<String, TextureAtlasSprite> logSideSprites = new HashMap<>();
        Map<String, TextureAtlasSprite> logTopSprites = new HashMap<>();
        Map<String, TextureAtlasSprite> leafSprites = new HashMap<>();
        Map<String, TextureAtlasSprite> saplingSprites = new HashMap<>();
        Map<String, ItemTransforms> logTransforms = new HashMap<>();
        Map<String, ItemTransforms> leafTransforms = new HashMap<>();
        Map<String, ItemTransforms> saplingTransforms = new HashMap<>();

        for (Map.Entry<String, ModelResourceLocation[]> entry : VANILLA_MODEL_KEYS.entrySet()) {
            String type = entry.getKey();
            ModelResourceLocation[] keys = entry.getValue();

            BakedModel logModel = registry.get(keys[0]);
            if (logModel != null) {
                logSideSprites.put(type, extractSprite(logModel, Direction.NORTH));
                logTopSprites.put(type, extractSprite(logModel, Direction.UP));
                logTransforms.put(type, logModel.getTransforms());
            } else {
                System.out.println("[BicBiomeCraft] WARN: Vanilla log model not found: " + keys[0]);
            }

            BakedModel leafModel = registry.get(keys[1]);
            if (leafModel != null) {
                TextureAtlasSprite ls = extractSprite(leafModel, Direction.NORTH);
                if (ls == null) ls = leafModel.getParticleIcon();
                leafSprites.put(type, ls);
                leafTransforms.put(type, leafModel.getTransforms());
            } else {
                for (Map.Entry<ModelResourceLocation, BakedModel> regEntry : registry.entrySet()) {
                    ModelResourceLocation mrl = regEntry.getKey();
                    if (mrl.id().getNamespace().equals(keys[1].id().getNamespace())
                            && mrl.id().getPath().equals(keys[1].id().getPath())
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
                if (!leafSprites.containsKey(type)) {
                    System.out.println("[BicBiomeCraft] WARN: Vanilla leaf model not found for type " + type);
                }
            }

            BakedModel saplingModel = registry.get(keys[2]);
            if (saplingModel != null) {
                saplingSprites.put(type, extractGeneralSprite(saplingModel));
                saplingTransforms.put(type, saplingModel.getTransforms());
            } else {
                System.out.println("[BicBiomeCraft] WARN: Vanilla sapling model not found: " + keys[2]);
            }
        }

        int logCount = 0, leafCount = 0, saplingCount = 0;

        for (String logPath : handledLogPaths) {
            String type = sourceTypeMap.get(logPath);
            if (type == null) continue;
            TextureAtlasSprite sideSprite = logSideSprites.get(type);
            TextureAtlasSprite topSprite = logTopSprites.get(type);
            if (sideSprite == null || topSprite == null) continue;
            ItemTransforms xform = logTransforms.getOrDefault(type, ItemTransforms.NO_TRANSFORMS);
            BakedModel yModel = buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X0_Y0, xform);
            registry.put(new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("bicbiomecraft", logPath), "axis=y"), yModel);
            registry.put(new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("bicbiomecraft", logPath), "axis=x"),
                buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X90_Y90, xform));
            registry.put(new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("bicbiomecraft", logPath), "axis=z"),
                buildCubeColumnModel(sideSprite, topSprite, BlockModelRotation.X90_Y0, xform));
            registry.put(new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("bicbiomecraft", logPath), "inventory"), yModel);
            logCount++;
        }

        for (String leafPath : handledLeafPaths) {
            String type = sourceTypeMap.get(leafPath);
            if (type == null) continue;
            TextureAtlasSprite leafSprite = leafSprites.get(type);
            if (leafSprite == null) continue;
            ItemTransforms xform = leafTransforms.getOrDefault(type, ItemTransforms.NO_TRANSFORMS);
            BakedModel leafModel = buildCubeAllModel(leafSprite, xform);
            registry.put(new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("bicbiomecraft", leafPath), ""), leafModel);
            registry.put(new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("bicbiomecraft", leafPath), "inventory"), leafModel);
            leafCount++;
        }

        // Get block atlas for loading custom huge sapling textures.
        // In 1.21.1 the atlas may not be initialized during ModifyBakingResult
        // (getSprite throws IllegalStateException). Custom-art huge saplings
        // fall back to their static JSON models in that case.
        TextureAtlas blockAtlas = null;
        try {
            blockAtlas = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS);
        } catch (Exception ignored) {}

        for (String saplingPath : handledSaplingPaths) {
            TextureAtlasSprite sapSprite = null;

            if (hugeSaplingTextures.containsKey(saplingPath)) {
                if (blockAtlas != null) {
                    try {
                        sapSprite = blockAtlas.getSprite(hugeSaplingTextures.get(saplingPath));
                    } catch (Exception ignored) {}
                }
            } else {
                // Normal saplings and tinted huge saplings: use extracted vanilla sprite
                String type = sourceTypeMap.get(saplingPath);
                if (type == null) continue;
                sapSprite = saplingSprites.get(type);
            }

            if (sapSprite == null) {
                if (hugeSaplingTextures.containsKey(saplingPath)) {
                    // Known 1.19.3+ quirk: getAtlas() is stale during ModifyBakingResult.
                    // Custom-art huge saplings have static JSON blockstate+model fallbacks
                    // (assets/bicbiomecraft/models/block/huge_*_sapling.json), so the
                    // JSON-baked model in the registry is kept as-is.
                    System.out.println("[BicBiomeCraft] " + saplingPath
                        + ": atlas sprite unavailable at bake time — using static JSON model.");
                } else {
                    System.out.println("[BicBiomeCraft] WARN: Could not get sapling sprite for " + saplingPath);
                }
                continue;
            }

            String type = sourceTypeMap.get(saplingPath);
            ItemTransforms xform = (type != null) ? saplingTransforms.getOrDefault(type, ItemTransforms.NO_TRANSFORMS) : ItemTransforms.NO_TRANSFORMS;
            BakedModel crossModel = buildCrossModel(sapSprite, xform);

            // Huge saplings use "ready=false/true" variants; normal saplings use empty variant
            if (saplingPath.startsWith("huge_")) {
                registry.put(new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("bicbiomecraft", saplingPath), "ready=false"), crossModel);
                registry.put(new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("bicbiomecraft", saplingPath), "ready=true"), crossModel);
            } else {
                registry.put(new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("bicbiomecraft", saplingPath), ""), crossModel);
            }

            BakedModel itemModel = buildFlatItemModel(sapSprite, xform);
            registry.put(new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("bicbiomecraft", saplingPath), "inventory"), itemModel);
            saplingCount++;
        }

        System.out.println("[BicBiomeCraft] ModelEvent.ModifyBakingResult: generated " + logCount + " log models (x3 axes), "
            + leafCount + " leaf models, " + saplingCount + " sapling models -- all with tintindex=0.");
    }

    private static TextureAtlasSprite extractSprite(BakedModel model, Direction face) {
        List<BakedQuad> quads = model.getQuads(null, face, net.minecraft.util.RandomSource.create(0));
        if (quads != null && !quads.isEmpty()) return quads.get(0).getSprite();
        return model.getParticleIcon();
    }

    private static TextureAtlasSprite extractGeneralSprite(BakedModel model) {
        List<BakedQuad> quads = model.getQuads(null, null, net.minecraft.util.RandomSource.create(0));
        if (quads != null && !quads.isEmpty()) return quads.get(0).getSprite();
        return model.getParticleIcon();
    }

    private BakedModel buildCubeColumnModel(TextureAtlasSprite sideSprite, TextureAtlasSprite topSprite,
                                             ModelState rotation, ItemTransforms transforms) {
        Vector3f from = new Vector3f(0.0F, 0.0F, 0.0F);
        Vector3f to = new Vector3f(16.0F, 16.0F, 16.0F);
        BlockFaceUV fullUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);
        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) faceQuads.put(dir, new ArrayList<>());
        for (Direction dir : Direction.values()) {
            TextureAtlasSprite sprite = (dir == Direction.UP || dir == Direction.DOWN) ? topSprite : sideSprite;
            BlockElementFace face = new BlockElementFace(dir, 0, "#side", fullUV);
            faceQuads.get(dir).add(FACE_BAKERY.bakeQuad(from, to, face, sprite, dir, rotation, null, true));
        }
        return new SimpleBakedModel(Collections.emptyList(), faceQuads, true, true, false, sideSprite, transforms, ItemOverrides.EMPTY);
    }

    private BakedModel buildCubeAllModel(TextureAtlasSprite sprite, ItemTransforms transforms) {
        Vector3f from = new Vector3f(0.0F, 0.0F, 0.0F);
        Vector3f to = new Vector3f(16.0F, 16.0F, 16.0F);
        BlockFaceUV fullUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);
        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) faceQuads.put(dir, new ArrayList<>());
        for (Direction dir : Direction.values()) {
            BlockElementFace face = new BlockElementFace(dir, 0, "#all", fullUV);
            faceQuads.get(dir).add(FACE_BAKERY.bakeQuad(from, to, face, sprite, dir, BlockModelRotation.X0_Y0, null, true));
        }
        return new SimpleBakedModel(Collections.emptyList(), faceQuads, false, true, false, sprite, transforms, ItemOverrides.EMPTY);
    }

    private BakedModel buildCrossModel(TextureAtlasSprite sprite, ItemTransforms transforms) {
        List<BakedQuad> generalQuads = new ArrayList<>();
        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) faceQuads.put(dir, Collections.emptyList());
        float p0 = 0.8F / 16.0F, p1 = 15.2F / 16.0F;
        generalQuads.add(buildCrossQuad(sprite, p0,0,p0, p1,0,p1, p1,1,p1, p0,1,p0));
        generalQuads.add(buildCrossQuad(sprite, p1,0,p1, p0,0,p0, p0,1,p0, p1,1,p1));
        generalQuads.add(buildCrossQuad(sprite, p1,0,p0, p0,0,p1, p0,1,p1, p1,1,p0));
        generalQuads.add(buildCrossQuad(sprite, p0,0,p1, p1,0,p0, p1,1,p0, p0,1,p1));
        return new SimpleBakedModel(generalQuads, faceQuads, false, false, false, sprite, transforms, ItemOverrides.EMPTY);
    }

    private static BakedQuad buildCrossQuad(TextureAtlasSprite sprite,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float x2, float y2, float z2, float x3, float y3, float z3) {
        int[] vertexData = new int[32];
        putVertex(vertexData, 0, x0, y0, z0, sprite.getU0(), sprite.getV1(), sprite);
        putVertex(vertexData, 1, x1, y1, z1, sprite.getU1(), sprite.getV1(), sprite);
        putVertex(vertexData, 2, x2, y2, z2, sprite.getU1(), sprite.getV0(), sprite);
        putVertex(vertexData, 3, x3, y3, z3, sprite.getU0(), sprite.getV0(), sprite);
        return new BakedQuad(vertexData, 0, Direction.UP, sprite, false);
    }

    private static void putVertex(int[] data, int index, float x, float y, float z,
                                   float u, float v, TextureAtlasSprite sprite) {
        int i = index * 8;
        data[i]     = Float.floatToRawIntBits(x);
        data[i + 1] = Float.floatToRawIntBits(y);
        data[i + 2] = Float.floatToRawIntBits(z);
        data[i + 3] = 0xFFFFFFFF;
        data[i + 4] = Float.floatToRawIntBits(u);
        data[i + 5] = Float.floatToRawIntBits(v);
        data[i + 6] = 0;
        data[i + 7] = 0;
    }

    private BakedModel buildFlatItemModel(TextureAtlasSprite sprite, ItemTransforms transforms) {
        List<BakedQuad> generalQuads = new ArrayList<>();
        Map<Direction, List<BakedQuad>> faceQuads = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) faceQuads.put(dir, Collections.emptyList());
        BlockFaceUV fullUV = new BlockFaceUV(new float[]{0, 0, 16, 16}, 0);
        Vector3f from = new Vector3f(0.0F, 0.0F, 7.5F), to = new Vector3f(16.0F, 16.0F, 8.5F);
        BlockElementFace face = new BlockElementFace(null, 0, "#layer0", fullUV);
        generalQuads.add(FACE_BAKERY.bakeQuad(from, to, face, sprite, Direction.SOUTH, BlockModelRotation.X0_Y0, null, true));
        generalQuads.add(FACE_BAKERY.bakeQuad(from, to, face, sprite, Direction.NORTH, BlockModelRotation.X0_Y0, null, true));
        return new SimpleBakedModel(generalQuads, faceQuads, false, false, false, sprite, transforms, ItemOverrides.EMPTY);
    }

    @Override
    public String toString() { return "TintedBlockModelLoader"; }
}
