package com.bicbiomecraft.impl;

import com.google.common.collect.ImmutableMap;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.IUnbakedModel;
import net.minecraft.client.renderer.model.ModelResourceLocation;
import net.minecraft.client.renderer.model.ModelRotation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ICustomModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.common.model.IModelState;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Dynamic model loader for tinted vanilla tree blocks.
 *
 * Migrated to 1.13.2:
 * - ICustomModelLoader.loadModel() returns IUnbakedModel
 * - IModel.bake() signature changed: adds Function<RL, IUnbakedModel> param
 * - IModel.getTextures() -> IUnbakedModel.getTextures(Function, Set)
 * - IModel.getDependencies() -> IUnbakedModel.getOverrideLocations()
 * - RotatedModelWrapper implements IUnbakedModel (extends IModel<IUnbakedModel>)
 */
public class TintedBlockModelLoader implements ICustomModelLoader {

    private final Set<String> handledLogPaths = new HashSet<String>();
    private final Set<String> handledLeafPaths = new HashSet<String>();
    private final Set<String> handledSaplingPaths = new HashSet<String>();

    private final Map<String, TextureConfig> configMap = new HashMap<String, TextureConfig>();

    private static final Map<String, String[]> VANILLA_TEXTURES = new HashMap<String, String[]>();
    static {
        // 1.13+ texture paths: block/ (not blocks/), name_type (not type_name)
        // { log_side, log_top, leaves, sapling }
        VANILLA_TEXTURES.put("oak",    new String[]{"minecraft:block/oak_log",    "minecraft:block/oak_log_top",    "minecraft:block/oak_leaves",    "minecraft:block/oak_sapling"});
        VANILLA_TEXTURES.put("birch",  new String[]{"minecraft:block/birch_log",  "minecraft:block/birch_log_top",  "minecraft:block/birch_leaves",  "minecraft:block/birch_sapling"});
        VANILLA_TEXTURES.put("spruce", new String[]{"minecraft:block/spruce_log", "minecraft:block/spruce_log_top", "minecraft:block/spruce_leaves", "minecraft:block/spruce_sapling"});
        VANILLA_TEXTURES.put("acacia", new String[]{"minecraft:block/acacia_log", "minecraft:block/acacia_log_top", "minecraft:block/acacia_leaves", "minecraft:block/acacia_sapling"});
    }

    private static final String[] TINTED_COLORS = {
        "purple", "white", "yellow", "blue", "green", "orange", "red"
    };

    private static final String[] VANILLA_TYPES = { "birch", "spruce", "acacia" };

    /** Colors that use tinted oak textures (block names: {color}_log, {color}_leaf). */
    private static final String[] OAK_TINTED_COLORS = {
        "blue", "green", "orange", "red"
    };

    private static final String[] ALL_TREE_COLORS = {
        "tung", "nether", "glass", "purple", "white", "yellow",
        "blue", "green", "orange", "red"
    };

    public TintedBlockModelLoader() {
        // Tinted birch/spruce/acacia: {color}_{type}_log, {color}_{type}_leaf, {color}_{type}_sapling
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

        // Tinted oak: {color}_log, {color}_leaf (no "oak" in the name)
        String[] oakTextures = VANILLA_TEXTURES.get("oak");
        for (String color : OAK_TINTED_COLORS) {
            String logPath = color + "_log";
            configMap.put(logPath, new TextureConfig(oakTextures[0], oakTextures[1]));
            handledLogPaths.add(logPath);

            String leafPath = color + "_leaf";
            configMap.put(leafPath, new TextureConfig(oakTextures[2], null));
            handledLeafPaths.add(leafPath);
        }

        // Saplings: all tree colors get tinted oak sapling texture
        String oakSaplingTex = oakTextures[3];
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

    @Override
    public boolean accepts(ResourceLocation modelLocation) {
        if (!"bicbiomecraft".equals(modelLocation.getNamespace())) {
            return false;
        }
        String path = modelLocation.getPath();
        return handledLogPaths.contains(path) || handledLeafPaths.contains(path) || handledSaplingPaths.contains(path);
    }

    @Override
    public IUnbakedModel loadModel(ResourceLocation modelLocation) throws Exception {
        String path = modelLocation.getPath();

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
        }

        boolean isItemModel = false;
        if (modelLocation instanceof ModelResourceLocation) {
            isItemModel = "inventory".equals(((ModelResourceLocation) modelLocation).getVariant());
        }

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

    private IUnbakedModel loadTintedLogModel(TextureConfig config, final ModelRotation rotation) throws Exception {
        ResourceLocation baseModelLoc = new ResourceLocation("bicbiomecraft", "block/tinted_cube_column");
        IUnbakedModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);

        IUnbakedModel retextured = baseModel.retexture(ImmutableMap.of(
            "side", config.texture1,
            "end", config.texture2
        ));

        if (rotation == ModelRotation.X0_Y0) {
            return retextured;
        }

        return new RotatedModelWrapper(retextured, rotation);
    }

