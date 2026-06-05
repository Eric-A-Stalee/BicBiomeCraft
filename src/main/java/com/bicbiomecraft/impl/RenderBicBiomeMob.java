package com.bicbiomecraft.impl;

import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.entity.MobEntity;
import net.minecraft.util.ResourceLocation;

/**
 * Generic mob renderer for BicBiomeCraft entities.
 * Migrated to 1.14.4: MobRenderer<T, M> replaces RenderLiving<T>.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public class RenderBicBiomeMob extends MobRenderer {

    private final ResourceLocation texture;

    public RenderBicBiomeMob(EntityRendererManager manager, EntityModel model, float shadowSize, ResourceLocation texture) {
        super(manager, model, shadowSize);
        this.texture = texture;
    }

    @Override
    protected ResourceLocation getEntityTexture(net.minecraft.entity.Entity entity) {
        return texture;
    }
}
