package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ProjectileDefinition;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.util.EnumFacing;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.network.play.server.SPacketChangeGameState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceFluidMode;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * One projectile class for all 14 projectile types.
 *
 * Migrated to 1.13.2:
 * - Entity(World) -> Entity(EntityType, World)
 * - entityInit() -> registerData()
 * - onUpdate() -> tick()
 * - setDead() -> remove()
 * - getEntityBoundingBox() -> getBoundingBox()
 * - mop.entityHit -> mop.entity
 * - capabilities.isCreativeMode -> isCreative()
 * - capabilities.disableDamage -> isCreative()
 * - rayTraceBlocks signature changed (uses RayTraceFluidMode)
 * - getEntitiesWithinAABBExcludingEntity -> getEntitiesInAABBexcluding
 * - onEntityCollidedWithBlock -> onEntityCollision
 * - EntityList removed -> EntityType.create()
 * - writeEntityToNBT/readEntityFromNBT -> writeAdditional/readAdditional
 * - hasKey(String, int) -> contains(String, int)
 * - Block.getCollisionBoundingBox removed -> getCollisionShape
 */
public class ParameterizedProjectile extends Entity implements IProjectile {

    public static EntityType<ParameterizedProjectile> TYPE;

    private static final DataParameter<Byte> CRITICAL_FLAG =
        EntityDataManager.createKey(ParameterizedProjectile.class, DataSerializers.BYTE);
    private static final DataParameter<Integer> HEALTH_COUNTER =
        EntityDataManager.createKey(ParameterizedProjectile.class, DataSerializers.VARINT);

    private int lodgedX = -1;
    private int lodgedY = -1;
    private int lodgedZ = -1;
    private Block lodgedBlock;
    private int lodgedBlockData;

    private boolean inGround;
    public int canBePickedUp;
    public int arrowShake;
    public Entity shootingEntity;

    private int ticksInGround;
    private int ticksInAir;
    private double damage;
    private int knockbackStrength;

    public int innerRotation;
    public int health;

    private ProjectileDefinition definition;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public ParameterizedProjectile(World world) {
        super(TYPE, world);
        setRenderDistanceWeight(10.0D);
        this.setSize(0.5F, 0.5F);
        this.damage = 2.0D;
    }

    public ParameterizedProjectile(World world, double x, double y, double z,
                                   ProjectileDefinition definition) {
        super(TYPE, world);
        setRenderDistanceWeight(10.0D);
        this.setSize(0.5F, 0.5F);
        this.setPosition(x, y, z);
        this.health = 5;
        this.innerRotation = this.rand.nextInt(100000);
        this.definition = definition;
        this.damage = definition != null ? definition.baseDamage() : 2.0D;
    }

    public ParameterizedProjectile(World world, EntityLivingBase shooter,
                                   EntityLivingBase target, float velocity, float spread,
                                   ProjectileDefinition definition) {
        super(TYPE, world);
        setRenderDistanceWeight(10.0D);
        this.shootingEntity = shooter;
        this.definition = definition;
        this.damage = definition != null ? definition.baseDamage() : 2.0D;

        if (shooter instanceof EntityPlayer) {
            this.canBePickedUp = 1;
        }

        this.posY = shooter.posY + (double) shooter.getEyeHeight() - 0.10000000149011612D;
        double dx = target.posX - shooter.posX;
        double dy = target.getBoundingBox().minY + (double) (target.height / 3.0F) - this.posY;
        double dz = target.posZ - shooter.posZ;
        double hDist = (double) MathHelper.sqrt(dx * dx + dz * dz);

        if (hDist >= 1.0E-7D) {
            float yaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
            float pitch = (float) (-(Math.atan2(dy, hDist) * 180.0D / Math.PI));
            double nx = dx / hDist;
            double nz = dz / hDist;
            this.setLocationAndAngles(shooter.posX + nx, this.posY, shooter.posZ + nz, yaw, pitch);
            float arc = (float) hDist * 0.2F;
            this.shoot(dx, dy + (double) arc, dz, velocity, spread);
        }
    }

