package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

/**
 * Renderer for all turret variants.
 * Migrated to 1.12.2: RenderLiving is generic; parameterized on EntityLiving.
 */
public class RenderTurret extends RenderLiving<EntityLiving> {

    private static final ResourceLocation TEXTURE_NORMAL =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret.png");
    private static final ResourceLocation TEXTURE_EXPLOSIVE =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret_explosive.png");
    private static final ResourceLocation TEXTURE_FIRE =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret_fire.png");
    private static final ResourceLocation TEXTURE_GLASS =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret_glass.png");

    public RenderTurret(RenderManager manager) {
        super(manager, new ModelTurret(), 0.3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving entity) {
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
