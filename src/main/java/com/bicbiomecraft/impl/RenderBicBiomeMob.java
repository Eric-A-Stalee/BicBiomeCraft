package com.bicbiomecraft.impl;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.world.entity.Mob;
import net.minecraft.resources.ResourceLocation;

@SuppressWarnings({"unchecked","rawtypes"})
public class RenderBicBiomeMob extends MobRenderer {
    private final ResourceLocation texture;
    public RenderBicBiomeMob(EntityRendererProvider.Context context, EntityModel model, float shadowSize, ResourceLocation texture) {
        super(context, model, shadowSize); this.texture=texture;
    }
    @Override public ResourceLocation getTextureLocation(net.minecraft.world.entity.Entity entity) { return texture; }
}