    public ParameterizedProjectile(World world, EntityLivingBase shooter, float velocity,
                                   ProjectileDefinition definition) {
        super(TYPE, world);
        setRenderDistanceWeight(10.0D);
        this.shootingEntity = shooter;
        this.definition = definition;
        this.damage = definition != null ? definition.baseDamage() : 2.0D;

        if (shooter instanceof EntityPlayer) {
            this.canBePickedUp = 1;
        }

        this.setSize(0.5F, 0.5F);
        this.setLocationAndAngles(
                shooter.posX,
                shooter.posY + (double) shooter.getEyeHeight(),
                shooter.posZ,
                shooter.rotationYaw,
                shooter.rotationPitch);
        this.posX -= (double) (MathHelper.cos(this.rotationYaw / 180.0F * (float) Math.PI) * 0.16F);
        this.posY -= 0.10000000149011612D;
        this.posZ -= (double) (MathHelper.sin(this.rotationYaw / 180.0F * (float) Math.PI) * 0.16F);
        this.setPosition(this.posX, this.posY, this.posZ);

        this.motionX = (double) (-MathHelper.sin(this.rotationYaw / 180.0F * (float) Math.PI)
                * MathHelper.cos(this.rotationPitch / 180.0F * (float) Math.PI));
        this.motionZ = (double) (MathHelper.cos(this.rotationYaw / 180.0F * (float) Math.PI)
                * MathHelper.cos(this.rotationPitch / 180.0F * (float) Math.PI));
        this.motionY = (double) (-MathHelper.sin(this.rotationPitch / 180.0F * (float) Math.PI));
        this.shoot(this.motionX, this.motionY, this.motionZ, velocity * 1.5F, 1.0F);
    }

    // -------------------------------------------------------------------------
    // Entity initialisation (1.13.2: registerData instead of entityInit)
    // -------------------------------------------------------------------------

    @Override
    protected void registerData() {
        this.dataManager.register(CRITICAL_FLAG, Byte.valueOf((byte) 0));
        this.dataManager.register(HEALTH_COUNTER, Integer.valueOf(this.health));
    }

    // -------------------------------------------------------------------------
    // IProjectile
    // -------------------------------------------------------------------------

    @Override
    public void shoot(double mx, double my, double mz,
                                    float velocity, float spread) {
        float mag = MathHelper.sqrt(mx * mx + my * my + mz * mz);
        mx /= (double) mag;
        my /= (double) mag;
        mz /= (double) mag;
        mx += this.rand.nextGaussian() * (double) (this.rand.nextBoolean() ? -1 : 1)
                * 0.007499999832361937D * (double) spread;
        my += this.rand.nextGaussian() * (double) (this.rand.nextBoolean() ? -1 : 1)
                * 0.007499999832361937D * (double) spread;
        mz += this.rand.nextGaussian() * (double) (this.rand.nextBoolean() ? -1 : 1)
                * 0.007499999832361937D * (double) spread;
        mx *= (double) velocity;
        my *= (double) velocity;
        mz *= (double) velocity;
        this.motionX = mx;
        this.motionY = my;
        this.motionZ = mz;
        float hMag = MathHelper.sqrt(mx * mx + mz * mz);
        this.prevRotationYaw = this.rotationYaw =
                (float) (Math.atan2(mx, mz) * 180.0D / Math.PI);
        this.prevRotationPitch = this.rotationPitch =
                (float) (Math.atan2(my, (double) hMag) * 180.0D / Math.PI);
        this.ticksInGround = 0;
    }

    // -------------------------------------------------------------------------
    // Client-side sync
    // -------------------------------------------------------------------------

    @OnlyIn(Dist.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z,
                                        float yaw, float pitch, int inc) {
        this.setPosition(x, y, z);
        this.setRotation(yaw, pitch);
    }

    @OnlyIn(Dist.CLIENT)
    public void setVelocity(double vx, double vy, double vz) {
        this.motionX = vx;
        this.motionY = vy;
        this.motionZ = vz;

        if (this.prevRotationPitch == 0.0F && this.prevRotationYaw == 0.0F) {
            float f = MathHelper.sqrt(vx * vx + vz * vz);
            this.prevRotationYaw = this.rotationYaw =
                    (float) (Math.atan2(vx, vz) * 180.0D / Math.PI);
            this.prevRotationPitch = this.rotationPitch =
                    (float) (Math.atan2(vy, (double) f) * 180.0D / Math.PI);
            this.setLocationAndAngles(this.posX, this.posY, this.posZ,
                    this.rotationYaw, this.rotationPitch);
            this.ticksInGround = 0;
        }
    }

