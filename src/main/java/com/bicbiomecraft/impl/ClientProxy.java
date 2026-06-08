package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;

public class ClientProxy {
    private static TintedBlockModelLoader tintedModelLoader;
    public static void registerTintedModelLoader() {
        tintedModelLoader = new TintedBlockModelLoader();
        tintedModelLoader.register();
        // Register on mod event bus so ModelEvent.ModifyBakingResult fires the @SubscribeEvent handler
        net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus().register(tintedModelLoader);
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
        System.out.println("[BicBiomeCraft] Render layers: " + glassLogCount + " glass logs (translucent), "
            + leafCount + " leaves (cutoutMipped), "
            + sapCount + " saplings (cutout), " + cloudCount + " clouds (translucent), "
            + plantCount + " plants (cutout), " + mossCount + " moss (cutout), "
            + hugeSapCount + " huge saplings (cutout).");
    }

    /**
     * Creates a HumanoidModel that suppresses leg/arm swing animation for flying mobs.
     */
    @SuppressWarnings({"unchecked","rawtypes"})
    private static HumanoidModel createFlyingHumanoidModel(ModelPart modelPart) {
        return new HumanoidModel(modelPart) {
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
        // HumanoidModel used instead of ZombieModel to avoid ClassCastException --
        // ZombieModel.isAggressive() casts to Zombie which crashes for our Monster subclasses.
        EntityRenderers.register(ModEntities.TUNG_MONSTER, (context) ->
            new RenderBicBiomeMob(context, new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F,
                new ResourceLocation("bicbiomecraft","textures/entity/tung_monster.png")));
        // Flying mobs: suppressed leg animation
        EntityRenderers.register(ModEntities.TUNG_SOUL_EATER, (context) ->
            new RenderBicBiomeMob(context, createFlyingHumanoidModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F,
                new ResourceLocation("bicbiomecraft","textures/entity/tung_soul_eater.png")));
        EntityRenderers.register(ModEntities.TUNG_BOSS, (context) ->
            new RenderBicBiomeMob(context, createFlyingHumanoidModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F,
                new ResourceLocation("bicbiomecraft","textures/entity/tung_evil_fire.png")));
        EntityRenderers.register(ModEntities.WONDERER, (context) ->
            new RenderBicBiomeMob(context, new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F,
                new ResourceLocation("bicbiomecraft","textures/entity/wonderer.png")));
        EntityRenderers.register(ModEntities.NINJA, (context) ->
            new RenderBicBiomeMob(context, new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F,
                new ResourceLocation("bicbiomecraft","textures/entity/ninja.png")));
        EntityRenderers.register(ModEntities.TUNG_TURRET, (context) -> new RenderTurret(context));
        EntityRenderers.register(ModEntities.TUNG_FIREBALL, (context) -> new RenderProjectile(context));
        // ParameterizedProjectile extends Arrow — uses vanilla arrow renderer
        EntityRenderers.register((EntityType) ModEntities.PARAMETERIZED_PROJECTILE,
            (net.minecraft.client.renderer.entity.EntityRendererProvider) (context) -> new net.minecraft.client.renderer.entity.TippableArrowRenderer((net.minecraft.client.renderer.entity.EntityRendererProvider.Context) context));
        MinecraftForge.EVENT_BUS.register(new SubBiomeOverlay());
    }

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
    }
}
