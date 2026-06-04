package com.bicbiomecraft.impl.v1_7_10;

import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client-side registration for entity renderers and keybindings.
 *
 * Migrated to 1.8.9: RenderingRegistry.registerEntityRenderingHandler now takes
 * an IRenderFactory instead of a Render instance directly. Each factory creates
 * the renderer when the render manager is available.
 */
public class ClientProxy {

    public static void registerRenderers() {
        // ---- Humanoid hostile mobs (zombie model) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityTungMonster.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderBicBiomeMob(manager, new ModelZombie(), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_monster.png"));
                }
            });

        RenderingRegistry.registerEntityRenderingHandler(EntityTungSoulEater.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderBicBiomeMob(manager, new ModelZombie(), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_soul_eater.png"));
                }
            });

        RenderingRegistry.registerEntityRenderingHandler(EntityTungBoss.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderBicBiomeMob(manager, new ModelZombie(), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/tung_evil_fire.png"));
                }
            });

        // ---- Humanoid mobs (biped model) ----
        RenderingRegistry.registerEntityRenderingHandler(EntityWonderer.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderBicBiomeMob(manager, new ModelBiped(), 0.5F,
                        new ResourceLocation("bicbiomecraft", "textures/entity/wonderer.png"));
                }
            });

        RenderingRegistry.registerEntityRenderingHandler(EntityNinja.class,
            new IRenderFactory() {
                public Render createRenderFor(RenderManager manager) {
                    return new RenderBicBiomeMob(manager, new ModelBiped(), 0.5F,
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

        // ---- F3 Debug Overlay ----
        MinecraftForge.EVENT_BUS.register(new SubBiomeOverlay());
    }
}
