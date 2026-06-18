package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ProjectileDefinition;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Explosion;

public class ParameterizedProjectile extends Arrow {
    public static EntityType<ParameterizedProjectile> TYPE;
    private ProjectileDefinition definition;
    public int innerRotation;
    public int health;

    public ParameterizedProjectile(EntityType<? extends Arrow> type, Level world) { super(type, world); this.setBaseDamage(2.0D); }
    public ParameterizedProjectile(Level world, double x, double y, double z, ProjectileDefinition definition) {
        super(world, x, y, z, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null); this.health=5; this.innerRotation=this.random.nextInt(100000);
        this.definition=definition; this.setBaseDamage(definition!=null?definition.baseDamage():2.0D);
    }
    public ParameterizedProjectile(Level world, LivingEntity shooter, LivingEntity target, float velocity, float spread, ProjectileDefinition definition) {
        super(world, shooter, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null); this.definition=definition; this.setBaseDamage(definition!=null?definition.baseDamage():2.0D);
        double dx=target.getX()-shooter.getX(),dy=target.getBoundingBox().minY+(target.getBbHeight()/3F)-(shooter.getY()+shooter.getEyeHeight()),dz=target.getZ()-shooter.getZ();
        this.shoot(dx, dy, dz, velocity, spread);
    }
    public ParameterizedProjectile(Level world, LivingEntity shooter, float velocity, ProjectileDefinition definition) {
        super(world, shooter, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null); this.definition=definition; this.setBaseDamage(definition!=null?definition.baseDamage():2.0D);
        this.shoot((-Mth.sin(this.getYRot()/180F*(float)Math.PI)*Mth.cos(this.getXRot()/180F*(float)Math.PI)),
            (-Mth.sin(this.getXRot()/180F*(float)Math.PI)),
            (Mth.cos(this.getYRot()/180F*(float)Math.PI)*Mth.cos(this.getXRot()/180F*(float)Math.PI)), velocity*1.5F, 1.0F);
    }
    @Override protected void onHit(HitResult result) {
        super.onHit(result); if (definition==null||this.level().isClientSide) return;
        switch (definition.onHitEffect()) {
            case EXPLOSION: case CUSTOM_EXPLOSION:
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), definition.effectSize(), Level.ExplosionInteraction.BLOCK);
                this.discard(); break;
            case FIRE: break;
            case PLACE_BLOCK:
                if (result.getType()==HitResult.Type.BLOCK) {
                    BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
                    if (this.level().isEmptyBlock(pos)) this.level().setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
                    this.discard();
                } break;
            case TELEPORT: case DESTROY_AND_REPLACE: case SUMMON_ENTITY: break;
            case NONE: default: break;
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); if (this.definition!=null) tag.putString("definitionId",this.definition.id()); }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("definitionId")) { String id=tag.getString("definitionId");
            for (com.bicbiomecraft.data.ProjectileDefinition def : com.bicbiomecraft.data.ProjectileDefinitions.ALL) if (def.id().equals(id)) { this.definition=def; break; }
        }
    }
    public ProjectileDefinition getDefinition() { return definition; }
}
