package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

/**
 * Generic mob renderer for BicBiomeCraft entities.
 *
 * Accepts any ModelBase subclass (ModelZombie for hostile mobs, ModelBiped
 * for humanoid mobs) and a fixed texture ResourceLocation.  This single
 * class replaces what would have been 5+ individual Render classes in the
 * original mod's pattern.
 *
 * In Forge 1.7.10, RenderLiving requires overriding getEntityTexture(Entity)
 * to supply the texture path for the entity being rendered.
 */
public class RenderBicBiomeMob extends RenderLiving {

    private final ResourceLocation texture;

    /**
     * @param model      The ModelBase to render (ModelZombie, ModelBiped, etc.)
     * @param shadowSize Shadow radius beneath the entity (0.5F is standard mob shadow)
     * @param texture    ResourceLocation pointing to the entity texture PNG
     */
    public RenderBicBiomeMob(ModelBase model, float shadowSize, ResourceLocation texture) {
        super(model, shadowSize);
        this.texture = texture;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture;
    }
}
