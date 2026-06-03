package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Renderer for ParameterizedProjectile entities.
 *
 * In Forge 1.7.10, there is no RenderArrow base class to extend — vanilla's
 * arrow renderer is embedded in RenderArrow which is tightly coupled to
 * EntityArrow.  Since ParameterizedProjectile extends Entity directly
 * (not EntityArrow), we extend Render and draw the projectile as a
 * rotated textured quad (similar to how vanilla renders arrows).
 *
 * The projectile is rendered as a simple oriented billboard that rotates
 * to face the direction of travel, giving it an arrow/bullet appearance.
 *
 * Texture: textures/entity/projectile.png (default arrow-like sprite)
 * Could be extended to read the texture from the ProjectileDefinition.
 */
public class RenderProjectile extends Render {

    private static final ResourceLocation DEFAULT_TEXTURE =
        new ResourceLocation("bicbiomecraft", "textures/entity/projectile.png");

    public RenderProjectile() {
        // No shadow for projectiles
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z,
                         float yaw, float partialTicks) {
        this.bindEntityTexture(entity);

        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glRotatef(entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw)
                * partialTicks - 90.0F, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch)
                * partialTicks, 0.0F, 0.0F, 1.0F);

        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glScalef(0.05F, 0.05F, 0.05F);

        // Draw the projectile as a simple elongated quad (arrow-like shape)
        Tessellator tessellator = Tessellator.instance;

        // Shaft of the arrow/bullet
        float shaftLength = 16.0F;
        float shaftWidth = 2.0F;

        GL11.glNormal3f(0.0F, 0.0F, 1.0F);
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(-shaftWidth, -shaftWidth, 0.0D, 0.0D, 0.0D);
        tessellator.addVertexWithUV(-shaftWidth, -shaftWidth, shaftLength, 1.0D, 0.0D);
        tessellator.addVertexWithUV(shaftWidth, -shaftWidth, shaftLength, 1.0D, 1.0D);
        tessellator.addVertexWithUV(shaftWidth, -shaftWidth, 0.0D, 0.0D, 1.0D);
        tessellator.draw();

        // Opposite face
        GL11.glNormal3f(0.0F, 0.0F, -1.0F);
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(-shaftWidth, shaftWidth, shaftLength, 0.0D, 0.0D);
        tessellator.addVertexWithUV(-shaftWidth, shaftWidth, 0.0D, 1.0D, 0.0D);
        tessellator.addVertexWithUV(shaftWidth, shaftWidth, 0.0D, 1.0D, 1.0D);
        tessellator.addVertexWithUV(shaftWidth, shaftWidth, shaftLength, 0.0D, 1.0D);
        tessellator.draw();

        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        // Could look up the texture from the projectile's definition in the future
        return DEFAULT_TEXTURE;
    }
}
