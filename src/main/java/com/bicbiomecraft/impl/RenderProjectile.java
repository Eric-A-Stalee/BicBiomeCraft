package com.bicbiomecraft.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderProjectile extends EntityRenderer<EntityTungFireball> {
    private static final ResourceLocation DEFAULT_TEXTURE = ResourceLocation.fromNamespaceAndPath("bicbiomecraft","textures/entity/projectile.png");
    public RenderProjectile(EntityRendererProvider.Context context) { super(context); }
    @Override public void render(EntityTungFireball entity, float entityYaw, float partialTicks, PoseStack matrixStack, MultiBufferSource buffer, int packedLight) {
        matrixStack.pushPose(); matrixStack.scale(0.5F,0.5F,0.5F); matrixStack.popPose();
        super.render(entity, entityYaw, partialTicks, matrixStack, buffer, packedLight);
    }
    @Override public ResourceLocation getTextureLocation(EntityTungFireball entity) { return DEFAULT_TEXTURE; }
}
