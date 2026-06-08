package com.bicbiomecraft.impl;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.color.BlockColors;
import net.minecraft.client.renderer.color.IBlockColor;
import net.minecraft.client.renderer.color.IItemColor;
import net.minecraft.client.renderer.color.ItemColors;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client-side registration for entity renderers, block/item models, and keybindings.
 * Migrated to 1.16.5 official mappings.
 */
public class ClientProxy {

    /** Singleton instance of the tinted model loader for event bus registration. */
    private static TintedBlockModelLoader tintedModelLoader;

    /**
     * Register the TintedBlockModelLoader on the mod event bus.
     * In 1.16.5, ModelBakeEvent fires on the mod bus (not Forge bus).
     * The loader subscribes via @SubscribeEvent and programmatically injects
     * baked models into the registry -- no JSON model files needed.
     */
    public static void registerTintedModelLoader(net.minecraftforge.eventbus.api.IEventBus modBus) {
        tintedModelLoader = new TintedBlockModelLoader();
        modBus.register(tintedModelLoader);
        tintedModelLoader.register();
    }

    /**
     * Legacy no-arg entry point kept for RegistrationHandler.registerModels().
     * The actual registration now happens via registerTintedModelLoader(IEventBus)
     * called from BicBiomeCraft constructor.
     */
    public static void registerTintedModelLoader() {
        // No-op: registration handled by registerTintedModelLoader(IEventBus)
    }

    public static void registerModels() {
        System.out.println("[BicBiomeCraft] Model registration: using JSON blockstates + TintedBlockModelLoader.");
    }

    /**
     * Registers render layers for blocks that need transparency (leaves, saplings).
     * Without this, leaves render as opaque solid blocks.
     * Called from FMLClientSetupEvent.
     */
    public static void registerRenderLayers() {
        // Glass logs are translucent (crystalline tree trunks)
        int glassLogCount = 0;
        if (ModBlocks.logBlocks != null) {
            for (Block log : ModBlocks.logBlocks) {
                if (log instanceof ParameterizedLogBlock
                        && ((ParameterizedLogBlock) log).getTree().id().contains("glass")) {
                    RenderTypeLookup.setRenderLayer(log, RenderType.translucent());
                    glassLogCount++;
                }
            }
        }
        int leafCount = 0, sapCount = 0;
        if (ModBlocks.leafBlocks != null) {
            for (Block leaf : ModBlocks.leafBlocks) {
                if (leaf != null) {
                    RenderTypeLookup.setRenderLayer(leaf, RenderType.cutoutMipped());
                    leafCount++;
                }
            }
        }
        if (ModBlocks.saplingBlocks != null) {
            for (Block sap : ModBlocks.saplingBlocks) {
                if (sap != null) {
                    RenderTypeLookup.setRenderLayer(sap, RenderType.cutout());
                    sapCount++;
                }
            }
        }
        int cloudCount = 0;
        if (ModBlocks.cloudBlocks != null) {
            for (Block cloud : ModBlocks.cloudBlocks) {
                if (cloud != null) {
                    RenderTypeLookup.setRenderLayer(cloud, RenderType.translucent());
                    cloudCount++;
                }
            }
        }
        int plantCount = 0;
        if (ModBlocks.plantBlocks != null) {
            for (Block plant : ModBlocks.plantBlocks) {
                if (plant != null) {
                    RenderTypeLookup.setRenderLayer(plant, RenderType.cutout());
                    plantCount++;
                }
            }
        }
        int mossCount = 0;
        if (ModBlocks.mossBlocks != null) {
            for (Block moss : ModBlocks.mossBlocks) {
                if (moss != null) {
                    RenderTypeLookup.setRenderLayer(moss, RenderType.cutout());
                    mossCount++;
                }
            }
        }
        int hugeSapCount = 0;
        if (ModBlocks.hugeSaplingBlocks != null) {
            for (Block hugeSap : ModBlocks.hugeSaplingBlocks) {
                if (hugeSap != null) {
                    RenderTypeLookup.setRenderLayer(hugeSap, RenderType.cutout());
                    hugeSapCount++;
                }
            }
        }
        System.out.println("[BicBiomeCraft] Render layers: " + glassLogCount + " glass logs (translucent), "
            + leafCount + " leaves (cutoutMipped), "
            + sapCount + " saplings (cutout), " + cloudCount + " clouds (translucent), "
            + plantCount + " plants (cutout), " + mossCount + " moss (cutout), "
            + hugeSapCount + " huge saplings (cutout).");
    }

