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
import net.minecraftforge.eventbus.api.IEventBus;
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
 * - ICustomModelLoader does NOT work in 1.14.4 -- accepts() never called for
 *   models referenced from blockstate JSONs. Uses ModelBakeEvent instead.
 * - GlStateManager methods renamed (translate->translatef, etc.)
 */
public class ClientProxy {

    /**
     * Register the TintedBlockModelLoader on the mod event bus for ModelBakeEvent.
     * In 1.14.4, ICustomModelLoader.accepts() is never called for models referenced
     * from blockstate JSONs. ModelBakeEvent fires after textures are stitched,
     * allowing us to generate and inject baked models directly.
     *
     * Must be called from the mod constructor where FMLJavaModLoadingContext is valid.
     */
    public static void registerTintedModelLoader(IEventBus modBus) {
        TintedBlockModelLoader loader = new TintedBlockModelLoader();
        modBus.register(loader);
        loader.register();
    }

    /**
     * Register model resource locations for blocks and items.
     * Block models are driven by blockstate JSON files.
     * Tinted block models are generated programmatically via ModelBakeEvent.
     * Item models use the registry name convention.
     */
    public static void registerModels() {
        // In 1.14.4, models are loaded based on registry names:
        //   blockstates/<registryname>.json -> block models (point to model paths)
        //   models/item/<registryname>.json -> item models
        // TintedBlockModelLoader generates and injects baked models via ModelBakeEvent.
        System.out.println("[BicBiomeCraft] Model registration: using JSON blockstates + ModelBakeEvent.");
    }

    // -------------------------------------------------------------------------
    // Entity renderers
    // -------------------------------------------------------------------------

    public static void registerRenderers() {
        // All mob textures are 64x32 (1.7.10 legacy format).
        // BipedModel(0.0F, 0.0F, 64, 32) = 64x32 texture layout.
        // ZombieModel is NOT used because its isAggressive() casts to ZombieEntity,
        // which ClassCastExceptions on our MonsterEntity subclasses.

        // ---- TungMonster: ground-based, uses BipedModel (leg animation is fine) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungMonster.class,
            new net.minecraftforge.fml.client.registry.IRenderFactory<EntityTungMonster>() {
                public net.minecraft.client.renderer.entity.EntityRenderer<? super EntityTungMonster> createRenderFor(EntityRendererManager manager) {
                    return new RenderBicBiomeMob(manager, new BipedModel(0.0F, 0.0F, 64, 32), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_monster.png"));
                }
            });

        // ---- Soul Eater and Boss: flying entities, suppress leg animation ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungSoulEater.class,
            new net.minecraftforge.fml.client.registry.IRenderFactory<EntityTungSoulEater>() {
                public net.minecraft.client.renderer.entity.EntityRenderer<? super EntityTungSoulEater> createRenderFor(EntityRendererManager manager) {
                    return new RenderBicBiomeMob(manager, createFlyingBipedModel(), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_soul_eater.png"));
                }
            });

        RenderingRegistry.registerEntityRenderingHandler(EntityTungBoss.class,
            new net.minecraftforge.fml.client.registry.IRenderFactory<EntityTungBoss>() {
                public net.minecraft.client.renderer.entity.EntityRenderer<? super EntityTungBoss> createRenderFor(EntityRendererManager manager) {
                    return new RenderBicBiomeMob(manager, createFlyingBipedModel(), 0.5F,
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
        RenderingRegistry.registerEntityRenderingHandler(ParameterizedProjectile.class,
            (IRenderFactory) manager -> new RenderProjectile(manager));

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

        // Also collect tinted huge saplings
        if (ModBlocks.hugeSaplingBlocks != null) {
            for (Block hugeSap : ModBlocks.hugeSaplingBlocks) {
                if (hugeSap instanceof ParameterizedHugeSaplingBlock) {
                    ParameterizedHugeSaplingBlock hsb = (ParameterizedHugeSaplingBlock) hugeSap;
                    if (hsb.getNormalTree().tintColor() != 0) {
                        tintedSaplings.add(hugeSap);
                    }
                }
            }
        }

        if (!tintedSaplings.isEmpty()) {
            blockColors.register(
                new IBlockColor() {
                    public int getColor(BlockState state, net.minecraft.world.IEnviromentBlockReader worldIn, BlockPos pos, int tintIndex) {
                        if (tintIndex == 0) {
                            if (state.getBlock() instanceof ParameterizedSaplingBlock) {
                                return ((ParameterizedSaplingBlock) state.getBlock()).getTintColor();
                            }
                            if (state.getBlock() instanceof ParameterizedHugeSaplingBlock) {
                                return ((ParameterizedHugeSaplingBlock) state.getBlock()).getNormalTree().tintColor();
                            }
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

        // Also collect tinted huge saplings for item color
        if (ModBlocks.hugeSaplingBlocks != null) {
            for (Block hugeSap : ModBlocks.hugeSaplingBlocks) {
                if (hugeSap instanceof ParameterizedHugeSaplingBlock) {
                    ParameterizedHugeSaplingBlock hsb = (ParameterizedHugeSaplingBlock) hugeSap;
                    if (hsb.getNormalTree().tintColor() != 0) {
                        tintedSaplings.add(hugeSap);
                    }
                }
            }
        }

        if (!tintedSaplings.isEmpty()) {
            itemColors.register(
                new IItemColor() {
                    public int getColor(ItemStack stack, int tintIndex) {
                        if (tintIndex == 0) {
                            Block block = Block.getBlockFromItem(stack.getItem());
                            if (block instanceof ParameterizedSaplingBlock) {
                                return ((ParameterizedSaplingBlock) block).getTintColor();
                            }
                            if (block instanceof ParameterizedHugeSaplingBlock) {
                                return ((ParameterizedHugeSaplingBlock) block).getNormalTree().tintColor();
                            }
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

    /**
     * Creates a BipedModel for flying entities that suppresses leg/arm swing animation.
     * Calls super.setRotationAngles() with limbSwingAmount=0 so legs stay in the default pose,
     * giving a floating/hovering appearance instead of running-in-the-air.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BipedModel createFlyingBipedModel() {
        return new BipedModel(0.0F, 0.0F, 64, 32) {
            @Override
            public void setRotationAngles(net.minecraft.entity.Entity entity, float limbSwing,
                                           float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
                // Zero out limbSwingAmount to suppress walking animation
                super.setRotationAngles(entity, 0.0F, 0.0F, ageInTicks, netHeadYaw, headPitch, scale);
            }
        };
    }

    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
