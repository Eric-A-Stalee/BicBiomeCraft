package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ProjectileDefinition;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/**
 * Parameterized projectile for staff weapons.
 * Migrated to 1.16.5: getPosX/Y/Z -> getX/Y/Z, isRemote -> isClientSide,
 * isAirBlock -> isEmptyBlock, addEntity -> addFreshEntity
 */
public class ParameterizedProjectile extends ArrowEntity {

    public static EntityType<ParameterizedProjectile> TYPE;

    private ProjectileDefinition definition;
    public int innerRotation;
    public int health;

    public ParameterizedProjectile(EntityType<? extends ArrowEntity> type, World world) {
        super(type, world);
        this.setBaseDamage(2.0D);
    }

    public ParameterizedProjectile(World world, double x, double y, double z,
                                   ProjectileDefinition definition) {
        super(world, x, y, z);
        this.health = 5;
        this.innerRotation = this.random.nextInt(100000);
        this.definition = definition;
        this.setBaseDamage(definition != null ? definition.baseDamage() : 2.0D);
    }

    public ParameterizedProjectile(World world, LivingEntity shooter,
                                   LivingEntity target, float velocity, float spread,
                                   ProjectileDefinition definition) {
        super(world, shooter);
        this.definition = definition;
        this.setBaseDamage(definition != null ? definition.baseDamage() : 2.0D);

        double dx = target.getX() - shooter.getX();
        double dy = target.getBoundingBox().minY + (double)(target.getBbHeight() / 3.0F)
                    - (shooter.getY() + (double)shooter.getEyeHeight());
        double dz = target.getZ() - shooter.getZ();
        this.shoot(dx, dy, dz, velocity, spread);
    }

    public ParameterizedProjectile(World world, LivingEntity shooter, float velocity,
                                   ProjectileDefinition definition) {
        super(world, shooter);
        this.definition = definition;
        this.setBaseDamage(definition != null ? definition.baseDamage() : 2.0D);

        this.shoot(
            (double)(-MathHelper.sin(this.yRot / 180.0F * (float)Math.PI)
                * MathHelper.cos(this.xRot / 180.0F * (float)Math.PI)),
            (double)(-MathHelper.sin(this.xRot / 180.0F * (float)Math.PI)),
            (double)(MathHelper.cos(this.yRot / 180.0F * (float)Math.PI)
                * MathHelper.cos(this.xRot / 180.0F * (float)Math.PI)),
            velocity * 1.5F, 1.0F);
    }

    @Override
    protected void onHit(RayTraceResult result) {
        super.onHit(result);

        if (definition == null || this.level.isClientSide) return;

        switch (definition.onHitEffect()) {
            case EXPLOSION:
            case CUSTOM_EXPLOSION:
                this.level.explode(this, this.getX(), this.getY(), this.getZ(),
                        definition.effectSize(), net.minecraft.world.Explosion.Mode.DESTROY);
                this.remove();
                break;
            case FIRE:
                break;
            case PLACE_BLOCK:
                if (result.getType() == RayTraceResult.Type.BLOCK) {
                    BlockPos pos = new BlockPos(this.getX(), this.getY(), this.getZ());
                    if (this.level.isEmptyBlock(pos)) {
                        this.level.setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
                    }
                    this.remove();
                }
                break;
            case TELEPORT:
            case DESTROY_AND_REPLACE:
            case SUMMON_ENTITY:
                break;
            case NONE:
            default:
                break;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        if (this.definition != null) {
            tag.putString("definitionId", this.definition.id());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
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

    public ProjectileDefinition getDefinition() { return definition; }
}
