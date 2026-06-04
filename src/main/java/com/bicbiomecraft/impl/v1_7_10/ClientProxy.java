package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.StaffDefinition;
import com.bicbiomecraft.data.StaffDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import net.minecraft.block.Block;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client-side registration for entity renderers, block/item models, and keybindings.
 *
 * Migrated to 1.8.9: RenderingRegistry.registerEntityRenderingHandler now takes
 * an IRenderFactory instead of a Render instance directly. Each factory creates
 * the renderer when the render manager is available.
 *
 * Model registration must happen during preInit (before model baking).
 */
public class ClientProxy {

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
            if (log != null) {
                registerBlockModel(log, baseName + "_log");
            }

            Block leaf = ModBlocks.get(tree.leafBlockId());
            if (leaf != null) {
                registerBlockModel(leaf, baseName + "_leaf");
            }
        }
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
