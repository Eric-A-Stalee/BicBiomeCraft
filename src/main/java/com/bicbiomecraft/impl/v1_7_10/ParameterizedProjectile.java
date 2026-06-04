package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.ProjectileDefinition;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.util.EnumFacing;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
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
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * One projectile class for all 14 projectile types.
 *
 * Consolidated from: EntityBongikaArrow, EntityFirerarArrow, EntityGlassiumArrow,
 *   EntityTeleporiumArrow, EntityForbiddenArrow, EntityNormalBullet,
 *   EntityExplosiveBullet, EntityWarsongBongikaArrow, EntityOmegaBongikaArrow,
 *   EntityWarsongFirerarArrow, EntityWarsongTeleporiumArrow,
 *   EntityLegendaryWarsongTeleporiumArrow, EntityWarsongForbiddenArrow,
 *   EntityLegendaryWarsongForbiddenArrow. (14 original classes)
 *
 * Base class decision:
 *   The PoisenFox reference arrows all extend {@code Entity implements IProjectile}
 *   directly — they each carry the full physics loop in onUpdate().  Neither
 *   EntityArrow nor EntityThrowable is used because EntityArrow is final-ish and
 *   EntityThrowable lacks the arrow-in-ground persistence the reference relies on.
 *   We follow the same pattern here so the behaviour is identical to the originals.
 *
 * On-hit dispatch:
 *   1.  Entity hit  → applyEntityHitEffect()  (damage + special effect)
 *   2.  Block hit   → applyBlockHitEffect()   (effect when arrow first lodges)
 *   3.  In-ground tick → applyInGroundEffect() (delayed effects, e.g. EXPLOSION)
 */
public class ParameterizedProjectile extends Entity implements IProjectile {

    // DataParameters (replacing old DataWatcher slots)
    private static final DataParameter<Byte> CRITICAL_FLAG =
        EntityDataManager.createKey(ParameterizedProjectile.class, DataSerializers.BYTE);
    private static final DataParameter<Integer> HEALTH_COUNTER =
        EntityDataManager.createKey(ParameterizedProjectile.class, DataSerializers.VARINT);

    // -------------------------------------------------------------------------
    // Physics fields (matches reference arrow structure exactly)
    // -------------------------------------------------------------------------

    /** Block coordinate where the arrow is lodged. */
    private int lodgedX = -1;
    private int lodgedY = -1;
    private int lodgedZ = -1;
    /** The block the arrow is lodged in (used to detect if the block was removed). */
    private Block lodgedBlock;
    /** Metadata of the lodged block. */
    private int lodgedBlockData;

    private boolean inGround;
    /** 0 = cannot be picked up, 1 = player can pick up, 2 = creative only. */
    public int canBePickedUp;
    /** Shake animation counter (decremented each tick after impact). */
    public int arrowShake;
    /** The entity that fired this arrow. */
    public Entity shootingEntity;

    private int ticksInGround;
    private int ticksInAir;
    private double damage;
    private int knockbackStrength;

    // Extra fields used by some reference variants for render / network sync
    public int innerRotation;
    public int health;

    // -------------------------------------------------------------------------
    // Definition
    // -------------------------------------------------------------------------

    /**
     * The definition that controls this projectile's damage and on-hit effect.
     * Stored in NBT so the entity survives world save/load.
     */
    private ProjectileDefinition definition;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    /**
     * Required no-arg world constructor — used by entity serialisation and
     * EntityRegistry.  Definition is null until restored from NBT.
     */
    public ParameterizedProjectile(World world) {
        super(world);
        setRenderDistanceWeight(10.0D);
        this.setSize(0.5F, 0.5F);
        this.damage = 2.0D;
    }

    /**
     * Positional constructor (used when spawning at a fixed location, e.g. a
     * turret at coordinate x/y/z).
     */
    public ParameterizedProjectile(World world, double x, double y, double z,
                                   ProjectileDefinition definition) {
        super(world);
        setRenderDistanceWeight(10.0D);
        this.setSize(0.5F, 0.5F);
        this.setPosition(x, y, z);
        
        this.health = 5;
        this.innerRotation = this.rand.nextInt(100000);
        this.definition = definition;
        this.damage = definition != null ? definition.baseDamage() : 2.0D;
    }