    private IUnbakedModel loadTintedLeafModel(TextureConfig config) throws Exception {
        ResourceLocation baseModelLoc = new ResourceLocation("minecraft", "block/leaves");
        IUnbakedModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);

        return baseModel.retexture(ImmutableMap.of(
            "all", config.texture1
        ));
    }

    private IUnbakedModel loadTintedSaplingModel(TextureConfig config) throws Exception {
        ResourceLocation baseModelLoc = new ResourceLocation("bicbiomecraft", "block/tinted_cross");
        IUnbakedModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);

        return baseModel.retexture(ImmutableMap.of(
            "cross", config.texture1
        ));
    }

    private IUnbakedModel loadTintedSaplingItemModel(TextureConfig config) throws Exception {
        ResourceLocation baseModelLoc = new ResourceLocation("builtin/generated");
        IUnbakedModel baseModel = ModelLoaderRegistry.getModel(baseModelLoc);

        return baseModel.retexture(ImmutableMap.of(
            "layer0", config.texture1
        ));
    }

    @Override
    public String toString() {
        return "TintedBlockModelLoader";
    }

    private static final class TextureConfig {
        final String texture1;
        final String texture2;

        TextureConfig(String texture1, String texture2) {
            this.texture1 = texture1;
            this.texture2 = texture2;
        }
    }

    /**
     * Wraps an IUnbakedModel to override its default state with a specific rotation.
     * In 1.14.4, IUnbakedModel extends IModel<IUnbakedModel>.
     * bake() takes (ModelBakery, Function<RL, TextureAtlasSprite>, ISprite) -- no VertexFormat.
     * ModelRotation implements ISprite, so we pass it directly as the rotation state.
     */
    private static final class RotatedModelWrapper implements IUnbakedModel {
        private final IUnbakedModel delegate;
        private final ModelRotation rotation;

        RotatedModelWrapper(IUnbakedModel delegate, ModelRotation rotation) {
            this.delegate = delegate;
            this.rotation = rotation;
        }

        @Override
        public Collection<ResourceLocation> getDependencies() {
            return delegate.getDependencies();
        }

        @Override
        public Collection<ResourceLocation> getTextures(Function<ResourceLocation, IUnbakedModel> modelGetter, Set<String> missingTextureErrors) {
            return delegate.getTextures(modelGetter, missingTextureErrors);
        }

        @Override
        @javax.annotation.Nullable
        public IBakedModel bake(net.minecraft.client.renderer.model.ModelBakery bakery,
                                Function<ResourceLocation, TextureAtlasSprite> spriteGetter,
                                net.minecraft.client.renderer.texture.ISprite state,
                                net.minecraft.client.renderer.vertex.VertexFormat format) {
            // Bake with our rotation state instead of the delegate's default
            return delegate.bake(bakery, spriteGetter, rotation, format);
        }

        @Override
        public IModelState getDefaultState() {
            return rotation;
        }
    }
}
