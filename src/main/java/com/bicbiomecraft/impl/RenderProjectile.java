package com.bicbiomecraft.impl;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Renderer for ParameterizedProjectile entities.
 * Migrated to 1.14.4: EntityRenderer<T> requires single type param.
 */
public class RenderProjectile extends EntityRenderer<EntityTungFireball> {

    private static final ResourceLocation DEFAULT_TEXTURE =
        new ResourceLocation("bicbiomecraft", "textures/entity/projectile.png");

    public RenderProjectile(EntityRendererManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityTungFireball entity, double x, double y, double z,
                         float yaw, float partialTicks) {
        this.bindEntityTexture(entity);

        GlStateManager.pushMatrix();
        GlStateManager.translatef((float) x, (float) y, (float) z);
        GlStateManager.rotatef(entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw)
                * partialTicks - 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotatef(entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch)
                * partialTicks, 0.0F, 0.0F, 1.0F);

        GlStateManager.enableRescaleNormal();
        GlStateManager.scalef(0.05F, 0.05F, 0.05F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder worldRenderer = tessellator.getBuffer();

        float shaftLength = 16.0F;
        float shaftWidth = 2.0F;

        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        worldRenderer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(-shaftWidth, -shaftWidth, 0.0D).tex(0.0D, 0.0D).endVertex();
        worldRenderer.pos(-shaftWidth, -shaftWidth, shaftLength).tex(1.0D, 0.0D).endVertex();
        worldRenderer.pos(shaftWidth, -shaftWidth, shaftLength).tex(1.0D, 1.0D).endVertex();
        worldRenderer.pos(shaftWidth, -shaftWidth, 0.0D).tex(0.0D, 1.0D).endVertex();
        tessellator.draw();

        worldRenderer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(-shaftWidth, shaftWidth, shaftLength).tex(0.0D, 0.0D).endVertex();
        worldRenderer.pos(-shaftWidth, shaftWidth, 0.0D).tex(1.0D, 0.0D).endVertex();
        worldRenderer.pos(shaftWidth, shaftWidth, 0.0D).tex(1.0D, 1.0D).endVertex();
        worldRenderer.pos(shaftWidth, shaftWidth, shaftLength).tex(0.0D, 1.0D).endVertex();
        tessellator.draw();

        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityTungFireball entity) {
        return DEFAULT_TEXTURE;
    }
}
