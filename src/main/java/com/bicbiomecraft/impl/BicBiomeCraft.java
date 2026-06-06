package com.bicbiomecraft.impl;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Main mod entry point for BicBiomeCraft on Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - FMLJavaModLoadingContext.get() deprecated but still works
 *   (1.19.4 MDK passes context as constructor param; both patterns valid)
 * - Version string updated
 *
 * Original reference: com.tung.bicbiomecraft.Bicbiome (PoisenFox-1.7.10)
 */
@Mod(BicBiomeCraft.MODID)
public class BicBiomeCraft {

    public static final String MODID   = "bicbiomecraft";
    public static final String NAME    = "BicBiomeCraft";
    public static final String VERSION = "8.0.0-1.19.4";

    public static BicBiomeCraft instance;
    public static SimpleChannel NETWORK;

    private static final String PROTOCOL_VERSION = "1";

    public BicBiomeCraft(FMLJavaModLoadingContext context) {
        instance = this;

        IEventBus modBus = context.getModEventBus();
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::clientSetup);

        modBus.register(new RegistrationHandler());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        NETWORK = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
        );
        NETWORK.registerMessage(0, ZoneSyncMessage.class,
            ZoneSyncMessage::encode, ZoneSyncMessage::decode, ZoneSyncHandler::handle);

        ModBiomes.registerAll();

        // Entity attributes registered via EntityAttributeCreationEvent in RegistrationHandler
        // (GlobalEntityTypeAttributes.put() removed in 1.17+)

        ModRecipes.registerAll();
        ModDictionaries.registerOreDictionary();

        MinecraftForge.EVENT_BUS.register(new SubBiomeSpawnHandler());
        MinecraftForge.EVENT_BUS.register(new ZoneSyncEventHandler());

        ModWorldGen.register();
    }

    private void clientSetup(FMLClientSetupEvent event) {
        ClientProxy.registerRenderers();
        event.enqueueWork(() -> {
            ClientProxy.registerRenderLayers();
        });
    }
}
