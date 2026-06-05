package com.bicbiomecraft.impl;

import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.util.ResourceLocation;

/**
 * Renderer for all turret variants.
 * Migrated to 1.15.2: getEntityTexture takes typed parameter.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public class RenderTurret extends MobRenderer {

    private static final ResourceLocation TEXTURE_NORMAL =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret.png");
    private static final ResourceLocation TEXTURE_EXPLOSIVE =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret_explosive.png");
    private static final ResourceLocation TEXTURE_FIRE =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret_fire.png");
    private static final ResourceLocation TEXTURE_GLASS =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret_glass.png");

    public RenderTurret(EntityRendererManager manager) {
        super(manager, new ModelTurret(), 0.3F);
    }

    @Override
    public ResourceLocation getEntityTexture(net.minecraft.entity.Entity entity) {
        if (entity instanceof EntityTungTurret) {
            EntityTungTurret turret = (EntityTungTurret) entity;
            if (turret.getDefinition() != null) {
                switch (turret.getDefinition().type()) {
                    case EXPLOSIVE:
                        return TEXTURE_EXPLOSIVE;
                    case FIRE:
                        return TEXTURE_FIRE;
                    case GLASS:
                        return TEXTURE_GLASS;
                    case NORMAL:
                    default:
                        return TEXTURE_NORMAL;
                }
            }
        }
        return TEXTURE_NORMAL;
    }
}
