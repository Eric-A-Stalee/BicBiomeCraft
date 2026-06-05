package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.StaffDefinition;
import com.bicbiomecraft.data.StaffDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.color.BlockColors;
import net.minecraft.client.renderer.color.IBlockColor;
import net.minecraft.client.renderer.color.IItemColor;
import net.minecraft.client.renderer.color.ItemColors;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.entity.model.ZombieModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client-side registration for entity renderers, block/item models, and keybindings.
 *
 * Migrated to 1.13.2:
 * - StateMapperBase removed -- blockstate JSON files drive model selection
 * - setCustomModelResourceLocation removed -- item models from registry name
 * - setCustomStateMapper removed
 * - Model/item registration now relies on JSON blockstate files + ICustomModelLoader
 * - GlStateManager methods renamed (translate->translatef, etc.)
 */
public class ClientProxy {

    /**
     * Register the TintedBlockModelLoader so it can intercept model requests
     * for tinted vanilla tree blocks.
     */
    public static void registerTintedModelLoader() {
        ModelLoaderRegistry.registerLoader(new TintedBlockModelLoader());
    }

    /**
     * Register model resource locations for blocks and items.
     * In 1.13.2, block models are driven by blockstate JSON files and
     * ICustomModelLoader. Item models use the registry name convention.
     * Explicit setCustomModelResourceLocation is no longer available.
     */
    public static void registerModels() {
        // In 1.13.2, models are loaded based on registry names:
        //   blockstates/<registryname>.json -> block models
        //   models/item/<registryname>.json -> item models
        // TintedBlockModelLoader intercepts tinted block requests via accepts().
        // No explicit registration calls needed.
        System.out.println("[BicBiomeCraft] Model registration: using JSON blockstates + TintedBlockModelLoader.");
    }

    // -------------------------------------------------------------------------
    // Entity renderers
    // -------------------------------------------------------------------------

    public static void registerRenderers() {
        // All mob textures are 64x32 (1.7.10 legacy format).
        // ZombieModel(0.0F, true) = 64x32; BipedModel(0.0F, 0.0F, 64, 32) = 64x32.

        // ---- Humanoid hostile mobs (zombie model, 64x32 textures) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungMonster.class,
            new net.minecraftforge.fml.client.registry.IRenderFactory<EntityTungMonster>() {
                public net.minecraft.client.renderer.entity.EntityRenderer<? super EntityTungMonster> createRenderFor(EntityRendererManager manager) {
                    return new RenderBicBiomeMob(manager, new ZombieModel(0.0F, true), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_monster.png"));
                }
            });

        RenderingRegistry.registerEntityRenderingHandler(EntityTungSoulEater.class,
            new net.minecraftforge.fml.client.registry.IRenderFactory<EntityTungSoulEater>() {
                public net.minecraft.client.renderer.entity.EntityRenderer<? super EntityTungSoulEater> createRenderFor(EntityRendererManager manager) {
                    return new RenderBicBiomeMob(manager, new ZombieModel(0.0F, true), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_soul_eater.png"));
                }
            });

        RenderingRegistry.registerEntityRenderingHandler(EntityTungBoss.class,
            new net.minecraftforge.fml.client.registry.IRenderFactory<EntityTungBoss>() {
                public net.minecraft.client.renderer.entity.EntityRenderer<? super EntityTungBoss> createRenderFor(EntityRendererManager manager) {
                    return new RenderBicBiomeMob(manager, new ZombieModel(0.0F, true), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_evil_fire.png"));
                }
            });

        // ---- Humanoid mobs (biped model, 64x32 textures) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityWonderer.class,
            new net.minecraftforge.fml.client.registry.IRenderFactory<EntityWonderer>() {
                public net.minecraft.client.renderer.entity.EntityRenderer<? super EntityWonderer> createRenderFor(EntityRendererManager manager) {
                    return new RenderBicBiomeMob(manager, new BipedModel(0.0F, 0.0F, 64, 32), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/wonderer.png"));
                }
            });

        RenderingRegistry.registerEntityRenderingHandler(EntityNinja.class,
            new net.minecraftforge.fml.client.registry.IRenderFactory<EntityNinja>() {
                public net.minecraft.client.renderer.entity.EntityRenderer<? super EntityNinja> createRenderFor(EntityRendererManager manager) {
                    return new RenderBicBiomeMob(manager, new BipedModel(0.0F, 0.0F, 64, 32), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/ninja.png"));
                }
            });

        // ---- Turrets (custom box model) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungTurret.class,
            new net.minecraftforge.fml.client.registry.IRenderFactory<EntityTungTurret>() {
                public net.minecraft.client.renderer.entity.EntityRenderer<? super EntityTungTurret> createRenderFor(EntityRendererManager manager) {
                    return new RenderTurret(manager);
                }
            });

        // ---- Projectiles ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungFireball.class,
            new net.minecraftforge.fml.client.registry.IRenderFactory<EntityTungFireball>() {
                public net.minecraft.client.renderer.entity.EntityRenderer<? super EntityTungFireball> createRenderFor(EntityRendererManager manager) {
                    return new RenderProjectile(manager);
                }
            });

        // ---- F3 Debug Overlay ----
        MinecraftForge.EVENT_BUS.register(new SubBiomeOverlay());
    }

    // -------------------------------------------------------------------------
    // Block color tinting (for tinted tree variants)
    // -------------------------------------------------------------------------

    /**
     * Register block color handlers for tinted tree blocks.
     * Called from ColorHandlerEvent.Block, which provides the BlockColors
     * instance at the correct point in the lifecycle (after Minecraft init).
     */
    public static void registerBlockColors(BlockColors blockColors) {
        java.util.List<Block> tintedLogs = new java.util.ArrayList<Block>();
        java.util.List<Block> tintedLeaves = new java.util.ArrayList<Block>();
        java.util.List<Block> tintedSaplings = new java.util.ArrayList<Block>();

        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            if (!tree.isTinted()) continue;
            if (seen.contains(tree.logBlockId())) continue;
            seen.add(tree.logBlockId());

            Block log = ModBlocks.get(tree.logBlockId());
            if (log != null) tintedLogs.add(log);

            Block leaf = ModBlocks.get(tree.leafBlockId());
            if (leaf != null) tintedLeaves.add(leaf);
        }

        if (!tintedLogs.isEmpty()) {
            blockColors.register(
                new IBlockColor() {
                    public int getColor(BlockState state, net.minecraft.world.IEnviromentBlockReader worldIn, BlockPos pos, int tintIndex) {
                        if (tintIndex == 0 && state.getBlock() instanceof ParameterizedLogBlock) {
                            return ((ParameterizedLogBlock) state.getBlock()).getTintColor();
                        }
                        return 0xFFFFFF;
                    }
                },
                tintedLogs.toArray(new Block[0])
            );
        }

        if (!tintedLeaves.isEmpty()) {
            blockColors.register(
                new IBlockColor() {
                    public int getColor(BlockState state, net.minecraft.world.IEnviromentBlockReader worldIn, BlockPos pos, int tintIndex) {
                        if (tintIndex == 0 && state.getBlock() instanceof ParameterizedLeafBlock) {
                            return ((ParameterizedLeafBlock) state.getBlock()).getTintColor();
                        }
                        return 0xFFFFFF;
                    }
                },
                tintedLeaves.toArray(new Block[0])
            );
        }

        // Collect ALL saplings (custom + tinted) for color registration
        java.util.Set<String> sapSeen = new java.util.HashSet<String>();
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            if (tree.saplingId() == null) continue;
            if (sapSeen.contains(tree.saplingId())) continue;
            sapSeen.add(tree.saplingId());
            Block sapling = ModBlocks.get(tree.saplingId());
            if (sapling != null) tintedSaplings.add(sapling);
        }

