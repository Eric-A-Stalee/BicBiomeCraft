package com.bicbiomecraft.impl;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.MinecraftForge;

public class ClientProxy {
    private static TintedBlockModelLoader tintedModelLoader;
    public static void registerTintedModelLoader(net.minecraftforge.eventbus.api.IEventBus modBus) {
        tintedModelLoader = new TintedBlockModelLoader();
        tintedModelLoader.register();
        // Register on mod event bus so ModelBakeEvent fires the @SubscribeEvent handler
        modBus.register(tintedModelLoader);
    }
    public static void registerModels() { System.out.println("[BicBiomeCraft] Model registration: using JSON blockstates + TintedBlockModelLoader."); }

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
                    ItemBlockRenderTypes.setRenderLayer(log, RenderType.translucent());
                    glassLogCount++;
                }
            }
        }
        int leafCount = 0, sapCount = 0;
        if (ModBlocks.leafBlocks != null) {
            for (Block leaf : ModBlocks.leafBlocks) {
                if (leaf != null) {
                    ItemBlockRenderTypes.setRenderLayer(leaf, RenderType.cutoutMipped());
                    leafCount++;
                }
            }
        }
        if (ModBlocks.saplingBlocks != null) {
            for (Block sap : ModBlocks.saplingBlocks) {
                if (sap != null) {
                    ItemBlockRenderTypes.setRenderLayer(sap, RenderType.cutout());
                    sapCount++;
                }
            }
        }
        int cloudCount = 0;
        if (ModBlocks.cloudBlocks != null) {
            for (Block cloud : ModBlocks.cloudBlocks) {
                if (cloud != null) {
                    ItemBlockRenderTypes.setRenderLayer(cloud, RenderType.translucent());
                    cloudCount++;
                }
            }
        }
        int plantCount = 0;
        if (ModBlocks.plantBlocks != null) {
            for (Block plant : ModBlocks.plantBlocks) {
                if (plant != null) {
                    ItemBlockRenderTypes.setRenderLayer(plant, RenderType.cutout());
                    plantCount++;
                }
            }
        }
        int mossCount = 0;
        if (ModBlocks.mossBlocks != null) {
            for (Block moss : ModBlocks.mossBlocks) {
                if (moss != null) {
                    ItemBlockRenderTypes.setRenderLayer(moss, RenderType.cutout());
                    mossCount++;
                }
            }
        }
        int hugeSapCount = 0;
        if (ModBlocks.hugeSaplingBlocks != null) {
            for (Block hugeSap : ModBlocks.hugeSaplingBlocks) {
                if (hugeSap != null) {
                    ItemBlockRenderTypes.setRenderLayer(hugeSap, RenderType.cutout());
                    hugeSapCount++;
                }
            }
        }
        int tintedGrassCount = 0;
        if (ModBlocks.tintedGrassBlocks != null) {
            for (Block grass : ModBlocks.tintedGrassBlocks) {
                if (grass != null) {
                    ItemBlockRenderTypes.setRenderLayer(grass, RenderType.cutoutMipped());
                    tintedGrassCount++;
                }
            }
        }
        System.out.println("[BicBiomeCraft] Render layers: " + glassLogCount + " glass logs (translucent), "
            + leafCount + " leaves (cutoutMipped), "
            + sapCount + " saplings (cutout), " + cloudCount + " clouds (translucent), "
            + plantCount + " plants (cutout), " + mossCount + " moss (cutout), "
            + hugeSapCount + " huge saplings (cutout), "
            + tintedGrassCount + " tinted grass (cutoutMipped).");
    }

    /**
     * Bakes a HumanoidModel with 64x32 texture layout (V7.0 entity textures).
     * ModelLayers.PLAYER uses 64x64 (post-1.8 skins), which misaligns our textures.
     */
    private static ModelPart bakeOldFormatModel() {
        net.minecraft.client.model.geom.builders.MeshDefinition mesh =
            HumanoidModel.createMesh(net.minecraft.client.model.geom.builders.CubeDeformation.NONE, 0.0F);
        return net.minecraft.client.model.geom.builders.LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    @SuppressWarnings({"unchecked","rawtypes"})
    private static HumanoidModel createFlyingHumanoidModel() {
        return new HumanoidModel(bakeOldFormatModel()) {
            @Override
            public void setupAnim(net.minecraft.world.entity.LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
                super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
                this.rightLeg.xRot = 0.0F;
                this.leftLeg.xRot = 0.0F;
                this.rightArm.xRot = 0.0F;
                this.leftArm.xRot = 0.0F;
            }
        };
    }

    @SuppressWarnings({"unchecked","rawtypes"})
    public static void registerRenderers() {
        EntityRenderers.register(ModEntities.TUNG_MONSTER, (context) ->
            new RenderBicBiomeMob(context, new HumanoidModel(bakeOldFormatModel()), 0.5F,
                new ResourceLocation("bicbiomecraft","textures/entity/tung_monster.png")));
        EntityRenderers.register(ModEntities.TUNG_SOUL_EATER, (context) ->
            new RenderBicBiomeMob(context, createFlyingHumanoidModel(), 0.5F,
                new ResourceLocation("bicbiomecraft","textures/entity/tung_soul_eater.png")));
        EntityRenderers.register(ModEntities.TUNG_BOSS, (context) ->
            new RenderBicBiomeMob(context, createFlyingHumanoidModel(), 0.5F,
                new ResourceLocation("bicbiomecraft","textures/entity/tung_evil_fire.png")));
        EntityRenderers.register(ModEntities.WONDERER, (context) ->
            new RenderBicBiomeMob(context, new HumanoidModel(bakeOldFormatModel()), 0.5F,
                new ResourceLocation("bicbiomecraft","textures/entity/wonderer.png")));
        EntityRenderers.register(ModEntities.NINJA, (context) ->
            new RenderBicBiomeMob(context, new HumanoidModel(bakeOldFormatModel()), 0.5F,
                new ResourceLocation("bicbiomecraft","textures/entity/ninja.png")));
        EntityRenderers.register(ModEntities.TUNG_TURRET, (context) -> new RenderTurret(context));
        EntityRenderers.register(ModEntities.TUNG_FIREBALL, (context) -> new RenderProjectile(context));
        // ParameterizedProjectile extends Arrow — uses vanilla arrow renderer
        EntityRenderers.register((EntityType) ModEntities.PARAMETERIZED_PROJECTILE,
            (EntityRendererProvider) (context) -> new net.minecraft.client.renderer.entity.TippableArrowRenderer((EntityRendererProvider.Context) context));
        MinecraftForge.EVENT_BUS.register(new SubBiomeOverlay());
    }

    private static int grassColorDebugCount = 0;
    public static void registerBlockColors(BlockColors blockColors) {
        java.util.List<Block> tintedLogs=new java.util.ArrayList<>(),tintedLeaves=new java.util.ArrayList<>(),tintedSaplings=new java.util.ArrayList<>();
        java.util.Set<String> seen=new java.util.HashSet<>();
        for (TreeDefinition tree:TreeDefinitions.ALL) {
            if (tree.shape()!=TreeShape.NORMAL||!tree.isTinted()||seen.contains(tree.logBlockId())) continue;
            seen.add(tree.logBlockId());
            Block log=ModBlocks.get(tree.logBlockId()); if(log!=null) tintedLogs.add(log);
            Block leaf=ModBlocks.get(tree.leafBlockId()); if(leaf!=null) tintedLeaves.add(leaf);
        }
        if (!tintedLogs.isEmpty()) blockColors.register((s,w,p,t)->{if(t==0&&s.getBlock() instanceof ParameterizedLogBlock)return((ParameterizedLogBlock)s.getBlock()).getTintColor();return 0xFFFFFF;},tintedLogs.toArray(new Block[0]));
        if (!tintedLeaves.isEmpty()) blockColors.register((s,w,p,t)->{if(t==0&&s.getBlock() instanceof ParameterizedLeafBlock)return((ParameterizedLeafBlock)s.getBlock()).getTintColor();return 0xFFFFFF;},tintedLeaves.toArray(new Block[0]));
        java.util.Set<String> sapSeen=new java.util.HashSet<>();
        for (TreeDefinition tree:TreeDefinitions.ALL) { if(tree.shape()!=TreeShape.NORMAL||tree.saplingId()==null||sapSeen.contains(tree.saplingId())) continue; sapSeen.add(tree.saplingId());
            Block sap=ModBlocks.get(tree.saplingId()); if(sap!=null) tintedSaplings.add(sap); }
        if (!tintedSaplings.isEmpty()) blockColors.register((s,w,p,t)->{if(t==0&&s.getBlock() instanceof ParameterizedSaplingBlock)return((ParameterizedSaplingBlock)s.getBlock()).getTintColor();return 0xFFFFFF;},tintedSaplings.toArray(new Block[0]));

        // --- Tinted grass block color handler (per-zone grass blocks for DH compatibility) ---
        if (ModBlocks.tintedGrassBlocks != null && ModBlocks.tintedGrassBlocks.length > 0) {
            blockColors.register(
                (state, worldIn, pos, tintIndex) -> {
                    if (state.getBlock() instanceof ParameterizedGrassBlock) {
                        int color = ((ParameterizedGrassBlock) state.getBlock()).getTintColor();
                        if (color == -1) {
                            if (worldIn != null && pos != null)
                                return net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(worldIn, pos);
                            return 0x91BD59;
                        }
                        return color;
                    }
                    return 0xFFFFFF;
                },
                ModBlocks.tintedGrassBlocks
            );
        }

        // --- Zone-aware grass color handler ---
        // In 1.18.2, Biome is final so we cannot override getGrassColor()/getFoliageColor().
        // Register a block color handler on grass blocks that checks the biome at the position
        // and returns the zone-appropriate color, overriding the static grassColorOverride.
        // worldIn (BlockAndTintGetter) cannot provide biome data reliably; use Minecraft.getInstance().level.
        blockColors.register(
            (state, worldIn, pos, tintIndex) -> {
                if (pos == null) return 0x91BD59;
                ClientLevel world = Minecraft.getInstance().level;
                if (world == null) return 0x91BD59;
                Holder<Biome> holder = world.getBiome(pos);
                ParameterizedBiome pb = ParameterizedBiome.getByBiome(holder.value());
                if (pb == null) {
                    var keyOpt = holder.unwrapKey();
                    if (keyOpt.isPresent()) pb = ParameterizedBiome.getByKey(keyOpt.get());
                }
                if (pb == null) {
                    return net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(world, pos);
                }
                BiomeDefinition def = pb.getDefinition();
                int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
                ZoneStorage clientStorage = ZoneStorage.get(world);
                ZoneType zone = (clientStorage != null) ? clientStorage.getZone(cx, cz) : null;
                if (zone == null) {
                    long seed = ZoneStorage.getCachedWorldSeed();
                    zone = ZoneResolver.getZone(seed, pos.getX(), pos.getZ(), def.type());
                }
                if (def.colorScheme() == ColorScheme.CHROMATIC && zone == ZoneType.TUNG) {
                    return new ChromaticColorProvider(0.007).getGrassColor(0L, pos.getX(), pos.getZ());
                }
                int baseColor = ParameterizedBiome.getColorForZone(zone, def);
                if (baseColor == -1) {
                    return net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(world, pos);
                }
                return ParameterizedBiome.applyBrightnessJitter(baseColor, pos.getX(), pos.getZ());
            },
            Blocks.GRASS_BLOCK, Blocks.GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN
        );

        // --- Zone-aware foliage color handler ---
        blockColors.register(
            (state, worldIn, pos, tintIndex) -> {
                if (pos == null) return 0x88DDDD;
                ClientLevel world = Minecraft.getInstance().level;
                if (world == null) return 0x88DDDD;
                Holder<Biome> holder = world.getBiome(pos);
                ParameterizedBiome pb = ParameterizedBiome.getByBiome(holder.value());
                if (pb == null) {
                    var keyOpt = holder.unwrapKey();
                    if (keyOpt.isPresent()) pb = ParameterizedBiome.getByKey(keyOpt.get());
                }
                if (pb == null) {
                    return net.minecraft.client.renderer.BiomeColors.getAverageFoliageColor(world, pos);
                }
                BiomeDefinition def = pb.getDefinition();
                int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
                ZoneStorage clientStorage = ZoneStorage.get(world);
                ZoneType zone = (clientStorage != null) ? clientStorage.getZone(cx, cz) : null;
                if (zone == null) {
                    long seed = ZoneStorage.getCachedWorldSeed();
                    zone = ZoneResolver.getZone(seed, pos.getX(), pos.getZ(), def.type());
                }
                if (def.colorScheme() == ColorScheme.CHROMATIC && zone == ZoneType.TUNG) {
                    return new ChromaticColorProvider(0.007).getFoliageColor(0L, pos.getX(), pos.getZ());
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
        java.util.List<Block> tintedLogs=new java.util.ArrayList<>(),tintedLeaves=new java.util.ArrayList<>(),tintedSaplings=new java.util.ArrayList<>();
        java.util.Set<String> seen=new java.util.HashSet<>();
        for (TreeDefinition tree:TreeDefinitions.ALL) {
            if (tree.shape()!=TreeShape.NORMAL||!tree.isTinted()||seen.contains(tree.logBlockId())) continue;
            seen.add(tree.logBlockId());
            Block log=ModBlocks.get(tree.logBlockId()); if(log!=null) tintedLogs.add(log);
            Block leaf=ModBlocks.get(tree.leafBlockId()); if(leaf!=null) tintedLeaves.add(leaf);
        }
        if (!tintedLogs.isEmpty()) itemColors.register((stack,t)->{if(t==0&&Block.byItem(stack.getItem()) instanceof ParameterizedLogBlock)return((ParameterizedLogBlock)Block.byItem(stack.getItem())).getTintColor();return 0xFFFFFF;},tintedLogs.toArray(new Block[0]));
        if (!tintedLeaves.isEmpty()) itemColors.register((stack,t)->{if(t==0&&Block.byItem(stack.getItem()) instanceof ParameterizedLeafBlock)return((ParameterizedLeafBlock)Block.byItem(stack.getItem())).getTintColor();return 0xFFFFFF;},tintedLeaves.toArray(new Block[0]));
        java.util.Set<String> sapSeen=new java.util.HashSet<>();
        for (TreeDefinition tree:TreeDefinitions.ALL) { if(tree.shape()!=TreeShape.NORMAL||tree.saplingId()==null||sapSeen.contains(tree.saplingId())) continue; sapSeen.add(tree.saplingId());
            Block sap=ModBlocks.get(tree.saplingId()); if(sap!=null) tintedSaplings.add(sap); }
        if (!tintedSaplings.isEmpty()) itemColors.register((stack,t)->{if(t==0&&Block.byItem(stack.getItem()) instanceof ParameterizedSaplingBlock)return((ParameterizedSaplingBlock)Block.byItem(stack.getItem())).getTintColor();return 0xFFFFFF;},tintedSaplings.toArray(new Block[0]));
        // Tinted grass block item colors
        if (ModBlocks.tintedGrassBlocks != null && ModBlocks.tintedGrassBlocks.length > 0) {
            itemColors.register(
                (stack, t) -> {
                    if (t == 0 && Block.byItem(stack.getItem()) instanceof ParameterizedGrassBlock) {
                        return ((ParameterizedGrassBlock) Block.byItem(stack.getItem())).getTintColor();
                    }
                    return 0xFFFFFF;
                },
                ModBlocks.tintedGrassBlocks
            );
        }
    }
}