    /**
     * Creates a BipedModel that suppresses leg/arm swing animation for flying mobs.
     * Without this, flying entities animate as if walking.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BipedModel createFlyingBipedModel() {
        return new BipedModel(0.0F) {
            @Override
            public void setupAnim(net.minecraft.entity.LivingEntity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
                super.setupAnim(entityIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
                this.rightLeg.xRot = 0.0F;
                this.leftLeg.xRot = 0.0F;
                this.rightArm.xRot = 0.0F;
                this.leftArm.xRot = 0.0F;
            }
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerRenderers() {
        // BipedModel used instead of ZombieModel to avoid ClassCastException --
        // ZombieModel.isAggressive() casts to ZombieEntity which crashes for our MonsterEntity subclasses.

        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TUNG_MONSTER,
            (IRenderFactory) manager -> new RenderBicBiomeMob(manager, new BipedModel(0.0F), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/tung_monster.png")));

        // Flying mobs: suppressed leg animation
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TUNG_SOUL_EATER,
            (IRenderFactory) manager -> new RenderBicBiomeMob(manager, createFlyingBipedModel(), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/tung_soul_eater.png")));

        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TUNG_BOSS,
            (IRenderFactory) manager -> new RenderBicBiomeMob(manager, createFlyingBipedModel(), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/tung_evil_fire.png")));

        RenderingRegistry.registerEntityRenderingHandler(ModEntities.WONDERER,
            (IRenderFactory) manager -> new RenderBicBiomeMob(manager, new BipedModel(0.0F), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/wonderer.png")));

        RenderingRegistry.registerEntityRenderingHandler(ModEntities.NINJA,
            (IRenderFactory) manager -> new RenderBicBiomeMob(manager, new BipedModel(0.0F), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/ninja.png")));

        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TUNG_TURRET,
            (IRenderFactory) manager -> new RenderTurret(manager));

        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TUNG_FIREBALL,
            (IRenderFactory) manager -> new RenderProjectile(manager));
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.PARAMETERIZED_PROJECTILE,
            (IRenderFactory) manager -> new RenderProjectile(manager));

        MinecraftForge.EVENT_BUS.register(new SubBiomeOverlay());
    }

    public static void registerBlockColors(BlockColors blockColors) {
        java.util.List<Block> tintedLogs = new java.util.ArrayList<>();
        java.util.List<Block> tintedLeaves = new java.util.ArrayList<>();
        java.util.List<Block> tintedSaplings = new java.util.ArrayList<>();

        java.util.Set<String> seen = new java.util.HashSet<>();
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
                (state, worldIn, pos, tintIndex) -> {
                    if (tintIndex == 0 && state.getBlock() instanceof ParameterizedLogBlock) {
                        return ((ParameterizedLogBlock) state.getBlock()).getTintColor();
                    }
                    return 0xFFFFFF;
                },
                tintedLogs.toArray(new Block[0])
            );
        }

        if (!tintedLeaves.isEmpty()) {
            blockColors.register(
                (state, worldIn, pos, tintIndex) -> {
                    if (tintIndex == 0 && state.getBlock() instanceof ParameterizedLeafBlock) {
                        return ((ParameterizedLeafBlock) state.getBlock()).getTintColor();
                    }
                    return 0xFFFFFF;
                },
                tintedLeaves.toArray(new Block[0])
            );
        }

        java.util.Set<String> sapSeen = new java.util.HashSet<>();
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
                (state, worldIn, pos, tintIndex) -> {
                    if (tintIndex == 0 && state.getBlock() instanceof ParameterizedSaplingBlock) {
                        return ((ParameterizedSaplingBlock) state.getBlock()).getTintColor();
                    }
                    return 0xFFFFFF;
                },
                tintedSaplings.toArray(new Block[0])
            );
        }

        // --- Zone-aware grass color handler ---
        // In 1.16.5, Biome is final so we cannot override getGrassColor()/getFoliageColor().
        // Instead, register a block color handler on grass blocks that checks the biome at
        // the position and returns zone-appropriate color. This replaces the 1.15.2 override.
        //
        // worldIn is IBlockDisplayReader (not World), so we use Minecraft.getInstance().level
        // to get the World for ZoneStorage access. Client-side seed is 0 (hashed seed not
        // useful for zone resolution, but ZoneStorage is synced from server).
        blockColors.register(
            (state, worldIn, pos, tintIndex) -> {
                if (pos == null) return 0x99FFFF;
                World world = Minecraft.getInstance().level;
                if (world == null) return 0x99FFFF;
                Biome biome = world.getBiome(pos);
                ParameterizedBiome pb = ParameterizedBiome.getByBiome(biome);
                if (pb == null) {
                    // Not our biome -- use vanilla grass color
                    return biome.getGrassColor(pos.getX(), pos.getZ());
                }
                BiomeDefinition def = pb.getDefinition();

                // Client-side seed is 0; zone resolution uses ZoneStorage (synced from server)
                ZoneType zone = ParameterizedBiome.resolveZone(
                    world, 0L, pos.getX(), pos.getZ(), def.type());

                if (def.colorScheme() == ColorScheme.CHROMATIC && zone == ZoneType.TUNG) {
                    return new ChromaticColorProvider(0.007).getGrassColor(
                        0L, pos.getX(), pos.getZ());
                }

                int baseColor = ParameterizedBiome.getColorForZone(zone, def);
                return ParameterizedBiome.applyBrightnessJitter(baseColor, pos.getX(), pos.getZ());
            },
            Blocks.GRASS_BLOCK
        );

        // --- Zone-aware foliage (leaves, vines) color handler ---
        blockColors.register(
            (state, worldIn, pos, tintIndex) -> {
                if (pos == null) return 0x88DDDD;
                World world = Minecraft.getInstance().level;
                if (world == null) return 0x88DDDD;
                Biome biome = world.getBiome(pos);
                ParameterizedBiome pb = ParameterizedBiome.getByBiome(biome);
                if (pb == null) {
                    // Not our biome -- use vanilla foliage color
                    return biome.getFoliageColor();
                }
                BiomeDefinition def = pb.getDefinition();

                ZoneType zone = ParameterizedBiome.resolveZone(
                    world, 0L, pos.getX(), pos.getZ(), def.type());

                if (def.colorScheme() == ColorScheme.CHROMATIC && zone == ZoneType.TUNG) {
                    return new ChromaticColorProvider(0.007).getFoliageColor(
                        0L, pos.getX(), pos.getZ());
                }

                int baseColor = ParameterizedBiome.getColorForZone(zone, def);
                baseColor = ParameterizedBiome.scaleColor(baseColor, 0.90);
                return ParameterizedBiome.applyBrightnessJitter(baseColor, pos.getX(), pos.getZ());
            },
            Blocks.OAK_LEAVES, Blocks.BIRCH_LEAVES, Blocks.SPRUCE_LEAVES,
            Blocks.JUNGLE_LEAVES, Blocks.ACACIA_LEAVES, Blocks.DARK_OAK_LEAVES,
            Blocks.VINE
        );
    }

    public static void registerItemColors(ItemColors itemColors) {
        java.util.List<Block> tintedLogs = new java.util.ArrayList<>();
        java.util.List<Block> tintedLeaves = new java.util.ArrayList<>();
        java.util.List<Block> tintedSaplings = new java.util.ArrayList<>();

        java.util.Set<String> seen = new java.util.HashSet<>();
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
                (stack, tintIndex) -> {
                    if (tintIndex == 0 && Block.byItem(stack.getItem()) instanceof ParameterizedLogBlock) {
                        return ((ParameterizedLogBlock) Block.byItem(stack.getItem())).getTintColor();
                    }
                    return 0xFFFFFF;
                },
                tintedLogs.toArray(new Block[0])
            );
        }

        if (!tintedLeaves.isEmpty()) {
            itemColors.register(
                (stack, tintIndex) -> {
                    if (tintIndex == 0 && Block.byItem(stack.getItem()) instanceof ParameterizedLeafBlock) {
                        return ((ParameterizedLeafBlock) Block.byItem(stack.getItem())).getTintColor();
                    }
                    return 0xFFFFFF;
                },
                tintedLeaves.toArray(new Block[0])
            );
        }

        java.util.Set<String> sapSeen = new java.util.HashSet<>();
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
                (stack, tintIndex) -> {
                    if (tintIndex == 0 && Block.byItem(stack.getItem()) instanceof ParameterizedSaplingBlock) {
                        return ((ParameterizedSaplingBlock) Block.byItem(stack.getItem())).getTintColor();
                    }
                    return 0xFFFFFF;
                },
                tintedSaplings.toArray(new Block[0])
            );
        }
    }
}