    // -------------------------------------------------------------------------
    // Main update loop (1.13.2: tick() instead of onUpdate())
    // -------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();

        if (this.prevRotationPitch == 0.0F && this.prevRotationYaw == 0.0F) {
            float hMag = MathHelper.sqrt(this.motionX * this.motionX
                    + this.motionZ * this.motionZ);
            this.prevRotationYaw = this.rotationYaw =
                    (float) (Math.atan2(this.motionX, this.motionZ) * 180.0D / Math.PI);
            this.prevRotationPitch = this.rotationPitch =
                    (float) (Math.atan2(this.motionY, (double) hMag) * 180.0D / Math.PI);
        }

        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        ++this.innerRotation;
        this.dataManager.set(HEALTH_COUNTER, Integer.valueOf(this.health));

        if (definition != null && definition.particleType() != null
                && !definition.particleType().isEmpty()) {
            this.world.addParticle(net.minecraft.init.Particles.SMOKE, false,
                    this.posX, this.posY, this.posZ, 0.0D, 0.0D, 0.0D);
        }

        net.minecraft.util.math.BlockPos lodgedPos = new net.minecraft.util.math.BlockPos(this.lodgedX, this.lodgedY, this.lodgedZ);
        Block lodgedNow = this.world.getBlockState(lodgedPos).getBlock();
        if (this.world.getBlockState(lodgedPos).getMaterial() != Material.AIR) {
            // In 1.13.2, getCollisionBoundingBox is removed. Use VoxelShape.
            net.minecraft.util.math.shapes.VoxelShape shape = this.world.getBlockState(lodgedPos)
                .getCollisionShape(this.world, lodgedPos);
            if (!shape.isEmpty() && shape.getBoundingBox().offset(lodgedPos).contains(
                    new Vec3d(this.posX, this.posY, this.posZ))) {
                this.inGround = true;
            }
        }

        if (this.arrowShake > 0) {
            --this.arrowShake;
        }

        if (this.inGround) {
            if (lodgedNow == this.lodgedBlock) {
                ++this.ticksInGround;
                applyInGroundEffect();
            } else {
                this.inGround = false;
                this.motionX *= (double) (this.rand.nextFloat() * 0.2F);
                this.motionY *= (double) (this.rand.nextFloat() * 0.2F);
                this.motionZ *= (double) (this.rand.nextFloat() * 0.2F);
                this.ticksInGround = 0;
                this.ticksInAir = 0;
            }
            return;
        }

        ++this.ticksInAir;

        Vec3d posVec  = new Vec3d(this.posX, this.posY, this.posZ);
        Vec3d nextVec = new Vec3d(
                this.posX + this.motionX,
                this.posY + this.motionY,
                this.posZ + this.motionZ);

        // 1.13.2: rayTraceBlocks uses RayTraceFluidMode
        RayTraceResult mop = this.world.rayTraceBlocks(
                posVec, nextVec, RayTraceFluidMode.NEVER);

        posVec  = new Vec3d(this.posX, this.posY, this.posZ);
        nextVec = new Vec3d(
                this.posX + this.motionX,
                this.posY + this.motionY,
                this.posZ + this.motionZ);
        if (mop != null) {
            nextVec = new Vec3d(mop.hitVec.x, mop.hitVec.y, mop.hitVec.z);
        }

        // Entity sweep
        Entity hitEntity = null;
        // 1.13.2: getEntitiesInAABBexcluding
        List<Entity> nearbyEntities = this.world.getEntitiesInAABBexcluding(
                this,
                this.getBoundingBox()
                        .expand(this.motionX, this.motionY, this.motionZ)
                        .grow(1.0D),
                null);
        double closestDist = 0.0D;

        for (int idx = 0; idx < nearbyEntities.size(); ++idx) {
            Entity candidate = nearbyEntities.get(idx);
            if (!candidate.canBeCollidedWith()) continue;
            if (candidate == this.shootingEntity && this.ticksInAir < 5) continue;

            AxisAlignedBB expanded = candidate.getBoundingBox().grow(0.3D);
            RayTraceResult candidateMop = expanded.calculateIntercept(posVec, nextVec);
            if (candidateMop != null) {
                double dist = posVec.distanceTo(candidateMop.hitVec);
                if (dist < closestDist || closestDist == 0.0D) {
                    hitEntity = candidate;
                    closestDist = dist;
                }
            }
        }

