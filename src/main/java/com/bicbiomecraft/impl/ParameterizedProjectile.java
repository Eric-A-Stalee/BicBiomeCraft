package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ProjectileDefinition;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/**
 * Parameterized projectile for staff weapons.
 *
 * Migrated to 1.14.4:
 * In 1.14.4, the projectile physics API changed extensively:
 * - Entity.motionX/Y/Z fields replaced by Vec3d getMotion()/setMotion()
 * - RayTraceResult API completely rewritten (typed results)
 * - Entity.posX/Y/Z still exist as fields in this MCP mapping version
 * - createSpawnPacket() required for all entities
 *
 * This implementation extends ArrowEntity to reuse vanilla projectile physics
 * (flight, collision, gravity) and adds BicBiomeCraft-specific hit effects
 * (explosion, fire, block placement, entity summoning) from ProjectileDefinition.
 *
 * The original 1.13.2 version reimplemented all projectile physics from scratch
 * (800+ lines). This version delegates physics to ArrowEntity and only overrides
 * the effect dispatch.
 */
public class ParameterizedProjectile extends ArrowEntity {

    public static EntityType<ParameterizedProjectile> TYPE;

    private ProjectileDefinition definition;
    public int innerRotation;
    public int health;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public ParameterizedProjectile(EntityType<? extends ArrowEntity> type, World world) {
        super(type, world);
        this.setDamage(2.0D);
    }

    public ParameterizedProjectile(World world, double x, double y, double z,
                                   ProjectileDefinition definition) {
        super(world, x, y, z);
        this.health = 5;
        this.innerRotation = this.rand.nextInt(100000);
        this.definition = definition;
        this.setDamage(definition != null ? definition.baseDamage() : 2.0D);
    }

    public ParameterizedProjectile(World world, LivingEntity shooter,
                                   LivingEntity target, float velocity, float spread,
                                   ProjectileDefinition definition) {
        super(world, shooter);
        this.definition = definition;
        this.setDamage(definition != null ? definition.baseDamage() : 2.0D);

        double dx = target.getPosX() - shooter.getPosX();
        double dy = target.getBoundingBox().minY + (double)(target.getHeight() / 3.0F)
                    - (shooter.getPosY() + (double)shooter.getEyeHeight());
        double dz = target.getPosZ() - shooter.getPosZ();
        this.shoot(dx, dy, dz, velocity, spread);
    }

    public ParameterizedProjectile(World world, LivingEntity shooter, float velocity,
                                   ProjectileDefinition definition) {
        super(world, shooter);
        this.definition = definition;
        this.setDamage(definition != null ? definition.baseDamage() : 2.0D);

        this.shoot(
            (double)(-MathHelper.sin(this.rotationYaw / 180.0F * (float)Math.PI)
                * MathHelper.cos(this.rotationPitch / 180.0F * (float)Math.PI)),
            (double)(-MathHelper.sin(this.rotationPitch / 180.0F * (float)Math.PI)),
            (double)(MathHelper.cos(this.rotationYaw / 180.0F * (float)Math.PI)
                * MathHelper.cos(this.rotationPitch / 180.0F * (float)Math.PI)),
            velocity * 1.5F, 1.0F);
    }

    // -------------------------------------------------------------------------
    // Hit effect dispatch
    // -------------------------------------------------------------------------

    @Override
    protected void onHit(RayTraceResult result) {
        super.onHit(result);

        if (definition == null || this.world.isRemote) return;

        switch (definition.onHitEffect()) {
            case EXPLOSION:
            case CUSTOM_EXPLOSION:
                this.world.createExplosion(this, this.getPosX(), this.getPosY(), this.getPosZ(),
                        definition.effectSize(), net.minecraft.world.Explosion.Mode.DESTROY);
                this.remove();
                break;
            case FIRE:
                // Fire effect is handled by ArrowEntity if setFire() was called
                break;
            case PLACE_BLOCK:
                if (result.getType() == RayTraceResult.Type.BLOCK) {
                    BlockPos pos = new BlockPos(this.getPosX(), this.getPosY(), this.getPosZ());
                    if (this.world.isAirBlock(pos)) {
                        this.world.setBlockState(pos, Blocks.GLASS.getDefaultState());
                    }
                    this.remove();
                }
                break;
            case TELEPORT:
                // Stub -- teleport effect needs entity context
                break;
            case DESTROY_AND_REPLACE:
                // Stub -- entity replacement needs rework for 1.14.4 entity API
                break;
            case SUMMON_ENTITY:
                // Stub -- entity summoning needs rework for 1.14.4 entity API
                break;
            case NONE:
            default:
                break;
        }
    }

    // -------------------------------------------------------------------------
    // NBT persistence
    // -------------------------------------------------------------------------

    @Override
    public void writeAdditional(CompoundNBT tag) {
        super.writeAdditional(tag);
        if (this.definition != null) {
            tag.putString("definitionId", this.definition.id());
        }
    }

    @Override
    public void readAdditional(CompoundNBT tag) {
        super.readAdditional(tag);
        if (tag.contains("definitionId")) {
            String savedId = tag.getString("definitionId");
            for (com.bicbiomecraft.data.ProjectileDefinition def
                    : com.bicbiomecraft.data.ProjectileDefinitions.ALL) {
                if (def.id().equals(savedId)) {
                    this.definition = def;
                    break;
                }
            }
        }
    }

    // Critical-hit and knockback are inherited from ArrowEntity:
    // - setIsCritical(boolean) -> ArrowEntity.setIsCritical()
    // - setKnockbackStrength(int) -> ArrowEntity.setKnockbackStrength()

    // -------------------------------------------------------------------------

    public ProjectileDefinition getDefinition() {
        return definition;
    }

    // damage field inherited from AbstractArrowEntity
}
