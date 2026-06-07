package com.bicbiomecraft.impl;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Event-driven registration handler for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - RegistryEvent.Register<T> removed -> RegisterEvent
 * - ColorHandlerEvent -> RegisterColorHandlersEvent
 * - ModelRegistryEvent -> ModelEvent.RegisterGeometryLoaders
 * - setRegistryName() removed -> RegisterEvent.register(key, name, supplier)
 */
public class RegistrationHandler {

    @SubscribeEvent
    public void onRegister(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            ModBlocks.registerAll(helper);
            System.out.println("[BicBiomeCraft] Block registration complete via RegisterEvent.");
        });
        event.register(Registries.ITEM, helper -> {
            ModItems.registerAll(helper);
            System.out.println("[BicBiomeCraft] Item registration complete via RegisterEvent.");
        });
        event.register(Registries.BIOME, helper -> {
            ModBiomes.registerBiomes(helper);
            System.out.println("[BicBiomeCraft] Biome registration complete via RegisterEvent.");
        });
        event.register(Registries.ENTITY_TYPE, helper -> {
            ModEntities.registerAll(helper);
        });
    }

    /**
     * Entity attribute creation event -- replaces GlobalEntityTypeAttributes.put().
     * Fires on the mod event bus before FMLCommonSetupEvent.
     */
    @SubscribeEvent
    public void onAttributeCreation(EntityAttributeCreationEvent event) {
        ModEntities.registerAttributes(event);
        System.out.println("[BicBiomeCraft] Entity attributes registered via EntityAttributeCreationEvent.");
    }

    /**
     * Register custom model layer definitions (e.g. turret model).
     * New in 1.17+: model layers must be registered explicitly.
     */
    @SubscribeEvent
    public void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModelTurret.LAYER_LOCATION, ModelTurret::createBodyLayer);
        System.out.println("[BicBiomeCraft] Model layer definitions registered.");
    }

    @SubscribeEvent
    public void registerModels(ModelEvent.RegisterGeometryLoaders event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerTintedModelLoader();
            ClientProxy.registerModels();
            System.out.println("[BicBiomeCraft] Model registration complete via ModelEvent.");
        }
    }

    @SubscribeEvent
    public void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerBlockColors(event.getBlockColors());
            System.out.println("[BicBiomeCraft] Block color registration complete.");
        }
    }

    @SubscribeEvent
    public void registerItemColors(RegisterColorHandlersEvent.Item event) {
        if (FMLEnvironment.dist.isClient()) {
            ClientProxy.registerItemColors(event.getItemColors());
            System.out.println("[BicBiomeCraft] Item color registration complete.");
        }
    }

    /**
     * Populates creative mode tabs with all BicBiomeCraft items.
     *
     * In 1.20.1, Item.Properties.tab() was removed. Items must be added to creative
     * tabs via this event instead. Without this, all mod items are invisible in the
     * creative inventory (though they still exist in the registry and work with /give).
     */
    @SubscribeEvent
    public void onBuildCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        // Blocks: ores -> NATURAL_BLOCKS, logs/leaves/saplings/plants -> BUILDING_BLOCKS
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            addBlockArrayToTab(event, ModBlocks.logBlocks);
            addBlockArrayToTab(event, ModBlocks.leafBlocks);
            addBlockArrayToTab(event, ModBlocks.saplingBlocks);
            addBlockArrayToTab(event, ModBlocks.hugeSaplingBlocks);
            addBlockArrayToTab(event, ModBlocks.cloudBlocks);
        }
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            addBlockArrayToTab(event, ModBlocks.oreBlocks);
            addBlockArrayToTab(event, ModBlocks.saplingBlocks);
            addBlockArrayToTab(event, ModBlocks.hugeSaplingBlocks);
            addBlockArrayToTab(event, ModBlocks.plantBlocks);
            addBlockArrayToTab(event, ModBlocks.mossBlocks);
        }
        // Tools, weapons, armor, ingots -> appropriate tabs
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            addModItemsByType(event, ParameterizedSword.class);
            addModItemsByType(event, ParameterizedArmor.class);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            addModItemsByType(event, ParameterizedPickaxe.class);
            addModItemsByType(event, ParameterizedAxe.class);
            addModItemsByType(event, ParameterizedSpade.class);
            addModItemsByType(event, ParameterizedHoe.class);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            addModItemsByType(event, ParameterizedIngot.class);
        }
        // Staves -> combat (they're weapons)
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            addModItemsByType(event, ParameterizedStaff.class);
        }
    }

    private static void addBlockArrayToTab(BuildCreativeModeTabContentsEvent event, Block[] blocks) {
        if (blocks == null) return;
        for (Block block : blocks) {
            if (block != null && block.asItem() != net.minecraft.world.item.Items.AIR) {
                event.accept(block);
            }
        }
    }

    private static void addModItemsByType(BuildCreativeModeTabContentsEvent event, Class<?> itemClass) {
        for (Item item : ForgeRegistries.ITEMS) {
            if (itemClass.isInstance(item)) {
                net.minecraft.resources.ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
                if (key != null && key.getNamespace().equals(BicBiomeCraft.MODID)) {
                    event.accept(item);
                }
            }
        }
    }
}
