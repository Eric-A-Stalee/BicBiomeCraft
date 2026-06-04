package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

/**
 * Generic mob renderer for BicBiomeCraft entities.
 * Migrated to 1.8.9: RenderLiving is now generic. We parameterize on
 * EntityLiving so the getEntityTexture override matches the type parameter.
 */
public class RenderBicBiomeMob extends RenderLiving<EntityLiving> {

    private final ResourceLocation texture;

    public RenderBicBiomeMob(RenderManager manager, ModelBase model, float shadowSize, ResourceLocation texture) {
        super(manager, model, shadowSize);
        this.texture = texture;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving entity) {
        return texture;
    }
}