        if (!tintedSaplings.isEmpty()) {
            blockColors.register(
                new IBlockColor() {
                    public int getColor(BlockState state, net.minecraft.world.IEnviromentBlockReader worldIn, BlockPos pos, int tintIndex) {
                        if (tintIndex == 0 && state.getBlock() instanceof ParameterizedSaplingBlock) {
                            return ((ParameterizedSaplingBlock) state.getBlock()).getTintColor();
                        }
                        return 0xFFFFFF;
                    }
                },
                tintedSaplings.toArray(new Block[0])
            );
        }
    }

    /**
     * Register item color handlers for tinted tree blocks.
     * Called from ColorHandlerEvent.Item, which provides the ItemColors
     * instance at the correct point in the lifecycle (after Minecraft init).
     */
    public static void registerItemColors(ItemColors itemColors) {
        java.util.List<Block> tintedLogs = new java.util.ArrayList<Block>();
        java.util.List<Block> tintedLeaves = new java.util.ArrayList<Block>();
        java.util.List<Block> tintedSaplings = new java.util.ArrayList<Block>();

        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            if (!tree.isTinted()) continue;
            if (seen.contains(tree.logBlockId())) continue;
            seen.add(tree.logBlockId());

            Block log = ModBlocks.get(tree.logBlockId());
            if (log != null) tintedLogs.add(log);

            Block leaf = ModBlocks.get(tree.leafBlockId());
            if (leaf != null) tintedLeaves.add(leaf);
        }

        if (!tintedLogs.isEmpty()) {
            itemColors.register(
                new IItemColor() {
                    public int getColor(ItemStack stack, int tintIndex) {
                        if (tintIndex == 0 && Block.getBlockFromItem(stack.getItem()) instanceof ParameterizedLogBlock) {
                            return ((ParameterizedLogBlock) Block.getBlockFromItem(stack.getItem())).getTintColor();
                        }
                        return 0xFFFFFF;
                    }
                },
                tintedLogs.toArray(new Block[0])
            );
        }

        if (!tintedLeaves.isEmpty()) {
            itemColors.register(
                new IItemColor() {
                    public int getColor(ItemStack stack, int tintIndex) {
                        if (tintIndex == 0 && Block.getBlockFromItem(stack.getItem()) instanceof ParameterizedLeafBlock) {
                            return ((ParameterizedLeafBlock) Block.getBlockFromItem(stack.getItem())).getTintColor();
                        }
                        return 0xFFFFFF;
                    }
                },
                tintedLeaves.toArray(new Block[0])
            );
        }

        // Collect ALL saplings (custom + tinted) for item color registration
        java.util.Set<String> sapSeen = new java.util.HashSet<String>();
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            if (tree.saplingId() == null) continue;
            if (sapSeen.contains(tree.saplingId())) continue;
            sapSeen.add(tree.saplingId());
            Block sapling = ModBlocks.get(tree.saplingId());
            if (sapling != null) tintedSaplings.add(sapling);
        }

        if (!tintedSaplings.isEmpty()) {
            itemColors.register(
                new IItemColor() {
                    public int getColor(ItemStack stack, int tintIndex) {
                        if (tintIndex == 0 && Block.getBlockFromItem(stack.getItem()) instanceof ParameterizedSaplingBlock) {
                            return ((ParameterizedSaplingBlock) Block.getBlockFromItem(stack.getItem())).getTintColor();
                        }
                        return 0xFFFFFF;
                    }
                },
                tintedSaplings.toArray(new Block[0])
            );
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
