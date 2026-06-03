package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/**
 * Renderer for all turret variants.
 *
 * Uses the custom ModelTurret (base + head + barrel) and selects the
 * texture based on the turret's TurretDefinition type.
 *
 * Texture paths correspond to the original mod's turret textures:
 *   /Turret/Turret.png          -> textures/entity/turret.png
 *   /Turret/ExplosiveTurret.png -> textures/entity/turret_explosive.png
 *   /Turret/FireTurret.png      -> textures/entity/turret_fire.png
 *   /Turret/GlassTurret.png     -> textures/entity/turret_glass.png
 */
public class RenderTurret extends RenderLiving {

    private static final ResourceLocation TEXTURE_NORMAL =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret.png");
    private static final ResourceLocation TEXTURE_EXPLOSIVE =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret_explosive.png");
    private static final ResourceLocation TEXTURE_FIRE =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret_fire.png");
    private static final ResourceLocation TEXTURE_GLASS =
        new ResourceLocation("bicbiomecraft", "textures/entity/turret_glass.png");

    public RenderTurret() {
        super(new ModelTurret(), 0.3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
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
