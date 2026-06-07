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
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client-side registration for entity renderers, block/item models, and keybindings.
 *
 * Migrated to 1.15.2:
 * - StateMapperBase removed -- blockstate JSON files drive model selection
 * - setCustomModelResourceLocation removed -- item models from registry name
 * - setCustomStateMapper removed
 * - Model/item registration now relies on JSON blockstate files + ModelBakeEvent
 * - GlStateManager methods renamed (translate->translatef, etc.)
 */
public class ClientProxy {

    /** Singleton instance of the tinted model loader for event bus registration. */
    private static TintedBlockModelLoader tintedModelLoader;

    /**
     * Register the TintedBlockModelLoader.
     * In 1.15.2, ICustomModelLoader was removed. Instead, we subscribe to
     * ModelBakeEvent and programmatically inject baked models into the registry.
     * The loader must be registered on the MOD event bus (not Forge bus)
     * because ModelBakeEvent fires on the mod bus.
     */
    public static void registerTintedModelLoader(net.minecraftforge.eventbus.api.IEventBus modBus) {
        tintedModelLoader = new TintedBlockModelLoader();
        modBus.register(tintedModelLoader);
        tintedModelLoader.register();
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

    /**
     * Registers render layers for blocks that need transparency (leaves, saplings).
     * Without this, leaves render as opaque solid blocks.
     * Called from FMLClientSetupEvent.
     */
    public static void registerRenderLayers() {
        // Glass logs are translucent (crystalline tree trunks)
        if (ModBlocks.logBlocks != null) {
            for (Block log : ModBlocks.logBlocks) {
                if (log instanceof ParameterizedLogBlock
                        && ((ParameterizedLogBlock) log).getTree().id().contains("glass")) {
                    RenderTypeLookup.setRenderLayer(log, RenderType.getTranslucent());
                }
            }
        }
        int leafCount = 0, sapCount = 0;
        if (ModBlocks.leafBlocks != null) {
            for (Block leaf : ModBlocks.leafBlocks) {
                if (leaf != null) {
                    RenderTypeLookup.setRenderLayer(leaf, RenderType.getCutoutMipped());
                    leafCount++;
                }
            }
        }
        if (ModBlocks.saplingBlocks != null) {
            for (Block sap : ModBlocks.saplingBlocks) {
                if (sap != null) {
                    RenderTypeLookup.setRenderLayer(sap, RenderType.getCutout());
                    sapCount++;
                }
            }
        }
        int cloudCount = 0;
        if (ModBlocks.cloudBlocks != null) {
            for (Block cloud : ModBlocks.cloudBlocks) {
                if (cloud != null) {
                    RenderTypeLookup.setRenderLayer(cloud, RenderType.getTranslucent());
                    cloudCount++;
                }
            }
        }
        int plantCount = 0;
        if (ModBlocks.plantBlocks != null) {
            for (Block plant : ModBlocks.plantBlocks) {
                if (plant != null) {
                    RenderTypeLookup.setRenderLayer(plant, RenderType.getCutout());
                    plantCount++;
                }
            }
        }
        int mossCount = 0;
        if (ModBlocks.mossBlocks != null) {
            for (Block moss : ModBlocks.mossBlocks) {
                if (moss != null) {
                    RenderTypeLookup.setRenderLayer(moss, RenderType.getCutout());
                    mossCount++;
                }
            }
        }
        int hugeSapCount = 0;
        if (ModBlocks.hugeSaplingBlocks != null) {
            for (Block hugeSap : ModBlocks.hugeSaplingBlocks) {
                if (hugeSap != null) {
                    RenderTypeLookup.setRenderLayer(hugeSap, RenderType.getCutout());
                    hugeSapCount++;
                }
            }
        }
        System.out.println("[BicBiomeCraft] Render layers: " + leafCount + " leaves, " + sapCount + " saplings, " + cloudCount + " clouds, " + plantCount + " plants, " + mossCount + " moss, " + hugeSapCount + " huge saplings.");
    }

    // -------------------------------------------------------------------------
    // Entity renderers
    // -------------------------------------------------------------------------

    /**
     * Creates a BipedModel that suppresses leg/arm swing animation for flying mobs.
     * Without this, flying entities animate as if walking.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BipedModel createFlyingBipedModel() {
        return new BipedModel(0.0F) {
            @Override
            public void setRotationAngles(net.minecraft.entity.LivingEntity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
                super.setRotationAngles(entityIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
                // Zero out leg and arm rotation for flying mobs
                this.bipedRightLeg.rotateAngleX = 0.0F;
                this.bipedLeftLeg.rotateAngleX = 0.0F;
                this.bipedRightArm.rotateAngleX = 0.0F;
                this.bipedLeftArm.rotateAngleX = 0.0F;
            }
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerRenderers() {
        // In 1.15.2, registerEntityRenderingHandler takes EntityType<T> instead of Class<T>.
        // BipedModel used instead of ZombieModel to avoid ClassCastException --
        // ZombieModel.isAggressive() casts to ZombieEntity which crashes for our MonsterEntity subclasses.

        // ---- Humanoid hostile mobs (biped model to avoid ZombieEntity cast) ----
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TUNG_MONSTER,
            (IRenderFactory) manager -> new RenderBicBiomeMob(manager, new BipedModel(0.0F), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/tung_monster.png")));

        // ---- Flying mobs (biped model with suppressed leg animation) ----
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TUNG_SOUL_EATER,
            (IRenderFactory) manager -> new RenderBicBiomeMob(manager, createFlyingBipedModel(), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/tung_soul_eater.png")));

        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TUNG_BOSS,
            (IRenderFactory) manager -> new RenderBicBiomeMob(manager, createFlyingBipedModel(), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/tung_evil_fire.png")));

        // ---- Humanoid passive mobs (biped model) ----
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.WONDERER,
            (IRenderFactory) manager -> new RenderBicBiomeMob(manager, new BipedModel(0.0F), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/wonderer.png")));

        RenderingRegistry.registerEntityRenderingHandler(ModEntities.NINJA,
            (IRenderFactory) manager -> new RenderBicBiomeMob(manager, new BipedModel(0.0F), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/ninja.png")));

        // ---- Turrets (custom box model) ----
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TUNG_TURRET,
            (IRenderFactory) manager -> new RenderTurret(manager));

        // ---- Projectiles ----
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TUNG_FIREBALL,
            (IRenderFactory) manager -> new RenderProjectile(manager));
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.PARAMETERIZED_PROJECTILE,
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
                    public int getColor(BlockState state, net.minecraft.world.ILightReader worldIn, BlockPos pos, int tintIndex) {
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
                    public int getColor(BlockState state, net.minecraft.world.ILightReader worldIn, BlockPos pos, int tintIndex) {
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
                    public int getColor(BlockState state, net.minecraft.world.ILightReader worldIn, BlockPos pos, int tintIndex) {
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
