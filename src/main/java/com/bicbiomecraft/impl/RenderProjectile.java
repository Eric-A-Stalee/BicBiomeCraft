package com.bicbiomecraft.impl;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;

/**
 * Renderer for ParameterizedProjectile entities.
 * Migrated to 1.16.5: getEntityTexture -> getTextureLocation, push -> pushPose, pop -> popPose
 */
public class RenderProjectile extends EntityRenderer<EntityTungFireball> {

    private static final ResourceLocation DEFAULT_TEXTURE =
        new ResourceLocation("bicbiomecraft", "textures/entity/projectile.png");

    public RenderProjectile(EntityRendererManager manager) {
        super(manager);
    }

    @Override
    public void render(EntityTungFireball entity, float entityYaw, float partialTicks,
                       MatrixStack matrixStack, IRenderTypeBuffer buffer, int packedLight) {
        matrixStack.pushPose();
        matrixStack.scale(0.5F, 0.5F, 0.5F);
        matrixStack.popPose();
        super.render(entity, entityYaw, partialTicks, matrixStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityTungFireball entity) {
        return DEFAULT_TEXTURE;
    }
}
