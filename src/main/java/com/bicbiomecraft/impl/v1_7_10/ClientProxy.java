package com.bicbiomecraft.impl.v1_7_10;

import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client-side registration for entity renderers and keybindings.
 *
 * Called from BicBiomeCraft.init() on the client side only.
 * In Forge 1.7.10, RenderingRegistry.registerEntityRenderingHandler()
 * maps an entity class to its Render instance for the client.
 *
 * Texture naming convention follows the original PoisenFox assets:
 *   /TungMonster.png  -> textures/entity/tung_monster.png  (modernised path)
 *   /Ninja.png        -> textures/entity/ninja.png
 *   /TungEvil.png     -> textures/entity/tung_evil_fire.png
 */
public class ClientProxy {

    public static void registerRenderers() {
        // ---- Humanoid hostile mobs (zombie model) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungMonster.class,
            new RenderBicBiomeMob(new ModelZombie(), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/tung_monster.png")));

        RenderingRegistry.registerEntityRenderingHandler(EntityTungSoulEater.class,
            new RenderBicBiomeMob(new ModelZombie(), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/tung_soul_eater.png")));

        RenderingRegistry.registerEntityRenderingHandler(EntityTungBoss.class,
            new RenderBicBiomeMob(new ModelZombie(), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/tung_evil_fire.png")));

        // ---- Humanoid mobs (biped model) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityWonderer.class,
            new RenderBicBiomeMob(new ModelBiped(), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/wonderer.png")));

        RenderingRegistry.registerEntityRenderingHandler(EntityNinja.class,
            new RenderBicBiomeMob(new ModelBiped(), 0.5F,
                new ResourceLocation("bicbiomecraft", "textures/entity/ninja.png")));

        // ---- Turrets (custom box model) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungTurret.class,
            new RenderTurret());

        // ---- Projectiles ----
        RenderingRegistry.registerEntityRenderingHandler(ParameterizedProjectile.class,
            new RenderProjectile());

        // ---- F3 Debug Overlay ----
        MinecraftForge.EVENT_BUS.register(new SubBiomeOverlay());
    }
}
