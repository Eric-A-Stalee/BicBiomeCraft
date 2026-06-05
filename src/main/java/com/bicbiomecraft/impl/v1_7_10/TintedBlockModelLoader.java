package com.bicbiomecraft.impl.v1_7_10;

import com.google.common.collect.ImmutableMap;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.model.ModelRotation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ICustomModelLoader;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.IRetexturableModel;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.common.model.IModelState;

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
     * Strips path prefixes added by ModelLoaderRegistry.getActualLocation().
     * In 1.9.4, getActualLocation prepends "models/" to non-ModelResourceLocation paths,
     * and item model loading adds "item/" before that. Block model loading adds "block/".
     * We need the bare block name to match against our handled paths.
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
    public IModel loadModel(ResourceLocation modelLocation) throws Exception {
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

        // Detect if this is an item model request (models/item/ path prefix)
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
     * Loads the tinted_cube_column base model, retextures it with vanilla log textures,
     * and wraps it with axis rotation if needed.
     */
    private IModel loadTintedLogModel(TextureConfig config, final ModelRotation rotation) throws Exception {
        ResourceLocation baseModelLoc = new ResourceLocation("bicbiomecraft", "block/tinted_cube_column");
        System.out.println("[TintedLoader] loading base log model: " + baseModelLoc);
        IModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);
        System.out.println("[TintedLoader] base log model loaded: " + baseModel.getClass().getName());

        IModel retextured;
        if (baseModel instanceof IRetexturableModel) {
            retextured = ((IRetexturableModel) baseModel).retexture(ImmutableMap.of(
                "side", config.texture1,
                "end", config.texture2
            ));
        } else {
            System.err.println("[BicBiomeCraft] WARNING: tinted_cube_column model is not retexturable");
            retextured = baseModel;
        }

        // If no rotation needed, return the model directly
        if (rotation == ModelRotation.X0_Y0) {
            return retextured;
        }

        // Wrap with rotation
        return new RotatedModelWrapper(retextured, rotation);
    }

    /**
     * Loads the block/leaves base model and retextures it with vanilla leaf textures.
     */
    private IModel loadTintedLeafModel(TextureConfig config) throws Exception {
        ResourceLocation baseModelLoc = new ResourceLocation("minecraft", "block/leaves");
        System.out.println("[TintedLoader] loading base leaf model: " + baseModelLoc);
        IModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);
        System.out.println("[TintedLoader] base leaf model loaded: " + baseModel.getClass().getName());

        if (baseModel instanceof IRetexturableModel) {
            return ((IRetexturableModel) baseModel).retexture(ImmutableMap.of(
                "all", config.texture1
            ));
        }

        System.err.println("[BicBiomeCraft] WARNING: block/leaves model is not retexturable");
        return baseModel;
    }

    /** Block model for saplings placed in-world: cross shape with tintindex. */
    private IModel loadTintedSaplingModel(TextureConfig config) throws Exception {
        ResourceLocation baseModelLoc = new ResourceLocation("bicbiomecraft", "block/tinted_cross");
        IModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);

        if (baseModel instanceof IRetexturableModel) {
            return ((IRetexturableModel) baseModel).retexture(ImmutableMap.of(
                "cross", config.texture1
            ));
        }

        System.err.println("[BicBiomeCraft] WARNING: block/tinted_cross model is not retexturable");
        return baseModel;
    }

    /** Item model for saplings in inventory: flat sprite like vanilla saplings. */
    private IModel loadTintedSaplingItemModel(TextureConfig config) throws Exception {
        ResourceLocation baseModelLoc = new ResourceLocation("builtin/generated");
        IModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);

        if (baseModel instanceof IRetexturableModel) {
            return ((IRetexturableModel) baseModel).retexture(ImmutableMap.of(
                "layer0", config.texture1
            ));
        }

        System.err.println("[BicBiomeCraft] WARNING: builtin/generated model is not retexturable");
        return baseModel;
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
        public IBakedModel bake(IModelState state, VertexFormat format,
                                Function<ResourceLocation, TextureAtlasSprite> bakedTextureGetter) {
            // Bake with our rotation state instead of the delegate's default
            return delegate.bake(rotation, format, bakedTextureGetter);
        }

        @Override
        public IModelState getDefaultState() {
            return rotation;
        }
    }
}
