package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.StaffDefinition;
import com.bicbiomecraft.data.StaffDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.item.Item;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/**
 * Client-side registration for entity renderers, block/item models, and keybindings.
 *
 * Migrated to 1.8.9: ModelResourceLocation at net.minecraft.client.resources.model.
 * IRenderFactory registration before init. Model registration during preInit.
 *
 * In 1.8.9, block color tinting is handled via colorMultiplier()/getRenderColor()
 * on the block classes themselves (ParameterizedLogBlock, ParameterizedLeafBlock,
 * ParameterizedSaplingBlock), not via IBlockColor/IItemColor which was added in 1.9.
 */
public class ClientProxy {

    /**
     * Register the TintedBlockModelLoader so it can intercept model requests
     * for tinted vanilla tree blocks. Must be called early in preInit, before
     * any model baking occurs.
     */
    public static void registerTintedModelLoader() {
        ModelLoaderRegistry.registerLoader(new TintedBlockModelLoader());
    }

    /**
     * Register model resource locations for all blocks and items.
     * Must be called during preInit, after ModBlocks/ModItems.registerAll().
     */
    public static void registerModels() {
        registerBlockModels();
        registerItemModels();
    }

    // -------------------------------------------------------------------------
    // Block models (ItemBlock representations)
    // -------------------------------------------------------------------------

    private static void registerBlockModels() {
        // Ore blocks
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String name = stripNamespace(mat.id()) + "_ore";
            Block block = ModBlocks.get(mat.id() + "_ore");
            if (block != null) {
                registerBlockModel(block, name);
            }
        }

        // Log and leaf blocks
        java.util.Set<String> registered = new java.util.HashSet<String>();
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            if (registered.contains(tree.logBlockId())) continue;
            registered.add(tree.logBlockId());

            String baseName = stripNamespace(tree.id()).replace("_tree", "");

            Block log = ModBlocks.get(tree.logBlockId());
            Block leaf = ModBlocks.get(tree.leafBlockId());

            Block sapling = ModBlocks.get(tree.saplingId());

            if (tree.vanillaTreeType() != null && tree.isTinted()) {
                if (log != null) {
                    registerTintedLogStateMapper(log, baseName + "_log");
                    registerBlockModel(log, baseName + "_log");
                }
                if (leaf != null) {
                    registerTintedLeafStateMapper(leaf, baseName + "_leaf");
                    registerBlockModel(leaf, baseName + "_leaf");
                }
            } else {
                if (log != null) {
                    registerBlockModel(log, baseName + "_log");
                }
                if (leaf != null) {
                    registerBlockModel(leaf, baseName + "_leaf");
                }
            }
            // ALL saplings use dynamic models (tinted vanilla sapling texture)
            if (sapling != null) {
                registerTintedLeafStateMapper(sapling, baseName + "_sapling");
                registerBlockModel(sapling, baseName + "_sapling");
            }
        }
    }

    /**
     * Registers a custom state mapper for a tinted log block.
     * Maps all axis variants (y, x, z, none) to the same model name,
     * which TintedBlockModelLoader will intercept and generate.
     */
    private static void registerTintedLogStateMapper(final Block block, final String modelName) {
        ModelLoader.setCustomStateMapper(block, new StateMapperBase() {
            @Override
            protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                BlockLog.EnumAxis axis = (BlockLog.EnumAxis) state.getValue(BlockLog.LOG_AXIS);
                return new ModelResourceLocation(
                    BicBiomeCraft.MODID + ":" + modelName,
                    "axis=" + axis.getName()
                );
            }
        });
    }

    /**
     * Registers a custom state mapper for a tinted leaf block.
     * Leaf blocks have no interesting state variants -- maps to "normal".
     */
    private static void registerTintedLeafStateMapper(final Block block, final String modelName) {
        ModelLoader.setCustomStateMapper(block, new StateMapperBase() {
            @Override
            protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                return new ModelResourceLocation(
                    BicBiomeCraft.MODID + ":" + modelName,
                    "normal"
                );
            }
        });
    }

    private static void registerBlockModel(Block block, String registryName) {
        Item itemBlock = Item.getItemFromBlock(block);
        if (itemBlock != null) {
            ModelLoader.setCustomModelResourceLocation(itemBlock, 0,
                new ModelResourceLocation(BicBiomeCraft.MODID + ":" + registryName, "inventory"));
        }
    }

    // -------------------------------------------------------------------------
    // Item models (tools, armor, ingots, staffs)
    // -------------------------------------------------------------------------

    private static void registerItemModels() {
        // Per-material tools, armor, ingots
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String base = stripNamespace(mat.id());
            String[] suffixes = {
                "_sword", "_pickaxe", "_axe", "_spade", "_hoe",
                "_helmet", "_chestplate", "_leggings", "_boots", "_ingot"
            };
            for (String suffix : suffixes) {
                String name = base + suffix;
                registerItemModel(name);
            }
        }

        // Staffs
        for (StaffDefinition staff : StaffDefinitions.ALL) {
            String name = stripNamespace(staff.id());
            registerItemModel(name);
        }
    }

    private static void registerItemModel(String registryName) {
        Item item = ModItems.get(registryName);
        if (item != null) {
            ModelLoader.setCustomModelResourceLocation(item, 0,
                new ModelResourceLocation(BicBiomeCraft.MODID + ":" + registryName, "inventory"));
        }
    }

    // -------------------------------------------------------------------------
    // Entity renderers
    // -------------------------------------------------------------------------

    public static void registerRenderers() {
        // All mob textures are 64x32 (1.7.10 legacy format).
        // In 1.8.9, ModelBiped/ModelZombie default to 64x64, so we pass
        // the texture size to the constructor so UV coords are built correctly.
        // ModelZombie(0.0F, true) = 64x32; ModelBiped(0.0F, 0.0F, 64, 32) = 64x32.

        // ---- Humanoid hostile mobs (zombie model, 64x32 textures) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungMonster.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderBicBiomeMob(manager, new ModelZombie(0.0F, true), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_monster.png"));
                }
            });

        RenderingRegistry.registerEntityRenderingHandler(EntityTungSoulEater.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderBicBiomeMob(manager, new ModelZombie(0.0F, true), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_soul_eater.png"));
                }
            });

        RenderingRegistry.registerEntityRenderingHandler(EntityTungBoss.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderBicBiomeMob(manager, new ModelZombie(0.0F, true), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_evil_fire.png"));
                }
            });

        // ---- Humanoid mobs (biped model, 64x32 textures) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityWonderer.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderBicBiomeMob(manager, new ModelBiped(0.0F, 0.0F, 64, 32), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/wonderer.png"));
                }
            });

        RenderingRegistry.registerEntityRenderingHandler(EntityNinja.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderBicBiomeMob(manager, new ModelBiped(0.0F, 0.0F, 64, 32), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/ninja.png"));
                }
            });

        // ---- Turrets (custom box model) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungTurret.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderTurret(manager);
                }
            });

        // ---- Projectiles ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungFireball.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderProjectile(manager);
                }
            });
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
