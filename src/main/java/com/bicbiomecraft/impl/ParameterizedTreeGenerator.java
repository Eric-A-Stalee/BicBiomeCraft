package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IWorld;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.AbstractTreeFeature;
import net.minecraft.world.gen.feature.NoFeatureConfig;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * One tree generator for all 24 tree variants (6 colors x 4 shapes).
 * Migrated to 1.13.2: extends AbstractTreeFeature<NoFeatureConfig>.
 * setBlockAndNotifyAdequately -> setBlockState(IWorld, BlockPos, IBlockState).
 */
public class ParameterizedTreeGenerator extends AbstractTreeFeature<NoFeatureConfig> {

    private final TreeDefinition definition;

    public ParameterizedTreeGenerator(TreeDefinition definition) {
        super(false);
        this.definition = definition;
    }

    @Override
    protected boolean place(Set<BlockPos> changedBlocks, IWorld world, Random rand, BlockPos pos) {
        return generateTree(world, rand, pos);
    }

    /** Legacy entry point for direct generation (from ParameterizedBiome.decorate). */
    public boolean generateTree(IWorld world, Random rand, BlockPos pos) {
        Block log  = ModBlocks.get(definition.logBlockId());
        Block leaf = ModBlocks.get(definition.leafBlockId());

        if (log == null || leaf == null) {
            return false;
        }

        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();

        switch (definition.shape()) {
            case HUGE:
                return new HugeTreeDelegate(definition, log, leaf).generate(world, rand, pos);
            case PILLAR:
                return generatePillarTree(world, rand, x, y, z, log, leaf);
            case TRIANGLE:
                return generateTriangleTree(world, rand, x, y, z, log, leaf);
            case SHRUB:
                return generateShrub(world, rand, x, y, z, log, leaf);
            case ACACIA:
                return generateAcaciaTree(world, rand, x, y, z, log, leaf);
            case SPRUCE:
                return generateSpruceTree(world, rand, x, y, z, log, leaf);
            case NORMAL:
            default:
                return generateNormalTree(world, rand, x, y, z, log, leaf);
        }
    }

    // -------------------------------------------------------------------------
    // Normal tree
    // -------------------------------------------------------------------------