    /**
     * Mob-targeting constructor: shooter aims at a specific target entity.
     * Mirrors the (World, EntityLivingBase shooter, EntityLivingBase target, float, float)
     * constructors in the reference classes.
     */
    public ParameterizedProjectile(World world, EntityLivingBase shooter,
                                   EntityLivingBase target, float velocity, float spread,
                                   ProjectileDefinition definition) {
        super(world);
        setRenderDistanceWeight(10.0D);
        this.shootingEntity = shooter;
        this.definition = definition;
        this.damage = definition != null ? definition.baseDamage() : 2.0D;

        if (shooter instanceof EntityPlayer) {
            this.canBePickedUp = 1;
        }

        this.posY = shooter.posY + (double) shooter.getEyeHeight() - 0.10000000149011612D;
        double dx = target.posX - shooter.posX;
        double dy = target.getEntityBoundingBox().minY + (double) (target.height / 3.0F) - this.posY;
        double dz = target.posZ - shooter.posZ;
        double hDist = (double) MathHelper.sqrt(dx * dx + dz * dz);

        if (hDist >= 1.0E-7D) {
            float yaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
            float pitch = (float) (-(Math.atan2(dy, hDist) * 180.0D / Math.PI));
            double nx = dx / hDist;
            double nz = dz / hDist;
            this.setLocationAndAngles(shooter.posX + nx, this.posY, shooter.posZ + nz, yaw, pitch);
            
            float arc = (float) hDist * 0.2F;
            this.setThrowableHeading(dx, dy + (double) arc, dz, velocity, spread);
        }
    }

    /**
     * Bow-fire constructor: shooter aims in the direction they are looking.
     * Mirrors the (World, EntityLivingBase, float) constructor in the reference classes.
     * This is the constructor called by ParameterizedStaff when the player releases.
     */
    public ParameterizedProjectile(World world, EntityLivingBase shooter, float velocity,
                                   ProjectileDefinition definition) {
        super(world);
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
        this.setThrowableHeading(this.motionX, this.motionY, this.motionZ, velocity * 1.5F, 1.0F);
    }

    // -------------------------------------------------------------------------
    // Entity initialisation
    // -------------------------------------------------------------------------

    @Override
    protected void entityInit() {
        // Critical-hit flag (bit 0)
        this.dataManager.register(CRITICAL_FLAG, Byte.valueOf((byte) 0));
        // Health counter used by render
        this.dataManager.register(HEALTH_COUNTER, Integer.valueOf(this.health));
    }

    // -------------------------------------------------------------------------
    // IProjectile — heading setter
    // -------------------------------------------------------------------------

    /**
     * Normalises the direction vector, applies Gaussian spread noise, then
     * scales to the requested velocity.  Identical to setThrowableHeading()
     * in every reference class.
     */
    @Override
    public void setThrowableHeading(double mx, double my, double mz,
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
    // Client-side sync overrides
    // -------------------------------------------------------------------------

    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z,
                                        float yaw, float pitch, int inc) {
        this.setPosition(x, y, z);
        this.setRotation(yaw, pitch);
    }

    @SideOnly(Side.CLIENT)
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
    // Main update loop
    // -------------------------------------------------------------------------

