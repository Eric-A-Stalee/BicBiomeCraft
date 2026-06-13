package com.bicbiomecraft.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

@SuppressWarnings("rawtypes")
public class ModelTurret extends EntityModel {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("bicbiomecraft","turret"),"main");
    private final ModelPart base;
    private final ModelPart head;
    private final ModelPart barrel;

    public ModelTurret(ModelPart root) {
        this.base = root.getChild("base");
        this.head = root.getChild("head");
        this.barrel = root.getChild("barrel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        partdefinition.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0,0).addBox(-4F,0F,-4F,8,4,8), PartPose.offset(0F,20F,0F));
        partdefinition.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0,16).addBox(-3F,-6F,-3F,6,6,6), PartPose.offset(0F,20F,0F));
        partdefinition.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(0,32).addBox(-1F,-5F,-8F,2,2,6), PartPose.offset(0F,20F,0F));
        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
        this.head.yRot = headYaw / (180F / (float)Math.PI);
        this.head.xRot = headPitch / (180F / (float)Math.PI);
        this.barrel.yRot = this.head.yRot;
        this.barrel.xRot = this.head.xRot;
    }

    @Override
    public void renderToBuffer(PoseStack matrixStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        base.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        head.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        barrel.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