    private boolean generateNormalTree(IWorld world, Random rand, int x, int y, int z,
                                       Block log, Block leaf) {
        int height = definition.minHeight() + rand.nextInt(3);

        if (y < 1 || y + height + 1 > 256) {
            return false;
        }

        for (int iy = y; iy <= y + 1 + height; iy++) {
            byte radius = 1;
            if (iy == y)                       radius = 0;
            if (iy >= y + 1 + height - 2)      radius = 2;
            for (int ix = x - radius; ix <= x + radius; ix++) {
                for (int iz = z - radius; iz <= z + radius; iz++) {
                    if (iy < 0 || iy >= 256) {
                        return false;
                    }
                    if (!isReplaceableBlock(world, new BlockPos(ix, iy, iz))) {
                        return false;
                    }
                }
            }
        }

        BlockPos soilPos = new BlockPos(x, y - 1, z);
        Block soil = world.getBlockState(soilPos).getBlock();
        if (!isSoilBlock(world, soilPos) || y >= 256 - height - 1) {
            return false;
        }

        soil.onPlantGrow(world.getBlockState(soilPos), world, soilPos, new BlockPos(x, y, z));

        int leafLayers = 3;
        int leafBias   = 0;
        for (int ly = y + height - leafLayers; ly <= y + height; ly++) {
            int yOff   = ly - (y + height);
            int radius = leafBias + 1 - yOff / 2;
            for (int lx = x - radius; lx <= x + radius; lx++) {
                int dx = lx - x;
                for (int lz = z - radius; lz <= z + radius; lz++) {
                    int dz = lz - z;
                    if (Math.abs(dx) != radius || Math.abs(dz) != radius
                            || rand.nextInt(2) != 0 && yOff != 0) {
                        BlockPos leafPos = new BlockPos(lx, ly, lz);
                        IBlockState existing = world.getBlockState(leafPos);
                        if (existing.getBlock().isAir(existing, world, leafPos) || existing.getBlock().isLeaves(existing, world, leafPos)) {
                            this.setBlockState(world, leafPos, leaf.getDefaultState());
                        }
                    }
                }
            }
        }

        for (int i = 0; i < height; i++) {
            BlockPos trunkPos = new BlockPos(x, y + i, z);
            IBlockState existing = world.getBlockState(trunkPos);
            if (existing.getBlock().isAir(existing, world, trunkPos) || existing.getBlock().isLeaves(existing, world, trunkPos)) {
                this.setBlockState(world, trunkPos, log.getDefaultState());

                if (definition.hasVines() && i > 0) {
                    placeVineOnTrunk(world, rand, x, y + i, z);
                }
            }
        }

        if (definition.hasVines()) {
            placeLeafVines(world, rand, x, y, z, height);
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // Pillar tree
    // -------------------------------------------------------------------------

    private boolean generatePillarTree(IWorld world, Random rand, int x, int y, int z,
                                       Block log, Block leaf) {
        int height = definition.minHeight() + rand.nextInt(
                Math.max(1, definition.maxHeight() - definition.minHeight() + 1));

        if (y < 1 || y + height > 255) return false;

        int baseY = y - 1;
        while (baseY >= 1
                && world.getBlockState(new BlockPos(x, baseY, z)).getMaterial()
                    == net.minecraft.block.material.Material.WATER) {
            baseY--;
        }
        if (baseY < 1) return false;

        for (int ty = baseY + 1; ty < y + height; ty++) {
            this.setBlockState(world, new BlockPos(x, ty, z), log.getDefaultState());
        }

        int top = y + height;
        setLeafIfClear(world, new BlockPos(x,     top,     z),     leaf);
        setLeafIfClear(world, new BlockPos(x + 1, top,     z),     leaf);
        setLeafIfClear(world, new BlockPos(x - 1, top,     z),     leaf);
        setLeafIfClear(world, new BlockPos(x,     top,     z + 1), leaf);
        setLeafIfClear(world, new BlockPos(x,     top,     z - 1), leaf);
        setLeafIfClear(world, new BlockPos(x,     top + 1, z),     leaf);

        return true;
    }

    // -------------------------------------------------------------------------
    // Triangle tree
    // -------------------------------------------------------------------------

    private boolean generateTriangleTree(IWorld world, Random rand, int x, int y, int z,
                                         Block log, Block leaf) {
        int height = definition.minHeight() + rand.nextInt(
                Math.max(1, definition.maxHeight() - definition.minHeight() + 1));

        if (y < 1 || y + height > 255) return false;
        if (!isSoilBlock(world, new BlockPos(x, y - 1, z))) return false;

        for (int i = 0; i < height; i++) {
            BlockPos trunkPos = new BlockPos(x, y + i, z);
            if (isReplaceableBlock(world, trunkPos)) {
                this.setBlockState(world, trunkPos, log.getDefaultState());
            }
        }

        int maxRadius  = definition.leafRadius() + 1;
        int leafHeight = height / 2 + 1;
        int leafBase   = y + height - leafHeight;

        for (int ly = leafBase; ly <= y + height; ly++) {
            int progress = ly - leafBase;
            int radius   = maxRadius - (progress * maxRadius / leafHeight);
            if (radius < 0) radius = 0;
            for (int lx = x - radius; lx <= x + radius; lx++) {
                for (int lz = z - radius; lz <= z + radius; lz++) {
                    setLeafIfClear(world, new BlockPos(lx, ly, lz), leaf);
                }
            }
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // Shrub
    // -------------------------------------------------------------------------

    private boolean generateShrub(IWorld world, Random rand, int x, int y, int z,
                                   Block log, Block leaf) {
        BlockPos basePos = new BlockPos(x, y, z);
        if (y < 1 || !isReplaceableBlock(world, basePos)) return false;
        if (!isSoilBlock(world, new BlockPos(x, y - 1, z))) return false;

        this.setBlockState(world, basePos, log.getDefaultState());

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    setLeafIfClear(world, new BlockPos(x + dx, y + dy, z + dz), leaf);
                }
            }
        }
        return true;
    }

    // -------------------------------------------------------------------------
    // Acacia tree (flat-topped with diagonal trunk)
    // Reference: WorldGenSavannaTree
    // -------------------------------------------------------------------------

    private boolean generateAcaciaTree(IWorld world, Random rand, int x, int y, int z,
                                        Block log, Block leaf) {
        int height = rand.nextInt(3) + rand.nextInt(3) + 5;

        if (y < 1 || y + height + 1 > 256) return false;
        if (!isSoilBlock(world, new BlockPos(x, y - 1, z))) return false;

        // Space check
        for (int iy = y; iy <= y + 1 + height; iy++) {
            int radius = 1;
            if (iy == y) radius = 0;
            if (iy >= y + 1 + height - 2) radius = 2;
            for (int ix = x - radius; ix <= x + radius; ix++) {
                for (int iz = z - radius; iz <= z + radius; iz++) {
                    if (iy < 0 || iy >= 256) return false;
                    if (!isReplaceableBlock(world, new BlockPos(ix, iy, iz))) return false;
                }
            }
        }

        BlockPos soilPos = new BlockPos(x, y - 1, z);
        world.getBlockState(soilPos).getBlock().onPlantGrow(
            world.getBlockState(soilPos), world, soilPos, new BlockPos(x, y, z));

        // Pick a random horizontal direction for the trunk bend
        EnumFacing bendDir = EnumFacing.Plane.HORIZONTAL.random(rand);
        int bendStart = height - rand.nextInt(4) - 1;
        int bendRemaining = 3 - rand.nextInt(3);
        int trunkX = x;
        int trunkZ = z;
        int topTrunkY = 0;

        // Build the trunk, bending partway up
        for (int i = 0; i < height; i++) {
            int iy = y + i;
            if (i >= bendStart && bendRemaining > 0) {
                trunkX += bendDir.getFrontOffsetX();
                trunkZ += bendDir.getFrontOffsetZ();
                bendRemaining--;
            }
            BlockPos trunkPos = new BlockPos(trunkX, iy, trunkZ);
            IBlockState existing = world.getBlockState(trunkPos);
            if (existing.getBlock().isAir(existing, world, trunkPos)
                    || existing.getBlock().isLeaves(existing, world, trunkPos)) {
                this.setBlockState(world, trunkPos, log.getDefaultState());
                topTrunkY = iy;
            }
        }

        // Flat leaf canopy at the top: radius 3 disc then radius 1 disc above
        BlockPos canopyCenter = new BlockPos(trunkX, topTrunkY, trunkZ);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) != 3 || Math.abs(dz) != 3) {
                    setLeafIfClear(world, canopyCenter.add(dx, 0, dz), leaf);
                }
            }
        }
        BlockPos above = canopyCenter.up();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setLeafIfClear(world, above.add(dx, 0, dz), leaf);
            }
        }
        setLeafIfClear(world, above.east(2), leaf);
        setLeafIfClear(world, above.west(2), leaf);
        setLeafIfClear(world, above.south(2), leaf);
        setLeafIfClear(world, above.north(2), leaf);

        // Optional secondary branch in a different direction
        EnumFacing secondDir = EnumFacing.Plane.HORIZONTAL.random(rand);
        if (secondDir != bendDir) {
            int secondStart = bendStart - rand.nextInt(2) - 1;
            int secondLen = 1 + rand.nextInt(3);
            int sX = x;
            int sZ = z;
            int sTopY = 0;

            for (int i = secondStart; i < height && secondLen > 0; i++) {
                if (i >= 1) {
                    int iy = y + i;
                    sX += secondDir.getFrontOffsetX();
                    sZ += secondDir.getFrontOffsetZ();
                    BlockPos bp = new BlockPos(sX, iy, sZ);
                    IBlockState existing = world.getBlockState(bp);
                    if (existing.getBlock().isAir(existing, world, bp)
                            || existing.getBlock().isLeaves(existing, world, bp)) {
                        this.setBlockState(world, bp, log.getDefaultState());
                        sTopY = iy;
                    }
                }
                secondLen--;
            }

            if (sTopY > 0) {
                BlockPos sc = new BlockPos(sX, sTopY, sZ);
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (Math.abs(dx) != 2 || Math.abs(dz) != 2) {
                            setLeafIfClear(world, sc.add(dx, 0, dz), leaf);
                        }
                    }
                }
                BlockPos scAbove = sc.up();
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        setLeafIfClear(world, scAbove.add(dx, 0, dz), leaf);
                    }
                }
            }
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // Spruce tree (layered conical, like a Christmas tree)
    // Reference: WorldGenTaiga2
    // -------------------------------------------------------------------------

    private boolean generateSpruceTree(IWorld world, Random rand, int x, int y, int z,
                                        Block log, Block leaf) {
        int height = rand.nextInt(4) + 6;
        int bareTrunk = 1 + rand.nextInt(2);
        int leafLayers = height - bareTrunk;
        int maxLeafRadius = 2 + rand.nextInt(2);

        if (y < 1 || y + height + 1 > world.getHeight()) return false;
        if (!isSoilBlock(world, new BlockPos(x, y - 1, z))) return false;

        // Space check
        for (int iy = y; iy <= y + 1 + height; iy++) {
            int radius = (iy - y < bareTrunk) ? 0 : maxLeafRadius;
            for (int ix = x - radius; ix <= x + radius; ix++) {
                for (int iz = z - radius; iz <= z + radius; iz++) {
                    if (iy < 0 || iy >= world.getHeight()) return false;
                    IBlockState st = world.getBlockState(new BlockPos(ix, iy, iz));
                    if (!st.getBlock().isAir(st, world, new BlockPos(ix, iy, iz))
                            && !st.getBlock().isLeaves(st, world, new BlockPos(ix, iy, iz))) {
                        return false;
                    }
                }
            }
        }

        BlockPos soilPos = new BlockPos(x, y - 1, z);
        world.getBlockState(soilPos).getBlock().onPlantGrow(
            world.getBlockState(soilPos), world, soilPos, new BlockPos(x, y, z));

        // Leaf layers: conical shape narrowing upward
        int currentRadius = rand.nextInt(2);
        int nextShrink = 1;
        int shrinkCounter = 0;

        for (int layer = 0; layer <= leafLayers; layer++) {
            int iy = y + height - layer;
            for (int ix = x - currentRadius; ix <= x + currentRadius; ix++) {
                int dx = ix - x;
                for (int iz = z - currentRadius; iz <= z + currentRadius; iz++) {
                    int dz = iz - z;
                    if (Math.abs(dx) != currentRadius || Math.abs(dz) != currentRadius || currentRadius <= 0) {
                        BlockPos leafPos = new BlockPos(ix, iy, iz);
                        IBlockState existing = world.getBlockState(leafPos);
                        if (existing.getBlock().canBeReplacedByLeaves(existing, world, leafPos)) {
                            this.setBlockState(world, leafPos, leaf.getDefaultState());
                        }
                    }
                }
            }

            if (currentRadius >= nextShrink) {
                currentRadius = shrinkCounter;
                shrinkCounter = 1;
                nextShrink++;
                if (nextShrink > maxLeafRadius) {
                    nextShrink = maxLeafRadius;
                }
            } else {
                currentRadius++;
            }
        }

        // Trunk
        int trunkTop = rand.nextInt(3);
        for (int i = 0; i < height - trunkTop; i++) {
            BlockPos trunkPos = new BlockPos(x, y + i, z);
            IBlockState existing = world.getBlockState(trunkPos);
            if (existing.getBlock().isAir(existing, world, trunkPos)
                    || existing.getBlock().isLeaves(existing, world, trunkPos)) {
                this.setBlockState(world, trunkPos, log.getDefaultState());
            }
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // Vine helpers
    // -------------------------------------------------------------------------

    private void placeVineOnTrunk(IWorld world, Random rand, int x, int y, int z) {
        if (rand.nextInt(3) > 0 && world.isAirBlock(new BlockPos(x - 1, y, z)))
            this.setBlockState(world, new BlockPos(x - 1, y, z), Blocks.VINE.getDefaultState().with(net.minecraft.block.BlockVine.EAST, true));
        if (rand.nextInt(3) > 0 && world.isAirBlock(new BlockPos(x + 1, y, z)))
            this.setBlockState(world, new BlockPos(x + 1, y, z), Blocks.VINE.getDefaultState().with(net.minecraft.block.BlockVine.WEST, true));
        if (rand.nextInt(3) > 0 && world.isAirBlock(new BlockPos(x, y, z - 1)))
            this.setBlockState(world, new BlockPos(x, y, z - 1), Blocks.VINE.getDefaultState().with(net.minecraft.block.BlockVine.SOUTH, true));
        if (rand.nextInt(3) > 0 && world.isAirBlock(new BlockPos(x, y, z + 1)))
            this.setBlockState(world, new BlockPos(x, y, z + 1), Blocks.VINE.getDefaultState().with(net.minecraft.block.BlockVine.NORTH, true));
    }

    private void placeLeafVines(IWorld world, Random rand, int x, int y, int z, int height) {
        for (int ly = y + height - 3; ly <= y + height; ly++) {
            int yOff   = ly - (y + height);
            int radius = 2 - yOff / 2;
            for (int lx = x - radius; lx <= x + radius; lx++) {
                for (int lz = z - radius; lz <= z + radius; lz++) {
                    BlockPos pos = new BlockPos(lx, ly, lz);
                    if (world.getBlockState(pos).getBlock().isLeaves(world.getBlockState(pos), world, pos)) {
                        BlockPos west = pos.west();
                        BlockPos east = pos.east();
                        BlockPos north = pos.north();
                        BlockPos south = pos.south();
                        if (rand.nextInt(4) == 0 && world.getBlockState(west).getBlock().isAir(world.getBlockState(west), world, west))
                            growVines(world, lx - 1, ly, lz, 8);
                        if (rand.nextInt(4) == 0 && world.getBlockState(east).getBlock().isAir(world.getBlockState(east), world, east))
                            growVines(world, lx + 1, ly, lz, 2);
                        if (rand.nextInt(4) == 0 && world.getBlockState(north).getBlock().isAir(world.getBlockState(north), world, north))
                            growVines(world, lx, ly, lz - 1, 1);
                        if (rand.nextInt(4) == 0 && world.getBlockState(south).getBlock().isAir(world.getBlockState(south), world, south))
                            growVines(world, lx, ly, lz + 1, 4);
                    }
                }
            }
        }
    }

    private void growVines(IWorld world, int x, int y, int z, int meta) {
        this.setBlockState(world, new BlockPos(x, y, z), Blocks.VINE.getStateFromMeta(meta));
        int remaining = 4;
        while (true) {
            y--;
            BlockPos pos = new BlockPos(x, y, z);
            if (!world.getBlockState(pos).getBlock().isAir(world.getBlockState(pos), world, pos) || remaining <= 0) return;
            this.setBlockState(world, pos, Blocks.VINE.getStateFromMeta(meta));
            remaining--;
        }
    }

    // -------------------------------------------------------------------------
    // Utility
    // -------------------------------------------------------------------------

    private boolean isReplaceableBlock(IWorld world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        return block.isAir(state, world, pos) || block.isLeaves(state, world, pos)
                || block.isReplaceable(world, pos)
                || block == Blocks.GLASS || block == Blocks.ICE
                || block == Blocks.PACKED_ICE;
    }

    private static boolean isSoilBlock(IWorld world, BlockPos pos) {
        Block soil = world.getBlockState(pos).getBlock();
        if (soil == Blocks.GRASS_BLOCK || soil == Blocks.DIRT
                || soil == Blocks.NETHERRACK || soil == Blocks.SOUL_SAND
                || soil == Blocks.MYCELIUM
                || soil == Blocks.QUARTZ_BLOCK
                || soil == Blocks.GLASS) {
            return true;
        }
        if (soil == Blocks.SAND || soil == Blocks.SANDSTONE) {
            return true;
        }
        return soil.canSustainPlant(world.getBlockState(pos), world, pos,
                EnumFacing.UP,
                (net.minecraftforge.common.IPlantable) Blocks.OAK_SAPLING);
    }

    private void setLeafIfClear(IWorld world, BlockPos pos, Block leaf) {
        IBlockState existing = world.getBlockState(pos);
        if (existing.getBlock().isAir(existing, world, pos) || existing.getBlock().isLeaves(existing, world, pos)) {
            this.setBlockState(world, pos, leaf.getDefaultState());
        }
    }

    // -------------------------------------------------------------------------
    // HUGE tree delegate
    // -------------------------------------------------------------------------

    /**
     * Huge tree generator - standalone implementation replacing WorldGenHugeTrees
     * which was removed in 1.13.2. Generates 2x2 trunk trees with branching canopy.
     */
    private static final class HugeTreeDelegate {

        private final TreeDefinition definition;
        private final Block log;
        private final Block leaf;
        private final int baseHeight;

        HugeTreeDelegate(TreeDefinition definition, Block log, Block leaf) {
            this.definition = definition;
            this.log  = log;
            this.leaf = leaf;
            this.baseHeight = definition.minHeight();
        }

        private void setBlockState(IWorld world, BlockPos pos, IBlockState state) {
            world.setBlockState(pos, state, 2);
        }

        public boolean generate(IWorld world, Random rand, BlockPos pos) {
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();

            int height = rand.nextInt(3) + this.baseHeight;

            int[][] footprint = {{x, z}, {x + 1, z}, {x, z + 1}, {x + 1, z + 1}};

            // Verify all 4 footprint positions have valid soil before modifying anything
            for (int i = 0; i < 4; i++) {
                BlockPos soilPos = new BlockPos(footprint[i][0], y - 1, footprint[i][1]);
                Block b = world.getBlockState(soilPos).getBlock();
                if (b != Blocks.GRASS_BLOCK && b != Blocks.DIRT && !isSoilBlock(world, soilPos)) {
                    return false;
                }
            }

            // Convert non-standard soil to dirt, saving originals for restore on failure
            Block[] origSoil = new Block[4];
            for (int i = 0; i < 4; i++) {
                BlockPos soilPos = new BlockPos(footprint[i][0], y - 1, footprint[i][1]);
                Block b = world.getBlockState(soilPos).getBlock();
                if (b != Blocks.GRASS_BLOCK && b != Blocks.DIRT) {
                    origSoil[i] = b;
                    world.setBlockState(soilPos, Blocks.DIRT.getDefaultState(), 0);
                }
            }

            if (!ensureGrowable(world, pos, height)) {
                for (int i = 0; i < 4; i++) {
                    if (origSoil[i] != null) {
                        BlockPos soilPos = new BlockPos(footprint[i][0], y - 1, footprint[i][1]);
                        world.setBlockState(soilPos, origSoil[i].getDefaultState(), 0);
                    }
                }
                return false;
            }

            // Top canopy cluster
            {
                int canopyRadius = 2;
                int canopyTop = y + height;
                for (int ci = canopyTop - 2; ci <= canopyTop; ci++) {
                    int yOff = ci - canopyTop;
                    this.func_175928_a(world, new BlockPos(x, ci, z), canopyRadius + 1 - yOff, rand);
                }
            }

            // Branching layer
            for (int ly = y + height - 2 - rand.nextInt(4); ly > y + height / 2; ly -= 2 + rand.nextInt(4)) {
                float angle = rand.nextFloat() * (float) Math.PI * 2.0F;
                int bx = x + (int) (1.5F + MathHelper.cos(angle) * 4.0F);
                int bz = z + (int) (1.5F + MathHelper.sin(angle) * 4.0F);
                int bl;

                for (bl = 0; bl < 5; bl++) {
                    bx = x + (int) (1.5F + MathHelper.cos(angle) * bl);
                    bz = z + (int) (1.5F + MathHelper.sin(angle) * bl);
                    this.setBlockState(world, new BlockPos(bx, ly - 3 + bl / 2, bz), log.getDefaultState());
                }

                int leafRadius = 1 + rand.nextInt(2);
                int topY = ly;
                for (int ly2 = ly - leafRadius; ly2 <= topY; ly2++) {
                    int yOff = ly2 - topY;
                    this.func_175925_a(world, new BlockPos(bx, ly2, bz), 1 - yOff, rand);
                }
            }

            // 2x2 trunk with vines
            for (int i = 0; i < height; i++) {
                placeHugeTrunkBlock(world, rand, x,     y + i, z);
                placeHugeTrunkBlock(world, rand, x + 1, y + i, z);
                placeHugeTrunkBlock(world, rand, x,     y + i, z + 1);
                placeHugeTrunkBlock(world, rand, x + 1, y + i, z + 1);
            }

            return true;
        }

        private boolean ensureGrowable(IWorld world, BlockPos pos, int height) {
            int x = pos.getX(), y = pos.getY(), z = pos.getZ();
            for (int iy = y; iy <= y + 1 + height; iy++) {
                int radius = (iy == y) ? 1 : 2;
                for (int ix = x - radius; ix <= x + radius + 1; ix++) {
                    for (int iz = z - radius; iz <= z + radius + 1; iz++) {
                        if (iy < 0 || iy >= 256) return false;
                        IBlockState st = world.getBlockState(new BlockPos(ix, iy, iz));
                        if (!st.getBlock().isAir(st, world, new BlockPos(ix, iy, iz))
                                && !st.getBlock().isLeaves(st, world, new BlockPos(ix, iy, iz))) {
                            return false;
                        }
                    }
                }
            }
            return true;
        }

        private void placeHugeTrunkBlock(IWorld world, Random rand, int x, int y, int z) {
            BlockPos pos = new BlockPos(x, y, z);
            IBlockState existing = world.getBlockState(pos);
            if (!existing.getBlock().isAir(existing, world, pos) && !existing.getBlock().isLeaves(existing, world, pos)) return;

            this.setBlockState(world, pos, log.getDefaultState());

            if (y > 0) {
                BlockPos west = new BlockPos(x - 1, y, z);
                BlockPos east = new BlockPos(x + 2, y, z);
                BlockPos north = new BlockPos(x, y, z - 1);
                BlockPos south = new BlockPos(x, y, z + 2);
                if (rand.nextInt(3) > 0 && world.isAirBlock(west))
                    this.setBlockState(world, west, Blocks.VINE.getDefaultState().with(net.minecraft.block.BlockVine.EAST, true));
                if (rand.nextInt(3) > 0 && world.isAirBlock(east))
                    this.setBlockState(world, east, Blocks.VINE.getDefaultState().with(net.minecraft.block.BlockVine.WEST, true));
                if (rand.nextInt(3) > 0 && world.isAirBlock(north))
                    this.setBlockState(world, north, Blocks.VINE.getDefaultState().with(net.minecraft.block.BlockVine.SOUTH, true));
                if (rand.nextInt(3) > 0 && world.isAirBlock(south))
                    this.setBlockState(world, south, Blocks.VINE.getDefaultState().with(net.minecraft.block.BlockVine.NORTH, true));
            }
        }

        
        protected void func_175925_a(IWorld world, BlockPos pos, int radius, Random rand) {
            int r = radius * radius;
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();
            for (int lx = x - radius; lx <= x + radius + 1; lx++) {
                for (int lz = z - radius; lz <= z + radius + 1; lz++) {
                    int dx = lx - x;
                    int dz = lz - z;
                    int d1 = dx - 1;
                    int d2 = dz - 1;
                    if (dx * dx + dz * dz <= r || d1 * d1 + d2 * d2 <= r
                            || dx * dx + d2 * d2 <= r || d1 * d1 + dz * dz <= r) {
                        BlockPos leafPos = new BlockPos(lx, y, lz);
                        IBlockState existing = world.getBlockState(leafPos);
                        if (existing.getBlock().isAir(existing, world, leafPos) || existing.getBlock().isLeaves(existing, world, leafPos)) {
                            this.setBlockState(world, leafPos, leaf.getDefaultState());
                        }
                    }
                }
            }
        }

        
        protected void func_175928_a(IWorld world, BlockPos pos, int radius, Random rand) {
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();
            for (int lx = x - radius; lx <= x + radius; lx++) {
                for (int lz = z - radius; lz <= z + radius; lz++) {
                    int dx = lx - x;
                    int dz = lz - z;
                    if (dx * dx + dz * dz <= radius * radius + radius) {
                        BlockPos leafPos = new BlockPos(lx, y, lz);
                        IBlockState existing = world.getBlockState(leafPos);
                        if (existing.getBlock().isAir(existing, world, leafPos) || existing.getBlock().isLeaves(existing, world, leafPos)) {
                            this.setBlockState(world, leafPos, leaf.getDefaultState());
                        }
                    }
                }
            }
        }
    }
}