    @Override
    public void onUpdate() {
        super.onUpdate();

        // Initialise rotation angles from velocity on the first tick.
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

        // ---- Trail particles from definition ----
        if (definition != null && definition.particleType() != null
                && !definition.particleType().isEmpty()) {
            // TODO: Map definition.particleType() string to EnumParticleTypes
            // For now using SMOKE_NORMAL as fallback
            this.world.spawnParticle(net.minecraft.util.EnumParticleTypes.SMOKE_NORMAL,
                    this.posX, this.posY, this.posZ, 0.0D, 0.0D, 0.0D);
        }

        // ---- In-ground check: test if the lodged block is still solid ----
        net.minecraft.util.math.BlockPos lodgedPos = new net.minecraft.util.math.BlockPos(this.lodgedX, this.lodgedY, this.lodgedZ);
        Block lodgedNow = this.world.getBlockState(lodgedPos).getBlock();
        if (this.world.getBlockState(lodgedPos).getMaterial() != Material.AIR) {
            AxisAlignedBB bb = lodgedNow.getCollisionBoundingBox(
                    this.world.getBlockState(lodgedPos), this.world, lodgedPos);
            if (bb != null && bb.isVecInside(
                    new Vec3d(this.posX, this.posY, this.posZ))) {
                this.inGround = true;
            }
        }

        if (this.arrowShake > 0) {
            --this.arrowShake;
        }

        // ---- Branch: arrow is lodged in a block ----
        if (this.inGround) {
            int meta = 0; // metadata handled via IBlockState in 1.8.9

            if (lodgedNow == this.lodgedBlock) {
                ++this.ticksInGround;
                applyInGroundEffect();
            } else {
                // Block was removed — arrow falls free again.
                this.inGround = false;
                this.motionX *= (double) (this.rand.nextFloat() * 0.2F);
                this.motionY *= (double) (this.rand.nextFloat() * 0.2F);
                this.motionZ *= (double) (this.rand.nextFloat() * 0.2F);
                this.ticksInGround = 0;
                this.ticksInAir = 0;
            }
            return; // skip flight physics while grounded
        }

        // ---- Branch: arrow is in flight ----
        ++this.ticksInAir;

        Vec3d posVec  = new Vec3d(this.posX, this.posY, this.posZ);
        Vec3d nextVec = new Vec3d(
                this.posX + this.motionX,
                this.posY + this.motionY,
                this.posZ + this.motionZ);

        // Block ray-cast
        RayTraceResult mop = this.world.rayTraceBlocks(
                posVec, nextVec, false, true, false);

        // Re-compute next position for entity sweep (mop may have shortened it)
        posVec  = new Vec3d(this.posX, this.posY, this.posZ);
        nextVec = new Vec3d(
                this.posX + this.motionX,
                this.posY + this.motionY,
                this.posZ + this.motionZ);
        if (mop != null) {
            nextVec = new Vec3d(
                    mop.hitVec.xCoord, mop.hitVec.yCoord, mop.hitVec.zCoord);
        }

        // Entity sweep — find the closest collideable entity in the path.
        Entity hitEntity = null;
        List<?> nearbyEntities = this.world.getEntitiesWithinAABBExcludingEntity(
                this,
                this.getEntityBoundingBox()
                        .expand(this.motionX, this.motionY, this.motionZ)
                        .expand(1.0D, 1.0D, 1.0D));
        double closestDist = 0.0D;

        for (int idx = 0; idx < nearbyEntities.size(); ++idx) {
            Entity candidate = (Entity) nearbyEntities.get(idx);
            if (!candidate.canBeCollidedWith()) continue;
            if (candidate == this.shootingEntity && this.ticksInAir < 5) continue;

            AxisAlignedBB expanded = candidate.getEntityBoundingBox().expand(0.3D, 0.3D, 0.3D);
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

        // PVP guard: ignore hits on players who have damage disabled.
        if (mop != null && mop.entityHit instanceof EntityPlayer) {
            EntityPlayer target = (EntityPlayer) mop.entityHit;
            if (target.capabilities.disableDamage
                    || (this.shootingEntity instanceof EntityPlayer
                            && !((EntityPlayer) this.shootingEntity).canAttackPlayer(target))) {
                mop = null;
            }
        }

        // ---- Process the hit ----
        if (mop != null) {
            if (mop.entityHit != null) {
                // Hit an entity.
                handleEntityHit(mop);
            } else {
                // Hit a block — lodge the arrow.
                handleBlockHit(mop);
            }
        }

        // Critical-hit particle trail.
        if (this.getIsCritical()) {
            for (int i = 0; i < 4; ++i) {
                this.world.spawnParticle(net.minecraft.util.EnumParticleTypes.CRIT,
                        this.posX + this.motionX * (double) i / 4.0D,
                        this.posY + this.motionY * (double) i / 4.0D,
                        this.posZ + this.motionZ * (double) i / 4.0D,
                        -this.motionX, -this.motionY + 0.2D, -this.motionZ);
            }
        }

        // Advance position.
        this.posX += this.motionX;
        this.posY += this.motionY;
        this.posZ += this.motionZ;

        // Update rotation to face the direction of travel.
        float hMag = MathHelper.sqrt(
                this.motionX * this.motionX + this.motionZ * this.motionZ);
        this.rotationYaw =
                (float) (Math.atan2(this.motionX, this.motionZ) * 180.0D / Math.PI);
        float newPitch =
                (float) (Math.atan2(this.motionY, (double) hMag) * 180.0D / Math.PI);

        // Smooth yaw / pitch wrap.
        while (newPitch - this.prevRotationPitch < -180.0F) this.prevRotationPitch -= 360.0F;
        while (newPitch - this.prevRotationPitch >= 180.0F) this.prevRotationPitch += 360.0F;
        while (this.rotationYaw - this.prevRotationYaw < -180.0F) this.prevRotationYaw -= 360.0F;
        while (this.rotationYaw - this.prevRotationYaw >= 180.0F) this.prevRotationYaw += 360.0F;

        this.rotationPitch = this.prevRotationPitch + (newPitch - this.prevRotationPitch) * 0.2F;
        this.rotationYaw   = this.prevRotationYaw + (this.rotationYaw - this.prevRotationYaw) * 0.2F;

        // Apply drag and gravity.
        float drag = 0.99F;
        if (this.isInWater()) {
            for (int l = 0; l < 4; ++l) {
                this.world.spawnParticle(net.minecraft.util.EnumParticleTypes.WATER_BUBBLE,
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
        this.motionY -= 0.05D; // gravity

        this.setPosition(this.posX, this.posY, this.posZ);
        this.doBlockCollisions(); // check block collisions (updates isBurning, etc.)
    }

    // -------------------------------------------------------------------------
    // Hit handlers
    // -------------------------------------------------------------------------

    /**
     * Called when the projectile hits a living or non-living entity.
     * Applies base arrow damage then dispatches the definition's on-hit effect.
     */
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

        // Flame arrow transfers fire to target.
        if (this.isBurning() && !(mop.entityHit instanceof EntityEnderman)) {
            mop.entityHit.setFire(5);
        }

        if (mop.entityHit.attackEntityFrom(src, (float) rawDamage)) {
            if (mop.entityHit instanceof EntityLivingBase) {
                EntityLivingBase livingTarget = (EntityLivingBase) mop.entityHit;

                if (!this.world.isRemote) {
                    livingTarget.setArrowCountInEntity(
                            livingTarget.getArrowCountInEntity() + 1);
                }

                // Knockback enchantment.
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

                // Enchantment side-effects (Thorns, etc.).
                if (this.shootingEntity instanceof EntityLivingBase) {
                    EnchantmentHelper.applyThornEnchantments(
                            livingTarget, (EntityLivingBase) this.shootingEntity);
                    EnchantmentHelper.applyArthropodEnchantments(
                            (EntityLivingBase) this.shootingEntity, livingTarget);
                }

                // Notify shooter's client on PvP hit.
                if (this.shootingEntity instanceof EntityPlayerMP
                        && mop.entityHit != this.shootingEntity
                        && mop.entityHit instanceof EntityPlayer) {
                    ((EntityPlayerMP) this.shootingEntity).connection
                            .sendPacket(new SPacketChangeGameState(6, 0.0F));
                }
            }

            this.playSound(net.minecraft.init.SoundEvents.ENTITY_ARROW_HIT, 1.0F,
                    1.2F / (this.rand.nextFloat() * 0.2F + 0.9F));

            // Apply the definition's special entity-hit effect.
            applyEntityHitEffect(mop);

            if (!(mop.entityHit instanceof EntityEnderman)) {
                this.setDead();
            }
        } else {
            // Arrow bounced off — reverse direction.
            this.motionX *= -0.10000000149011612D;
            this.motionY *= -0.10000000149011612D;
            this.motionZ *= -0.10000000149011612D;
            this.rotationYaw += 180.0F;
            this.prevRotationYaw += 180.0F;
            this.ticksInAir = 0;
        }
    }

    /**
     * Called when the projectile embeds in a block.
     * Records the lodged position and applies any immediate block-hit effects.
     */
    private void handleBlockHit(RayTraceResult mop) {
        this.lodgedX = mop.getBlockPos().getX();
        this.lodgedY = mop.getBlockPos().getY();
        this.lodgedZ = mop.getBlockPos().getZ();
        this.lodgedBlock = this.world.getBlockState(new net.minecraft.util.math.BlockPos(this.lodgedX, this.lodgedY, this.lodgedZ)).getBlock();
        this.lodgedBlockData = 0; // metadata handled via IBlockState in 1.8.9

        // Step back to the exact surface.
        this.motionX = (double) ((float) (mop.hitVec.xCoord - this.posX));
        this.motionY = (double) ((float) (mop.hitVec.yCoord - this.posY));
        this.motionZ = (double) ((float) (mop.hitVec.zCoord - this.posZ));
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

        // Block collision callback.
        if (this.world.getBlockState(new net.minecraft.util.math.BlockPos(this.lodgedX, this.lodgedY, this.lodgedZ)).getMaterial() != Material.AIR) {
            net.minecraft.util.math.BlockPos lodgePos = new net.minecraft.util.math.BlockPos(this.lodgedX, this.lodgedY, this.lodgedZ);
            this.lodgedBlock.onEntityCollidedWithBlock(
                    this.world, lodgePos, this.world.getBlockState(lodgePos), this);
        }

        // PLACE_BLOCK: place a glass block at the impact surface on immediate lodge.
        if (definition != null
                && definition.onHitEffect() == ProjectileDefinition.ProjectileEffect.PLACE_BLOCK
                && !this.world.isRemote) {
            int bx = this.lodgedX, by = this.lodgedY, bz = this.lodgedZ;
            EnumFacing hitFace = mop.sideHit;
            switch (hitFace) {
                case DOWN: by--; break;
                case UP: by++; break;
                case NORTH: bz--; break;
                case SOUTH: bz++; break;
                case WEST: bx--; break;
                case EAST: bx++; break;
                default: break;
            }
            if (this.world.isAirBlock(new net.minecraft.util.math.BlockPos(bx, by, bz))) {
                this.world.setBlockState(new net.minecraft.util.math.BlockPos(bx, by, bz), Blocks.GLASS.getDefaultState());
            }
            this.setDead();
        }
    }

    // -------------------------------------------------------------------------
    // Effect dispatch
    // -------------------------------------------------------------------------

    /**
     * Applies the definition's special effect when the arrow hits an entity.
     * Called after normal arrow damage has been dealt.
     *
     * Effects that destroy or replace the target are intentionally deferred
     * until after Minecraft's own damage processing finishes.
     */
    private void applyEntityHitEffect(RayTraceResult mop) {
        if (definition == null) return;

        switch (definition.onHitEffect()) {
            case NONE:
                // Standard arrow — no extra effect.
                break;

            case EXPLOSION:
            case CUSTOM_EXPLOSION:
                if (!this.world.isRemote) {
                    this.world.createExplosion(
                            this, this.posX, this.posY, this.posZ,
                            definition.effectSize(), true);
                }
                break;

            case FIRE:
                // Set the hit entity on fire for effectSize seconds.
                mop.entityHit.setFire((int) definition.effectSize());
                break;

            case PLACE_BLOCK:
                // Block placement is handled in handleBlockHit; nothing extra on entity hit.
                break;

            case TELEPORT:
                // The "teleport" effect in the original was to destroy the target.
                if (!this.world.isRemote) {
                    mop.entityHit.setDead();
                }
                break;

            case DESTROY_AND_REPLACE:
                // Destroy the entity and spawn a Silverfish in its place
                // (matching EntityForbiddenArrow's behaviour).
                if (!this.world.isRemote) {
                    double tx = mop.entityHit.posX;
                    double ty = mop.entityHit.posY;
                    double tz = mop.entityHit.posZ;
                    float  tr = mop.entityHit.rotationYaw;
                    mop.entityHit.setDead();
                    net.minecraft.entity.monster.EntitySilverfish silverfish =
                            new net.minecraft.entity.monster.EntitySilverfish(this.world);
                    silverfish.setLocationAndAngles(tx, ty, tz, tr, 0.0F);
                    this.world.spawnEntity(silverfish);
                }
                break;

            case SUMMON_ENTITY:
                // Kill the target and spawn the entity named in summonEntityId.
                // The entity class is looked up via EntityList so we stay
                // data-driven without hard-coding class references here.
                if (!this.world.isRemote) {
                    double sx = (mop.entityHit != null) ? mop.entityHit.posX : this.posX;
                    double sy = (mop.entityHit != null) ? mop.entityHit.posY : this.posY;
                    double sz = (mop.entityHit != null) ? mop.entityHit.posZ : this.posZ;
                    if (mop.entityHit != null) mop.entityHit.setDead();
                    spawnDefinedEntity(sx, sy, sz);
                }
                break;

            default:
                break;
        }
    }

    /**
     * Called each tick that the arrow is lodged in a block.
     * Handles delayed effects (e.g. EXPLOSION arrows detonate after 1 tick in-ground,
     * matching EntityBongikaArrow's ticksInGround >= 1 check).
     */
    private void applyInGroundEffect() {
        if (definition == null) {
            // No definition: decay after 1200 ticks (60 s) like vanilla arrows.
            if (this.ticksInGround >= 1200) {
                this.setDead();
            }
            return;
        }

        switch (definition.onHitEffect()) {
            case EXPLOSION:
            case CUSTOM_EXPLOSION:
                // Detonate on the first tick in-ground — matches EntityBongikaArrow.
                if (this.ticksInGround >= 1) {
                    if (!this.world.isRemote) {
                        this.world.createExplosion(
                                this, this.posX, this.posY, this.posZ,
                                definition.effectSize(), true);
                    }
                    this.setDead();
                }
                break;

            case FIRE:
                // Place a fire block at the arrow's location while it is in-ground,
                // then decay after 10 ticks — matches EntityFirerarArrow.
                if (!this.world.isRemote) {
                    int fx = MathHelper.floor(this.posX);
                    int fy = MathHelper.floor(this.posY);
                    int fz = MathHelper.floor(this.posZ);
                    if (this.world.getBlockState(new net.minecraft.util.math.BlockPos(fx, fy, fz)).getBlock() != Blocks.FIRE) {
                        this.world.setBlockState(new net.minecraft.util.math.BlockPos(fx, fy, fz), Blocks.FIRE.getDefaultState());
                    }
                }
                if (this.ticksInGround >= 10) {
                    this.setDead();
                }
                break;

            case PLACE_BLOCK:
                // Glass already placed in handleBlockHit; just clean up after a short delay.
                if (this.ticksInGround >= 10) {
                    this.setDead();
                }
                break;

            case DESTROY_AND_REPLACE:
            case SUMMON_ENTITY:
                // Nothing to do in-ground for these (effects fired on entity hit).
                if (this.ticksInGround >= 10) {
                    this.setDead();
                }
                break;

            case NONE:
            case TELEPORT:
            default:
                // Vanilla arrow decay: remove after 60 s (1200 ticks).
                if (this.ticksInGround >= 1200) {
                    this.setDead();
                }
                break;
        }
    }

    /**
     * Spawns the entity named by {@code definition.summonEntityId()} at the
     * given world coordinates.  The entity name is matched against Minecraft's
     * EntityList (supports both short names like "Zombie" and modded names).
     * Falls back to spawning a Silverfish if the entity cannot be resolved
     * (matches legacy ForbiddenArrow behaviour and avoids silent failures).
     */
    private void spawnDefinedEntity(double x, double y, double z) {
        String entityId = (definition != null) ? definition.summonEntityId() : null;
        Entity spawned = null;

        if (entityId != null && !entityId.isEmpty()) {
            // Parse the entity id into a ResourceLocation for the 1.11+ entity registry.
            // Supports both "namespace:name" and plain "name" (defaults to "minecraft:").
            net.minecraft.util.ResourceLocation entityRL;
            if (entityId.contains(":")) {
                String[] parts = entityId.split(":");
                entityRL = new net.minecraft.util.ResourceLocation(parts[0], parts[1]);
            } else {
                entityRL = new net.minecraft.util.ResourceLocation(entityId);
            }
            try {
                spawned = net.minecraft.entity.EntityList.createEntityByIDFromName(
                        entityRL, this.world);
            } catch (Exception ignored) {
                // createEntityByIDFromName may throw on unknown names.
            }
        }

        if (spawned == null) {
            // Fallback: Silverfish (consistent with EntityForbiddenArrow legacy behaviour).
            spawned = new net.minecraft.entity.monster.EntitySilverfish(this.world);
        }

        spawned.setLocationAndAngles(x, y, z, this.rotationYaw, 0.0F);
        this.world.spawnEntity(spawned);
        this.world.spawnParticle(net.minecraft.util.EnumParticleTypes.SMOKE_NORMAL, x, y + 0.5D, z, 0.0D, 0.0D, 0.0D);
    }

    // -------------------------------------------------------------------------
    // Player pick-up
    // -------------------------------------------------------------------------

    @Override
    public void onCollideWithPlayer(EntityPlayer player) {
        if (!this.world.isRemote && this.inGround && this.arrowShake <= 0) {
            boolean canPickUp =
                    this.canBePickedUp == 1
                            || (this.canBePickedUp == 2 && player.capabilities.isCreativeMode);

            if (this.canBePickedUp == 1
                    && !player.inventory.addItemStackToInventory(
                            new ItemStack(Items.ARROW, 1))) {
                canPickUp = false;
            }

            if (canPickUp) {
                this.playSound(net.minecraft.init.SoundEvents.ENTITY_ITEM_PICKUP, 0.2F,
                        ((this.rand.nextFloat() - this.rand.nextFloat()) * 0.7F + 1.0F) * 2.0F);
                player.onItemPickup(this, 1);
                this.setDead();
            }
        }
    }

    // -------------------------------------------------------------------------
    // NBT persistence
    // -------------------------------------------------------------------------

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        tag.setShort("xTile",   (short) this.lodgedX);
        tag.setShort("yTile",   (short) this.lodgedY);
        tag.setShort("zTile",   (short) this.lodgedZ);
        tag.setShort("life",    (short) this.ticksInGround);
        tag.setByte("inTile",   (byte) Block.getIdFromBlock(this.lodgedBlock));
        tag.setByte("inData",   (byte) this.lodgedBlockData);
        tag.setByte("shake",    (byte) this.arrowShake);
        tag.setByte("inGround", (byte) (this.inGround ? 1 : 0));
        tag.setByte("pickup",   (byte) this.canBePickedUp);
        tag.setDouble("damage", this.damage);

        // Persist the definition ID so the entity can be restored correctly.
        if (this.definition != null) {
            tag.setString("definitionId", this.definition.id());
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        this.lodgedX         = tag.getShort("xTile");
        this.lodgedY         = tag.getShort("yTile");
        this.lodgedZ         = tag.getShort("zTile");
        this.ticksInGround   = tag.getShort("life");
        this.lodgedBlock     = Block.getBlockById(tag.getByte("inTile") & 255);
        this.lodgedBlockData = tag.getByte("inData") & 255;
        this.arrowShake      = tag.getByte("shake") & 255;
        this.inGround        = tag.getByte("inGround") == 1;

        if (tag.hasKey("damage", 99)) {
            this.damage = tag.getDouble("damage");
        }
        if (tag.hasKey("pickup", 99)) {
            this.canBePickedUp = tag.getByte("pickup");
        } else if (tag.hasKey("player", 99)) {
            this.canBePickedUp = tag.getBoolean("player") ? 1 : 0;
        }

        // Restore definition from the stored ID by scanning ProjectileDefinitions.ALL.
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

    // getShadowSize removed in 1.8.9 — shadows handled by renderer

    // -------------------------------------------------------------------------
    // Critical-hit flag (packed into dataWatcher slot 16, bit 0)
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
    // Damage / knockback accessors (used by ParameterizedStaff enchantment code)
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
