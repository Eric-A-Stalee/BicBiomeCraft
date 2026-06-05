package com.bicbiomecraft.impl;

import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.entity.model.RendererModel;
import net.minecraft.entity.Entity;

/**
 * Simple box-based model for turret entities.
 * Migrated to 1.14.4: EntityModel<T> requires type param.
 */
@SuppressWarnings("rawtypes")
public class ModelTurret extends EntityModel {

    private RendererModel base;
    private RendererModel head;
    private RendererModel barrel;

    public ModelTurret() {
        this.textureWidth = 128;
        this.textureHeight = 128;

        base = new RendererModel(this, 0, 0);
        base.addBox(-4F, 0F, -4F, 8, 4, 8);
        base.setRotationPoint(0F, 20F, 0F);

        head = new RendererModel(this, 0, 16);
        head.addBox(-3F, -6F, -3F, 6, 6, 6);
        head.setRotationPoint(0F, 20F, 0F);

        barrel = new RendererModel(this, 0, 32);
        barrel.addBox(-1F, -5F, -8F, 2, 2, 6);
        barrel.setRotationPoint(0F, 20F, 0F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount,
                       float ageInTicks, float headYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, headYaw, headPitch, scale, entity);
        base.render(scale);
        head.render(scale);
        barrel.render(scale);
    }

    public void setRotationAngles(float limbSwing, float limbSwingAmount,
                                   float ageInTicks, float headYaw, float headPitch,
                                   float scale, Entity entity) {
        this.head.rotateAngleY = headYaw / (180F / (float) Math.PI);
        this.head.rotateAngleX = headPitch / (180F / (float) Math.PI);
        this.barrel.rotateAngleY = this.head.rotateAngleY;
        this.barrel.rotateAngleX = this.head.rotateAngleX;
    }
}
