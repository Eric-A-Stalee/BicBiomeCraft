package com.bicbiomecraft.impl;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;

/**
 * Simple box-based model for turret entities.
 * Migrated to 1.15.2: RendererModel -> ModelRenderer, render() takes MatrixStack + IVertexBuilder.
 */
@SuppressWarnings("rawtypes")
public class ModelTurret extends EntityModel {

    private ModelRenderer base;
    private ModelRenderer head;
    private ModelRenderer barrel;

    public ModelTurret() {
        this.textureWidth = 128;
        this.textureHeight = 128;

        base = new ModelRenderer(this, 0, 0);
        base.addBox(-4F, 0F, -4F, 8, 4, 8);
        base.setRotationPoint(0F, 20F, 0F);

        head = new ModelRenderer(this, 0, 16);
        head.addBox(-3F, -6F, -3F, 6, 6, 6);
        head.setRotationPoint(0F, 20F, 0F);

        barrel = new ModelRenderer(this, 0, 32);
        barrel.addBox(-1F, -5F, -8F, 2, 2, 6);
        barrel.setRotationPoint(0F, 20F, 0F);
    }

    @Override
    public void setRotationAngles(Entity entity, float limbSwing, float limbSwingAmount,
                                   float ageInTicks, float headYaw, float headPitch) {
        this.head.rotateAngleY = headYaw / (180F / (float) Math.PI);
        this.head.rotateAngleX = headPitch / (180F / (float) Math.PI);
        this.barrel.rotateAngleY = this.head.rotateAngleY;
        this.barrel.rotateAngleX = this.head.rotateAngleX;
    }

    @Override
    public void render(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight,
                       int packedOverlay, float red, float green, float blue, float alpha) {
        base.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        head.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        barrel.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
