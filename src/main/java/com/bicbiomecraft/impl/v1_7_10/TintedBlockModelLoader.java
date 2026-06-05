package com.bicbiomecraft.impl.v1_7_10;

import com.google.common.collect.ImmutableMap;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.ModelRotation;
import net.minecraft.util.EnumFacing;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ICustomModelLoader;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.IRetexturableModel;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.client.model.IModelState;

import com.google.common.base.Function;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Dynamic model loader for tinted vanilla tree blocks.
 *
 * Intercepts model requests for tinted blocks (e.g., blue_acacia_log, red_spruce_leaf)
 * and generates models at runtime by loading a base model (tinted_cube_column for logs,
 * block/leaves for leaves) and retexturing it with the appropriate vanilla tree texture.
 *
 * This eliminates the need for static JSON model and blockstate files for tinted blocks.
 * The tintindex:0 on all faces (inherited from tinted_cube_column / block/leaves) allows
 * IBlockColor to apply the zone's tint color at render time.
 *
 * For log blocks, axis rotation is handled by wrapping the model with the appropriate
 * ModelRotation state based on the variant string in the ModelResourceLocation.
 */
public class TintedBlockModelLoader implements ICustomModelLoader {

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

    /** Vanilla tree type texture names. */
    private static final Map<String, String[]> VANILLA_TEXTURES = new HashMap<String, String[]>();
    static {
        // { log_side, log_top, leaves, sapling }
        VANILLA_TEXTURES.put("oak",    new String[]{"minecraft:blocks/log_oak",    "minecraft:blocks/log_oak_top",    "minecraft:blocks/leaves_oak",    "minecraft:blocks/sapling_oak"});
        VANILLA_TEXTURES.put("birch",  new String[]{"minecraft:blocks/log_birch",  "minecraft:blocks/log_birch_top",  "minecraft:blocks/leaves_birch",  "minecraft:blocks/sapling_birch"});
        VANILLA_TEXTURES.put("spruce", new String[]{"minecraft:blocks/log_spruce", "minecraft:blocks/log_spruce_top", "minecraft:blocks/leaves_spruce", "minecraft:blocks/sapling_spruce"});
        VANILLA_TEXTURES.put("acacia", new String[]{"minecraft:blocks/log_acacia", "minecraft:blocks/log_acacia_top", "minecraft:blocks/leaves_acacia", "minecraft:blocks/sapling_acacia"});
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

    public TintedBlockModelLoader() {
        // Tinted vanilla type variants (birch/spruce/acacia × 7 colors): log + leaf + sapling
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
        // oak sapling texture — no custom sapling art exists.
        String oakSaplingTex = VANILLA_TEXTURES.get("oak")[3];
        for (String color : ALL_TREE_COLORS) {
            String saplingPath = color + "_sapling";
            if (!handledSaplingPaths.contains(saplingPath)) {
                configMap.put(saplingPath, new TextureConfig(oakSaplingTex, null));
                handledSaplingPaths.add(saplingPath);
            }
        }
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager) {
        // No-op: our models are generated programmatically
    }

    /**
     * Strips 1.8.9 path prefixes to get the bare block name.
     * ModelLoaderRegistry.getActualLocation prepends "models/" to model paths,
     * and getItemLocation prepends "item/" to item model paths.
     * Blockstate JSON model references come through as "models/block/<name>".
     */
    private static String stripPathPrefixes(String path) {
        if (path.startsWith("models/block/")) return path.substring(13);
        if (path.startsWith("models/item/"))  return path.substring(12);
        if (path.startsWith("item/"))         return path.substring(5);
        if (path.startsWith("block/"))        return path.substring(6);
        return path;
    }

    @Override
    public boolean accepts(ResourceLocation modelLocation) {
        if (!"bicbiomecraft".equals(modelLocation.getResourceDomain())) {
            return false;
        }
        String path = stripPathPrefixes(modelLocation.getResourcePath());
        return handledLogPaths.contains(path) || handledLeafPaths.contains(path) || handledSaplingPaths.contains(path);
    }

    @Override
    public IModel loadModel(ResourceLocation modelLocation) throws java.io.IOException {
        String path = stripPathPrefixes(modelLocation.getResourcePath());
        System.out.println("[TintedLoader] loadModel: " + modelLocation + " (path=" + path + ")");

        TextureConfig config = configMap.get(path);
        if (config == null) {
            throw new RuntimeException("TintedBlockModelLoader: no config for " + path);
        }

        boolean isLog = handledLogPaths.contains(path);

        // Determine axis rotation for log blocks from the variant string
        ModelRotation rotation = ModelRotation.X0_Y0;
        if (isLog && modelLocation instanceof ModelResourceLocation) {
            String variant = ((ModelResourceLocation) modelLocation).getVariant();
            if ("axis=x".equals(variant)) {
                rotation = ModelRotation.X90_Y90;
            } else if ("axis=z".equals(variant)) {
                rotation = ModelRotation.X90_Y0;
            }
            // axis=y and axis=none use X0_Y0 (no rotation)
        }

        // Detect if this is an item model request (models/item/ path)
        boolean isItemModel = modelLocation.getResourcePath().startsWith("models/item/")
                           || modelLocation.getResourcePath().startsWith("item/");

        if (isLog) {
            return loadTintedLogModel(config, rotation);
        } else if (handledSaplingPaths.contains(path)) {
            if (isItemModel) {
                return loadTintedSaplingItemModel(config);
            }
            return loadTintedSaplingModel(config);
        } else {
            return loadTintedLeafModel(config);
        }
    }

    /**
     * Loads the cube_column base model and wraps it with texture overrides.
     * Uses vanilla block/cube_column (which has proper display transforms via parent chain)
     * instead of our custom tinted_cube_column, to preserve hand/GUI sizing.
     */
    private IModel loadTintedLogModel(TextureConfig config, final ModelRotation rotation) throws java.io.IOException {
        ResourceLocation baseModelLoc = new ResourceLocation("minecraft", "block/cube_column");
        IModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);

        ImmutableMap<String, String> texMap = ImmutableMap.of(
            "side", config.texture1,
            "end", config.texture2
        );

        IModel result = new TextureOverrideModel(baseModel, texMap);
        if (rotation != ModelRotation.X0_Y0) {
            result = new RotatedModelWrapper(result, rotation);
        }
        return result;
    }