        if (hitEntity != null) {
            mop = new RayTraceResult(hitEntity);
        }

        // PVP guard
        if (mop != null && mop.entity instanceof EntityPlayer) {
            EntityPlayer target = (EntityPlayer) mop.entity;
            if (target.isCreative()
                    || (this.shootingEntity instanceof EntityPlayer
                            && !((EntityPlayer) this.shootingEntity).canAttackPlayer(target))) {
                mop = null;
            }
        }

        if (mop != null) {
            if (mop.entity != null) {
                handleEntityHit(mop);
            } else {
                handleBlockHit(mop);
            }
        }

        if (this.getIsCritical()) {
            for (int i = 0; i < 4; ++i) {
                this.world.addParticle(net.minecraft.init.Particles.CRIT, false,
                        this.posX + this.motionX * (double) i / 4.0D,
                        this.posY + this.motionY * (double) i / 4.0D,
                        this.posZ + this.motionZ * (double) i / 4.0D,
                        -this.motionX, -this.motionY + 0.2D, -this.motionZ);
            }
        }

        this.posX += this.motionX;
        this.posY += this.motionY;
        this.posZ += this.motionZ;

        float hMag2 = MathHelper.sqrt(
                this.motionX * this.motionX + this.motionZ * this.motionZ);
        this.rotationYaw =
                (float) (Math.atan2(this.motionX, this.motionZ) * 180.0D / Math.PI);
        float newPitch =
                (float) (Math.atan2(this.motionY, (double) hMag2) * 180.0D / Math.PI);

        while (newPitch - this.prevRotationPitch < -180.0F) this.prevRotationPitch -= 360.0F;
        while (newPitch - this.prevRotationPitch >= 180.0F) this.prevRotationPitch += 360.0F;
        while (this.rotationYaw - this.prevRotationYaw < -180.0F) this.prevRotationYaw -= 360.0F;
        while (this.rotationYaw - this.prevRotationYaw >= 180.0F) this.prevRotationYaw += 360.0F;

        this.rotationPitch = this.prevRotationPitch + (newPitch - this.prevRotationPitch) * 0.2F;
        this.rotationYaw   = this.prevRotationYaw + (this.rotationYaw - this.prevRotationYaw) * 0.2F;

        float drag = 0.99F;
        if (this.isInWater()) {
            for (int l = 0; l < 4; ++l) {
                this.world.addParticle(net.minecraft.init.Particles.BUBBLE, false,
                        this.posX - this.motionX * 0.25D,
                        this.posY - this.motionY * 0.25D,
                        this.posZ - this.motionZ * 0.25D,
                        this.motionX, this.motionY, this.motionZ);
            }
            drag = 0.8F;
        }
        if (this.isWet()) {
            this.extinguish();
        }
        this.motionX *= (double) drag;
        this.motionY *= (double) drag;
        this.motionZ *= (double) drag;
        this.motionY -= 0.05D;

