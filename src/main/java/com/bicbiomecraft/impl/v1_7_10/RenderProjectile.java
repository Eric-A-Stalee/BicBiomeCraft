package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Renderer for ParameterizedProjectile entities.
 * Migrated to 1.12.2: Tessellator API uses BufferBuilder,
 * Render is generic and parameterized on EntityTungFireball.
 */
public class RenderProjectile extends Render<EntityTungFireball> {

    private static final ResourceLocation DEFAULT_TEXTURE =
        new ResourceLocation("bicbiomecraft", "textures/entity/projectile.png");

    public RenderProjectile(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityTungFireball entity, double x, double y, double z,
                         float yaw, float partialTicks) {
        this.bindEntityTexture(entity);

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, (float) z);
        GlStateManager.rotate(entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw)
                * partialTicks - 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch)
                * partialTicks, 0.0F, 0.0F, 1.0F);

        GlStateManager.enableRescaleNormal();
        GlStateManager.scale(0.05F, 0.05F, 0.05F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder worldRenderer = tessellator.getBuffer();

        float shaftLength = 16.0F;
        float shaftWidth = 2.0F;

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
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