    /**
     * Loads the block/leaves base model with texture overrides.
     */
    private IModel loadTintedLeafModel(TextureConfig config) throws java.io.IOException {
        ResourceLocation baseModelLoc = new ResourceLocation("minecraft", "block/leaves");
        IModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);

        return new TextureOverrideModel(baseModel, ImmutableMap.of(
            "all", config.texture1
        ));
    }

    /** Block model for saplings placed in-world: cross shape with tintindex. */
    private IModel loadTintedSaplingModel(TextureConfig config) throws java.io.IOException {
        ResourceLocation baseModelLoc = new ResourceLocation("bicbiomecraft", "block/tinted_cross");
        IModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);

        return new TextureOverrideModel(baseModel, ImmutableMap.of(
            "cross", config.texture1
        ));
    }

    /** Item model for saplings in inventory: flat sprite like vanilla saplings. */
    private IModel loadTintedSaplingItemModel(TextureConfig config) throws java.io.IOException {
        ResourceLocation baseModelLoc = new ResourceLocation("builtin/generated");
        IModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);

        return new TextureOverrideModel(baseModel, ImmutableMap.of(
            "layer0", config.texture1
        ), false);
    }

    @Override
    public String toString() {
        return "TintedBlockModelLoader";
    }

    /** Simple config holder for texture parameters. */
    private static final class TextureConfig {
        final String texture1; // side (log) or all (leaf)
        final String texture2; // end (log) or null (leaf)

        TextureConfig(String texture1, String texture2) {
            this.texture1 = texture1;
            this.texture2 = texture2;
        }
    }

    /**
     * Wraps an IModel to swap texture lookups at bake time.
     * Unlike IRetexturableModel.retexture(), this preserves the full parent chain
     * (and therefore display transforms) because it delegates bake() to the original
     * model and only intercepts the texture getter function.
     */
    private static final class TextureOverrideModel implements IModel {
        private final IModel delegate;
        private final ImmutableMap<String, String> textureOverrides;
        private final boolean applyBlockTransforms;

        TextureOverrideModel(IModel delegate, ImmutableMap<String, String> textureOverrides) {
            this(delegate, textureOverrides, true);
        }

        TextureOverrideModel(IModel delegate, ImmutableMap<String, String> textureOverrides, boolean applyBlockTransforms) {
            this.delegate = delegate;
            this.textureOverrides = textureOverrides;
            this.applyBlockTransforms = applyBlockTransforms;
        }

        @Override
        public Collection<ResourceLocation> getDependencies() {
            return delegate.getDependencies();
        }

        @Override
        public Collection<ResourceLocation> getTextures() {
            // Include both original textures and our override textures
            Set<ResourceLocation> textures = new HashSet<ResourceLocation>(delegate.getTextures());
            for (String tex : textureOverrides.values()) {
                textures.add(new ResourceLocation(tex));
            }
            return textures;
        }

        @Override
        public net.minecraftforge.client.model.IFlexibleBakedModel bake(IModelState state, VertexFormat format,
                                final Function<ResourceLocation, TextureAtlasSprite> bakedTextureGetter) {
            net.minecraftforge.client.model.IFlexibleBakedModel baked;
            if (delegate instanceof IRetexturableModel) {
                IModel retextured = ((IRetexturableModel) delegate).retexture(textureOverrides);
                baked = retextured.bake(state, format, bakedTextureGetter);
            } else {
                baked = delegate.bake(state, format, bakedTextureGetter);
            }
            if (applyBlockTransforms) {
                // Wrap with thirdperson display transform so block items render at
                // correct scale in hand. Skip for item-style models (saplings).
                return new TransformFixedBakedModel(baked);
            }
            return baked;
        }

        @Override
        public IModelState getDefaultState() {
            return delegate.getDefaultState();
        }
    }

    /**
     * Thirdperson display transform matching vanilla item/oak_log.json.
     * In 1.8.9, block item models need an explicit thirdperson transform
     * to render at the correct scale in hand. Without it, blocks render
     * at full 1:1 scale which looks oversized.
     */
    @SuppressWarnings("deprecation")
    private static final ItemCameraTransforms BLOCK_ITEM_TRANSFORMS = new ItemCameraTransforms(
        new net.minecraft.client.renderer.block.model.ItemTransformVec3f(
            new org.lwjgl.util.vector.Vector3f(10, -45, 170),
            new org.lwjgl.util.vector.Vector3f(0, 1.5f / 16f, -2.75f / 16f),
            new org.lwjgl.util.vector.Vector3f(0.375f, 0.375f, 0.375f)),  // thirdperson
        net.minecraft.client.renderer.block.model.ItemTransformVec3f.DEFAULT,  // firstperson
        net.minecraft.client.renderer.block.model.ItemTransformVec3f.DEFAULT,  // head
        net.minecraft.client.renderer.block.model.ItemTransformVec3f.DEFAULT,  // gui
        net.minecraft.client.renderer.block.model.ItemTransformVec3f.DEFAULT,  // ground
        net.minecraft.client.renderer.block.model.ItemTransformVec3f.DEFAULT   // fixed
    );

    /**
     * Wraps a baked model to override its display transforms with the standard
     * block transforms. Delegates all quad/texture methods to the inner model.
     */
    private static final class TransformFixedBakedModel implements net.minecraftforge.client.model.IFlexibleBakedModel {
        private final net.minecraftforge.client.model.IFlexibleBakedModel inner;

        TransformFixedBakedModel(net.minecraftforge.client.model.IFlexibleBakedModel inner) {
            this.inner = inner;
        }

        @Override
        public java.util.List<BakedQuad> getFaceQuads(EnumFacing face) { return inner.getFaceQuads(face); }
        @Override
        public java.util.List<BakedQuad> getGeneralQuads() { return inner.getGeneralQuads(); }
        @Override
        public boolean isAmbientOcclusion() { return inner.isAmbientOcclusion(); }
        @Override
        public boolean isGui3d() { return true; }
        @Override
        public boolean isBuiltInRenderer() { return inner.isBuiltInRenderer(); }
        @Override
        public TextureAtlasSprite getParticleTexture() { return inner.getParticleTexture(); }

        @Override
        @SuppressWarnings("deprecation")
        public ItemCameraTransforms getItemCameraTransforms() { return BLOCK_ITEM_TRANSFORMS; }

        @Override
        public VertexFormat getFormat() { return inner.getFormat(); }
    }

    /**
     * Wraps an IModel to override its default state with a specific rotation.
     * Used to apply axis rotation (X, Z) to log block models without blockstate JSON.
     */
    private static final class RotatedModelWrapper implements IModel {
        private final IModel delegate;
        private final ModelRotation rotation;

        RotatedModelWrapper(IModel delegate, ModelRotation rotation) {
            this.delegate = delegate;
            this.rotation = rotation;
        }

        @Override
        public Collection<ResourceLocation> getDependencies() {
            return delegate.getDependencies();
        }

        @Override
        public Collection<ResourceLocation> getTextures() {
            return delegate.getTextures();
        }

        @Override
        public net.minecraftforge.client.model.IFlexibleBakedModel bake(IModelState state, VertexFormat format,
                                Function<ResourceLocation, TextureAtlasSprite> bakedTextureGetter) {
            return delegate.bake(rotation, format, bakedTextureGetter);
        }

        @Override
        public IModelState getDefaultState() {
            return rotation;
        }
    }
}
