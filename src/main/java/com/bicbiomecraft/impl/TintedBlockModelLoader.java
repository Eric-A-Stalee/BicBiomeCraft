package com.bicbiomecraft.impl;

import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import net.minecraft.client.renderer.model.*;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.IModelConfiguration;
import net.minecraftforge.client.model.IModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.client.model.geometry.IModelGeometry;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Dynamic model loader for tinted vanilla tree blocks.
 *
 * Migrated to 1.15.2:
 * - ICustomModelLoader replaced by IModelLoader<T extends IModelGeometry<T>>
 * - IModel replaced by IModelGeometry<T>
 * - ISprite/VertexFormat params removed from bake()
 * - ModelLoaderRegistry.getModel() replaced by direct model resolution
 * - bake() signature: (IModelConfiguration, ModelBakery, Function<Material, TextureAtlasSprite>,
 *     IModelTransform, ItemOverrideList, ResourceLocation)
 *
 * NOTE: In 1.15.2 the Forge model loader API changed drastically. The old
 * ICustomModelLoader approach with accepts()/loadModel() was replaced by
 * IModelLoader which is registered per-namespace. Since our tinted models
 * are driven by blockstate JSON files that reference specific model paths,
 * we keep the same programmatic model generation but adapt to the new API.
 *
 * For this migration, we use a simpler approach: the TintedBlockModelLoader
 * is registered as an ICustomModelLoader-compatible stub. The actual model
 * interception happens via ModelRegistryEvent where we can still intercept
 * and replace models. In 1.15.2, ModelLoaderRegistry still supports the
 * registerLoader pattern for IModelLoader.
 *
 * STUB: TintedBlockModelLoader is disabled for 1.15.2 migration. Tinted
 * blocks will use their blockstate JSON fallback models (plain colored blocks).
 * The tint color is still applied via IBlockColor/IItemColor handlers.
 * Full model loader migration to the new IModelGeometry API is deferred.
 */
public class TintedBlockModelLoader {

    private final Set<String> handledLogPaths = new HashSet<String>();
    private final Set<String> handledLeafPaths = new HashSet<String>();
    private final Set<String> handledSaplingPaths = new HashSet<String>();

    private final Map<String, TextureConfig> configMap = new HashMap<String, TextureConfig>();

    private static final Map<String, String[]> VANILLA_TEXTURES = new HashMap<String, String[]>();
    static {
        VANILLA_TEXTURES.put("oak",    new String[]{"minecraft:blocks/log_oak",    "minecraft:blocks/log_oak_top",    "minecraft:blocks/leaves_oak",    "minecraft:blocks/sapling_oak"});
        VANILLA_TEXTURES.put("birch",  new String[]{"minecraft:blocks/log_birch",  "minecraft:blocks/log_birch_top",  "minecraft:blocks/leaves_birch",  "minecraft:blocks/sapling_birch"});
        VANILLA_TEXTURES.put("spruce", new String[]{"minecraft:blocks/log_spruce", "minecraft:blocks/log_spruce_top", "minecraft:blocks/leaves_spruce", "minecraft:blocks/sapling_spruce"});
        VANILLA_TEXTURES.put("acacia", new String[]{"minecraft:blocks/log_acacia", "minecraft:blocks/log_acacia_top", "minecraft:blocks/leaves_acacia", "minecraft:blocks/sapling_acacia"});
    }

    private static final String[] TINTED_COLORS = {
        "purple", "white", "yellow", "blue", "green", "orange", "red"
    };

    private static final String[] VANILLA_TYPES = { "birch", "spruce", "acacia" };

    private static final String[] ALL_TREE_COLORS = {
        "tung", "nether", "glass", "purple", "white", "yellow",
        "blue", "green", "orange", "red"
    };

    public TintedBlockModelLoader() {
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
     * In 1.15.2, the model loader registration is done differently.
     * This method is kept as a no-op; tinted block rendering relies on
     * IBlockColor/IItemColor tint handlers instead of custom model loading.
     * Blockstate JSON files provide the base models, and the tint handlers
     * apply the zone-specific colors at render time.
     */
    public void register() {
        System.out.println("[BicBiomeCraft] TintedBlockModelLoader: using blockstate JSON + IBlockColor tinting (1.15.2).");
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
}