        this.setPosition(this.posX, this.posY, this.posZ);
        this.doBlockCollisions();
    }

    // -------------------------------------------------------------------------
    // Hit handlers
    // -------------------------------------------------------------------------

    private void handleEntityHit(RayTraceResult mop) {
        float speed = MathHelper.sqrt(
                this.motionX * this.motionX
                        + this.motionY * this.motionY
                        + this.motionZ * this.motionZ);
        int rawDamage = MathHelper.ceil((double) speed * this.damage);

        if (this.getIsCritical()) {
            rawDamage += this.rand.nextInt(rawDamage / 2 + 2);
        }

        DamageSource src = (this.shootingEntity == null)
                ? DamageSource.causeThrownDamage(this, this)
                : DamageSource.causeThrownDamage(this, this.shootingEntity);

        if (this.isBurning() && !(mop.entity instanceof EntityEnderman)) {
            mop.entity.setFire(5);
        }

        if (mop.entity.attackEntityFrom(src, (float) rawDamage)) {
            if (mop.entity instanceof EntityLivingBase) {
                EntityLivingBase livingTarget = (EntityLivingBase) mop.entity;

                if (!this.world.isRemote) {
                    livingTarget.setArrowCountInEntity(
                            livingTarget.getArrowCountInEntity() + 1);
                }

                if (this.knockbackStrength > 0) {
                    float hMag = MathHelper.sqrt(
                            this.motionX * this.motionX + this.motionZ * this.motionZ);
                    if (hMag > 0.0F) {
                        livingTarget.addVelocity(
                                this.motionX * (double) this.knockbackStrength * 0.6D / (double) hMag,
                                0.1D,
                                this.motionZ * (double) this.knockbackStrength * 0.6D / (double) hMag);
                    }
                }

                if (this.shootingEntity instanceof EntityLivingBase) {
                    EnchantmentHelper.applyThornEnchantments(
                            livingTarget, (EntityLivingBase) this.shootingEntity);
                    EnchantmentHelper.applyArthropodEnchantments(
                            (EntityLivingBase) this.shootingEntity, livingTarget);
                }

                if (this.shootingEntity instanceof EntityPlayerMP
                        && mop.entity != this.shootingEntity
                        && mop.entity instanceof EntityPlayer) {
                    ((EntityPlayerMP) this.shootingEntity).connection
                            .sendPacket(new SPacketChangeGameState(6, 0.0F));
                }
            }

            this.playSound(net.minecraft.init.SoundEvents.ENTITY_ARROW_HIT, 1.0F,
                    1.2F / (this.rand.nextFloat() * 0.2F + 0.9F));

            applyEntityHitEffect(mop);

            if (!(mop.entity instanceof EntityEnderman)) {
                this.remove();
            }
        } else {
            this.motionX *= -0.10000000149011612D;
            this.motionY *= -0.10000000149011612D;
            this.motionZ *= -0.10000000149011612D;
            this.rotationYaw += 180.0F;
            this.prevRotationYaw += 180.0F;
            this.ticksInAir = 0;
        }
    }

    private void handleBlockHit(RayTraceResult mop) {
        this.lodgedX = mop.getBlockPos().getX();
        this.lodgedY = mop.getBlockPos().getY();
        this.lodgedZ = mop.getBlockPos().getZ();
        this.lodgedBlock = this.world.getBlockState(new net.minecraft.util.math.BlockPos(this.lodgedX, this.lodgedY, this.lodgedZ)).getBlock();
        this.lodgedBlockData = 0;

        this.motionX = (double) ((float) (mop.hitVec.x - this.posX));
        this.motionY = (double) ((float) (mop.hitVec.y - this.posY));
        this.motionZ = (double) ((float) (mop.hitVec.z - this.posZ));
        float mag = MathHelper.sqrt(
                this.motionX * this.motionX
                        + this.motionY * this.motionY
                        + this.motionZ * this.motionZ);
        this.posX -= this.motionX / (double) mag * 0.05D;
        this.posY -= this.motionY / (double) mag * 0.05D;
        this.posZ -= this.motionZ / (double) mag * 0.05D;

        this.playSound(net.minecraft.init.SoundEvents.ENTITY_ARROW_HIT, 1.0F,
                1.2F / (this.rand.nextFloat() * 0.2F + 0.9F));
        this.inGround = true;
        this.arrowShake = 7;
        this.setIsCritical(false);

        // 1.13.2: onEntityCollision instead of onEntityCollidedWithBlock
        if (this.world.getBlockState(new net.minecraft.util.math.BlockPos(this.lodgedX, this.lodgedY, this.lodgedZ)).getMaterial() != Material.AIR) {
            net.minecraft.util.math.BlockPos lodgePos = new net.minecraft.util.math.BlockPos(this.lodgedX, this.lodgedY, this.lodgedZ);
            this.lodgedBlock.onEntityCollision(
                    this.world.getBlockState(lodgePos), this.world, lodgePos, this);
        }

        if (definition != null
                && definition.onHitEffect() == ProjectileDefinition.ProjectileEffect.PLACE_BLOCK
                && !this.world.isRemote) {
            int bx = this.lodgedX, by = this.lodgedY, bz = this.lodgedZ;
            EnumFacing hitFace = mop.sideHit;
            if (hitFace != null) {
                switch (hitFace) {
                    case DOWN: by--; break;
                    case UP: by++; break;
                    case NORTH: bz--; break;
                    case SOUTH: bz++; break;
                    case WEST: bx--; break;
                    case EAST: bx++; break;
                    default: break;
                }
            }
            if (this.world.isAirBlock(new net.minecraft.util.math.BlockPos(bx, by, bz))) {
                this.world.setBlockState(new net.minecraft.util.math.BlockPos(bx, by, bz), Blocks.GLASS.getDefaultState());
            }
            this.remove();
        }
    }

    // -------------------------------------------------------------------------
    // Effect dispatch
    // -------------------------------------------------------------------------

    private void applyEntityHitEffect(RayTraceResult mop) {
        if (definition == null) return;

        switch (definition.onHitEffect()) {
            case NONE:
                break;
            case EXPLOSION:
            case CUSTOM_EXPLOSION:
                if (!this.world.isRemote) {
                    this.world.createExplosion(this, this.posX, this.posY, this.posZ,
                            definition.effectSize(), true);
                }
                break;
            case FIRE:
                mop.entity.setFire((int) definition.effectSize());
                break;
            case PLACE_BLOCK:
                break;
            case TELEPORT:
                if (!this.world.isRemote) {
                    mop.entity.remove();
                }
                break;
            case DESTROY_AND_REPLACE:
                if (!this.world.isRemote) {
                    double tx = mop.entity.posX;
                    double ty = mop.entity.posY;
                    double tz = mop.entity.posZ;
                    float  tr = mop.entity.rotationYaw;
                    mop.entity.remove();
                    net.minecraft.entity.monster.EntitySilverfish silverfish =
                            new net.minecraft.entity.monster.EntitySilverfish(this.world);
                    silverfish.setLocationAndAngles(tx, ty, tz, tr, 0.0F);
                    this.world.spawnEntity(silverfish);
                }
                break;
            case SUMMON_ENTITY:
                if (!this.world.isRemote) {
                    double sx = (mop.entity != null) ? mop.entity.posX : this.posX;
                    double sy = (mop.entity != null) ? mop.entity.posY : this.posY;
                    double sz = (mop.entity != null) ? mop.entity.posZ : this.posZ;
                    if (mop.entity != null) mop.entity.remove();
                    spawnDefinedEntity(sx, sy, sz);
                }
                break;
            default:
                break;
        }
    }

    private void applyInGroundEffect() {
        if (definition == null) {
            if (this.ticksInGround >= 1200) {
                this.remove();
            }
            return;
        }

        switch (definition.onHitEffect()) {
            case EXPLOSION:
            case CUSTOM_EXPLOSION:
                if (this.ticksInGround >= 1) {
                    if (!this.world.isRemote) {
                        this.world.createExplosion(this, this.posX, this.posY, this.posZ,
                                definition.effectSize(), true);
                    }
                    this.remove();
                }
                break;
            case FIRE:
                if (!this.world.isRemote) {
                    int fx = MathHelper.floor(this.posX);
                    int fy = MathHelper.floor(this.posY);
                    int fz = MathHelper.floor(this.posZ);
                    if (this.world.getBlockState(new net.minecraft.util.math.BlockPos(fx, fy, fz)).getBlock() != Blocks.FIRE) {
                        this.world.setBlockState(new net.minecraft.util.math.BlockPos(fx, fy, fz), Blocks.FIRE.getDefaultState());
                    }
                }
                if (this.ticksInGround >= 10) {
                    this.remove();
                }
                break;
            case PLACE_BLOCK:
            case DESTROY_AND_REPLACE:
            case SUMMON_ENTITY:
                if (this.ticksInGround >= 10) {
                    this.remove();
                }
                break;
            case NONE:
            case TELEPORT:
            default:
                if (this.ticksInGround >= 1200) {
                    this.remove();
                }
                break;
        }
    }

    private void spawnDefinedEntity(double x, double y, double z) {
        // EntityList removed in 1.13.2 -- fallback to Silverfish
        // TODO: Use EntityType registry to look up entity by ResourceLocation
        net.minecraft.entity.monster.EntitySilverfish spawned =
                new net.minecraft.entity.monster.EntitySilverfish(this.world);
        spawned.setLocationAndAngles(x, y, z, this.rotationYaw, 0.0F);
        this.world.spawnEntity(spawned);
        this.world.addParticle(net.minecraft.init.Particles.SMOKE, false, x, y + 0.5D, z, 0.0D, 0.0D, 0.0D);
    }

    // -------------------------------------------------------------------------
    // Player pick-up
    // -------------------------------------------------------------------------

    @Override
    public void onCollideWithPlayer(EntityPlayer player) {
        if (!this.world.isRemote && this.inGround && this.arrowShake <= 0) {
            boolean canPickUp =
                    this.canBePickedUp == 1
                            || (this.canBePickedUp == 2 && player.isCreative());

            if (this.canBePickedUp == 1
                    && !player.inventory.addItemStackToInventory(
                            new ItemStack(Items.ARROW, 1))) {
                canPickUp = false;
            }

            if (canPickUp) {
                this.playSound(net.minecraft.init.SoundEvents.ENTITY_ITEM_PICKUP, 0.2F,
                        ((this.rand.nextFloat() - this.rand.nextFloat()) * 0.7F + 1.0F) * 2.0F);
                player.onItemPickup(this, 1);
                this.remove();
            }
        }
    }

    // -------------------------------------------------------------------------
    // NBT persistence
    // -------------------------------------------------------------------------

    @Override
    public void writeAdditional(NBTTagCompound tag) {
        tag.setShort("xTile",   (short) this.lodgedX);
        tag.setShort("yTile",   (short) this.lodgedY);
        tag.setShort("zTile",   (short) this.lodgedZ);
        tag.setShort("life",    (short) this.ticksInGround);
        if (this.lodgedBlock != null && this.lodgedBlock.getRegistryName() != null) {
            tag.setString("inTile", this.lodgedBlock.getRegistryName().toString());
        }
        tag.setByte("inData",   (byte) this.lodgedBlockData);
        tag.setByte("shake",    (byte) this.arrowShake);
        tag.setByte("inGround", (byte) (this.inGround ? 1 : 0));
        tag.setByte("pickup",   (byte) this.canBePickedUp);
        tag.setDouble("damage", this.damage);

        if (this.definition != null) {
            tag.setString("definitionId", this.definition.id());
        }
    }

    @Override
    public void readAdditional(NBTTagCompound tag) {
        this.lodgedX         = tag.getShort("xTile");
        this.lodgedY         = tag.getShort("yTile");
        this.lodgedZ         = tag.getShort("zTile");
        this.ticksInGround   = tag.getShort("life");
        if (tag.hasKey("inTile")) {
            net.minecraft.util.ResourceLocation rl = new net.minecraft.util.ResourceLocation(tag.getString("inTile"));
            this.lodgedBlock = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(rl);
        }
        this.lodgedBlockData = tag.getByte("inData") & 255;
        this.arrowShake      = tag.getByte("shake") & 255;
        this.inGround        = tag.getByte("inGround") == 1;

        if (tag.contains("damage", 99)) {
            this.damage = tag.getDouble("damage");
        }
        if (tag.contains("pickup", 99)) {
            this.canBePickedUp = tag.getByte("pickup");
        } else if (tag.contains("player", 99)) {
            this.canBePickedUp = tag.getBoolean("player") ? 1 : 0;
        }

        if (tag.hasKey("definitionId")) {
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

    // -------------------------------------------------------------------------
    // Misc overrides
    // -------------------------------------------------------------------------

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public boolean canBeAttackedWithItem() {
        return false;
    }

    // -------------------------------------------------------------------------
    // Critical-hit flag
    // -------------------------------------------------------------------------

    public void setIsCritical(boolean critical) {
        byte b = this.dataManager.get(CRITICAL_FLAG).byteValue();
        this.dataManager.set(CRITICAL_FLAG,
                Byte.valueOf(critical ? (byte) (b | 1) : (byte) (b & -2)));
    }

    public boolean getIsCritical() {
        return (this.dataManager.get(CRITICAL_FLAG).byteValue() & 1) != 0;
    }

    // -------------------------------------------------------------------------
    // Damage / knockback accessors
    // -------------------------------------------------------------------------

    public void setDamage(double dmg) {
        this.damage = dmg;
    }

    public double getDamage() {
        return this.damage;
    }

    public void setKnockbackStrength(int strength) {
        this.knockbackStrength = strength;
    }

    public ProjectileDefinition getDefinition() {
        return definition;
    }
}
