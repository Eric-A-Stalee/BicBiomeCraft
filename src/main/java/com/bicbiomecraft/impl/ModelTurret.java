package com.bicbiomecraft.impl;

import net.minecraft.client.renderer.entity.model.ModelBase;
import net.minecraft.client.renderer.entity.model.ModelRenderer;
import net.minecraft.entity.Entity;

/**
 * Simple box-based model for turret entities.
 *
 * Structure:
 *   - Base: flat 8x4x8 platform sitting on the ground
 *   - Head: 6x6x6 box on top of the base (rotates to face target)
 *   - Barrel: 2x2x6 thin rectangle extending forward from the head
 *
 * The head and barrel rotate based on the entity's head yaw/pitch
 * to visually track the turret's current target.
 *
 * Texture layout (128x128):
 *   U=0,  V=0:  Base (8x4x8)
 *   U=0,  V=16: Head (6x6x6)
 *   U=0,  V=32: Barrel (2x2x6)
 */
public class ModelTurret extends ModelBase {

    private ModelRenderer base;
    private ModelRenderer head;
    private ModelRenderer barrel;

    public ModelTurret() {
        this.textureWidth = 128;
        this.textureHeight = 128;

        // Base: flat square platform, resting on the ground (Y=20 puts it at feet level)
        base = new ModelRenderer(this, 0, 0);
        base.addBox(-4F, 0F, -4F, 8, 4, 8);
        base.setRotationPoint(0F, 20F, 0F);

        // Head: smaller box on top of the base
        head = new ModelRenderer(this, 0, 16);
        head.addBox(-3F, -6F, -3F, 6, 6, 6);
        head.setRotationPoint(0F, 20F, 0F);

        // Barrel: thin rectangle extending forward from the head
        barrel = new ModelRenderer(this, 0, 32);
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

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount,
                                   float ageInTicks, float headYaw, float headPitch,
                                   float scale, Entity entity) {
        // Rotate head and barrel toward target (conversion: degrees -> radians)
        this.head.rotateAngleY = headYaw / (180F / (float) Math.PI);
        this.head.rotateAngleX = headPitch / (180F / (float) Math.PI);
        this.barrel.rotateAngleY = this.head.rotateAngleY;
        this.barrel.rotateAngleX = this.head.rotateAngleX;
    }
}
