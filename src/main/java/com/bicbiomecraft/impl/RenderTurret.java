package com.bicbiomecraft.impl;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

@SuppressWarnings({"unchecked","rawtypes"})
public class RenderTurret extends MobRenderer {
    private static final ResourceLocation TEXTURE_NORMAL = ResourceLocation.fromNamespaceAndPath("bicbiomecraft","textures/entity/turret.png");
    private static final ResourceLocation TEXTURE_EXPLOSIVE = ResourceLocation.fromNamespaceAndPath("bicbiomecraft","textures/entity/turret_explosive.png");
    private static final ResourceLocation TEXTURE_FIRE = ResourceLocation.fromNamespaceAndPath("bicbiomecraft","textures/entity/turret_fire.png");
    private static final ResourceLocation TEXTURE_GLASS = ResourceLocation.fromNamespaceAndPath("bicbiomecraft","textures/entity/turret_glass.png");
    public RenderTurret(EntityRendererProvider.Context context) { super(context, new ModelTurret(context.bakeLayer(ModelTurret.LAYER_LOCATION)), 0.3F); }
    @Override public ResourceLocation getTextureLocation(net.minecraft.world.entity.Entity entity) {
        if (entity instanceof EntityTungTurret) { EntityTungTurret t=(EntityTungTurret)entity;
            if (t.getDefinition()!=null) switch(t.getDefinition().type()) {
                case EXPLOSIVE: return TEXTURE_EXPLOSIVE; case FIRE: return TEXTURE_FIRE; case GLASS: return TEXTURE_GLASS; default: break; } }
        return TEXTURE_NORMAL;
    }
}
