package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraft.world.gen.feature.WorldGenHugeTrees;

import java.util.Random;

/**
 * One tree generator for all 24 tree variants (6 colors × 4 shapes).
 * Consolidated from: WorldGenTungTree, WorldGenTNetherTree, WorldGenTGlassTree,
 *   WorldGenTPurpleTree, WorldGenTWhiteTree, WorldGenTYellowTree,
 *   WorldGenTTungHugeTrees, WorldGenTNetherHugeTrees, WorldGenTWhiteHugeTrees,
 *   WorldGenTYellowHugeTrees, and all Pillar/Triangle/Shrub variants (30+ classes).
 *
 * Reference: PoisenFox-1.7.10 WorldGenTungTree / WorldGenTYellowHugeTrees
 */
public class ParameterizedTreeGenerator extends WorldGenAbstractTree {

    private final TreeDefinition definition;

    public ParameterizedTreeGenerator(TreeDefinition definition) {
        super(false);
        this.definition = definition;
    }

    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) {
        Block log  = ModBlocks.get(definition.logBlockId());
        Block leaf = ModBlocks.get(definition.leafBlockId());

        if (log == null || leaf == null) {
            return false;
        }

        switch (definition.shape()) {
            case HUGE:
                return new HugeTreeDelegate(definition, log, leaf).generate(world, rand, x, y, z);
            case PILLAR:
                return generatePillarTree(world, rand, x, y, z, log, leaf);
            case TRIANGLE:
                return generateTriangleTree(world, rand, x, y, z, log, leaf);
            case SHRUB:
                return generateShrub(world, rand, x, y, z, log, leaf);
            case NORMAL:
            default:
                return generateNormalTree(world, rand, x, y, z, log, leaf);
        }
    }

    // -------------------------------------------------------------------------
    // Normal tree — matches PoisenFox WorldGenTungTree / WorldGenTWhiteTree logic
    // -------------------------------------------------------------------------

    private boolean generateNormalTree(World world, Random rand, int x, int y, int z,
                                       Block log, Block leaf) {
        // Height: minHeight + rand(3), matching reference nextInt(3) + minTreeHeight
        int height = definition.minHeight() + rand.nextInt(3);

        if (y < 1 || y + height + 1 > 256) {
            return false;
        }

        // Space check — radius 0 at base, 1 through trunk, 2 near crown (reference pattern)
        for (int iy = y; iy <= y + 1 + height; iy++) {
            byte radius = 1;
            if (iy == y)                       radius = 0;
            if (iy >= y + 1 + height - 2)      radius = 2;
            for (int ix = x - radius; ix <= x + radius; ix++) {
                for (int iz = z - radius; iz <= z + radius; iz++) {
                    if (iy < 0 || iy >= 256) {
                        return false;
                    }
                    if (!isReplaceable(world, ix, iy, iz)) {
                        return false;
                    }
                }
            }
        }

        // Soil check at base
        Block soil = world.getBlock(x, y - 1, z);
        if (!isSoilBlock(world, x, y - 1, z) || y >= 256 - height - 1) {
            return false;
        }

        soil.onPlantGrow(world, x, y - 1, z, x, y, z);

        // Leaf canopy — reference uses b0=3, b1=0, layers from (y + height - 3) to (y + height)
        int leafLayers = 3; // b0
        int leafBias   = 0; // b1
        for (int ly = y + height - leafLayers; ly <= y + height; ly++) {
            int yOff   = ly - (y + height);           // 0 at top, negative below
            int radius = leafBias + 1 - yOff / 2;
            for (int lx = x - radius; lx <= x + radius; lx++) {
                int dx = lx - x;
                for (int lz = z - radius; lz <= z + radius; lz++) {
                    int dz = lz - z;
                    // Skip sparse corners on non-top layers (reference condition)
                    if (Math.abs(dx) != radius || Math.abs(dz) != radius
                            || rand.nextInt(2) != 0 && yOff != 0) {
                        Block existing = world.getBlock(lx, ly, lz);
                        if (existing.isAir(world, lx, ly, lz) || existing.isLeaves(world, lx, ly, lz)) {
                            this.setBlockAndNotifyAdequately(world, lx, ly, lz, leaf, 0);
                        }
                    }
                }
            }
        }

        // Trunk — placed after leaves so log overwrites any leaf that lands on the trunk column
        for (int i = 0; i < height; i++) {
            Block existing = world.getBlock(x, y + i, z);
            if (existing.isAir(world, x, y + i, z) || existing.isLeaves(world, x, y + i, z)) {
                this.setBlockAndNotifyAdequately(world, x, y + i, z, log, 0);

                if (definition.hasVines() && i > 0) {
                    placeVineOnTrunk(world, rand, x, y + i, z);
                }
            }
        }

        // Leaf-edge vines (reference vinesGrow block)
        if (definition.hasVines()) {
            placeLeafVines(world, rand, x, y, z, height);
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // Pillar tree — straight trunk, minimal crown
    // -------------------------------------------------------------------------

    private boolean generatePillarTree(World world, Random rand, int x, int y, int z,
                                       Block log, Block leaf) {
        int height = definition.minHeight() + rand.nextInt(
                Math.max(1, definition.maxHeight() - definition.minHeight() + 1));

        if (y < 1 || y + height > 255) return false;

        // Pillars root downward through water to the lake/ocean floor.
        // Only scan through water — air gaps (caves, cliffs) stop the scan.
        int baseY = y - 1;
        while (baseY >= 1
                && world.getBlock(x, baseY, z).getMaterial()
                    == net.minecraft.block.material.Material.water) {
            baseY--;
        }
        if (baseY < 1) return false;

        // Build trunk from foundation up through water to full height above surface
        for (int ty = baseY + 1; ty < y + height; ty++) {
            this.setBlockAndNotifyAdequately(world, x, ty, z, log, 0);
        }

        // Small cross cap at top
        int top = y + height;
        setLeafIfClear(world, x,     top,     z,     leaf);
        setLeafIfClear(world, x + 1, top,     z,     leaf);
        setLeafIfClear(world, x - 1, top,     z,     leaf);
        setLeafIfClear(world, x,     top,     z + 1, leaf);
        setLeafIfClear(world, x,     top,     z - 1, leaf);
        setLeafIfClear(world, x,     top + 1, z,     leaf);

        return true;
    }

    // -------------------------------------------------------------------------
    // Triangle / conical tree — widest at base of canopy, narrows to a point
    // -------------------------------------------------------------------------

    private boolean generateTriangleTree(World world, Random rand, int x, int y, int z,
                                         Block log, Block leaf) {
        int height = definition.minHeight() + rand.nextInt(
                Math.max(1, definition.maxHeight() - definition.minHeight() + 1));

        if (y < 1 || y + height > 255) return false;
        if (!isSoilBlock(world, x, y - 1, z)) return false;

        for (int i = 0; i < height; i++) {
            if (isReplaceable(world, x, y + i, z)) {
                this.setBlockAndNotifyAdequately(world, x, y + i, z, log, 0);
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
                    setLeafIfClear(world, lx, ly, lz, leaf);
                }
            }
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // Shrub — 1-block trunk with a small leaf ball
    // -------------------------------------------------------------------------

    private boolean generateShrub(World world, Random rand, int x, int y, int z,
                                   Block log, Block leaf) {
        if (y < 1 || !isReplaceable(world, x, y, z)) return false;
        if (!isSoilBlock(world, x, y - 1, z)) return false;

        this.setBlockAndNotifyAdequately(world, x, y, z, log, 0);

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (dx == 0 && dz == 0 && dy == 0) continue;
                    setLeafIfClear(world, x + dx, y + dy, z + dz, leaf);
                }
            }
        }
        return true;
    }

    // -------------------------------------------------------------------------
    // Vine helpers (reference: WorldGenTungTree.vinesGrow block)
    // -------------------------------------------------------------------------

    /** Place vines on the four faces of a trunk block if adjacent air exists. */
    private void placeVineOnTrunk(World world, Random rand, int x, int y, int z) {
        if (rand.nextInt(3) > 0 && world.isAirBlock(x - 1, y, z))
            this.setBlockAndNotifyAdequately(world, x - 1, y, z, Blocks.vine, 8);
        if (rand.nextInt(3) > 0 && world.isAirBlock(x + 1, y, z))
            this.setBlockAndNotifyAdequately(world, x + 1, y, z, Blocks.vine, 2);
        if (rand.nextInt(3) > 0 && world.isAirBlock(x, y, z - 1))
            this.setBlockAndNotifyAdequately(world, x, y, z - 1, Blocks.vine, 1);
        if (rand.nextInt(3) > 0 && world.isAirBlock(x, y, z + 1))
            this.setBlockAndNotifyAdequately(world, x, y, z + 1, Blocks.vine, 4);
    }

    /** Grow vines off leaf edges in the crown region. */
    private void placeLeafVines(World world, Random rand, int x, int y, int z, int height) {
        for (int ly = y + height - 3; ly <= y + height; ly++) {
            int yOff   = ly - (y + height);
            int radius = 2 - yOff / 2;
            for (int lx = x - radius; lx <= x + radius; lx++) {
                for (int lz = z - radius; lz <= z + radius; lz++) {
                    if (world.getBlock(lx, ly, lz).isLeaves(world, lx, ly, lz)) {
                        if (rand.nextInt(4) == 0 && world.getBlock(lx - 1, ly, lz).isAir(world, lx - 1, ly, lz))
                            growVines(world, lx - 1, ly, lz, 8);
                        if (rand.nextInt(4) == 0 && world.getBlock(lx + 1, ly, lz).isAir(world, lx + 1, ly, lz))
                            growVines(world, lx + 1, ly, lz, 2);
                        if (rand.nextInt(4) == 0 && world.getBlock(lx, ly, lz - 1).isAir(world, lx, ly, lz - 1))
                            growVines(world, lx, ly, lz - 1, 1);
                        if (rand.nextInt(4) == 0 && world.getBlock(lx, ly, lz + 1).isAir(world, lx, ly, lz + 1))
                            growVines(world, lx, ly, lz + 1, 4);
                    }
                }
            }
        }
    }

    /**
     * Grow vines downward up to 4 blocks from the given starting position.
     * Mirrors the private growVines() in every PoisenFox WorldGen* class.
     */
    private void growVines(World world, int x, int y, int z, int meta) {
        this.setBlockAndNotifyAdequately(world, x, y, z, Blocks.vine, meta);
        int remaining = 4;
        while (true) {
            y--;
            if (!world.getBlock(x, y, z).isAir(world, x, y, z) || remaining <= 0) return;
            this.setBlockAndNotifyAdequately(world, x, y, z, Blocks.vine, meta);
            remaining--;
        }
    }

    // -------------------------------------------------------------------------
    // Utility
    // -------------------------------------------------------------------------

    @Override
    protected boolean isReplaceable(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return super.isReplaceable(world, x, y, z)
                || block == Blocks.glass || block == Blocks.ice;
    }

    private static boolean isSoilBlock(World world, int x, int y, int z) {
        Block soil = world.getBlock(x, y, z);
        if (soil == Blocks.grass || soil == Blocks.dirt
                || soil == Blocks.netherrack || soil == Blocks.soul_sand
                || soil == Blocks.mycelium
                || soil == Blocks.quartz_block
                || soil == Blocks.glass || soil == Blocks.bookshelf) {
            return true;
        }
        if (soil == Blocks.sand || soil == Blocks.sandstone) {
            return true;
        }
        Block tungGrass = ModBlocks.get("bicbiome:tung_grass");
        if (tungGrass != null && soil == tungGrass) {
            return true;
        }
        return soil.canSustainPlant(world, x, y, z,
                net.minecraftforge.common.util.ForgeDirection.UP,
                (net.minecraft.block.BlockSapling) Blocks.sapling);
    }

    private void setLeafIfClear(World world, int x, int y, int z, Block leaf) {
        Block existing = world.getBlock(x, y, z);
        if (existing.isAir(world, x, y, z) || existing.isLeaves(world, x, y, z)) {
            this.setBlockAndNotifyAdequately(world, x, y, z, leaf, 0);
        }
    }

    // -------------------------------------------------------------------------
    // HUGE tree delegate — extends WorldGenHugeTrees so the obfuscated vanilla
    // helper methods (func_150533_a / func_150537_a / func_150543_c / etc.) are
    // available.  Matches WorldGenTYellowHugeTrees / WorldGenTWhiteHugeTrees.
    // -------------------------------------------------------------------------

    private static final class HugeTreeDelegate extends WorldGenHugeTrees {

        private final TreeDefinition definition;
        private final Block log;
        private final Block leaf;

        HugeTreeDelegate(TreeDefinition definition, Block log, Block leaf) {
            // WorldGenHugeTrees(boolean doBlockNotify, int minHeight, int maxHeight,
            //                   int woodMeta, int leafMeta)
            super(false,
                  definition.minHeight(),
                  definition.maxHeight() - definition.minHeight(),
                  0,   // wood metadata
                  0);  // leaf metadata
            this.definition = definition;
            this.log  = log;
            this.leaf = leaf;
        }

        @Override
        public boolean generate(World world, Random rand, int x, int y, int z) {
            // func_150533_a computes final height from minHeight + randomHeight
            int height = this.func_150533_a(rand);

            // Vanilla func_150537_a only accepts grass/dirt as soil.
            // Temporarily swap zone surfaces (netherrack, soul_sand, mycelium)
            // to dirt so the vanilla check passes, then let it proceed.
            Block[] origSoil = new Block[4];
            int[][] footprint = {{x, z}, {x + 1, z}, {x, z + 1}, {x + 1, z + 1}};
            for (int i = 0; i < 4; i++) {
                Block b = world.getBlock(footprint[i][0], y - 1, footprint[i][1]);
                if (b != Blocks.grass && b != Blocks.dirt && isSoilBlock(world, footprint[i][0], y - 1, footprint[i][1])) {
                    origSoil[i] = b;
                    world.setBlock(footprint[i][0], y - 1, footprint[i][1], Blocks.dirt, 0, 0);
                }
            }

            // func_150537_a checks space and soil, sets soil to dirt
            if (!this.func_150537_a(world, rand, x, y, z, height)) {
                // Restore original soil on failure
                for (int i = 0; i < 4; i++) {
                    if (origSoil[i] != null) {
                        world.setBlock(footprint[i][0], y - 1, footprint[i][1], origSoil[i], 0, 0);
                    }
                }

                return false;
            }

            // Top canopy cluster — inlined from WorldGenMegaJungle.func_150543_c
            // which is private and not accessible; uses func_150535_a from WorldGenHugeTrees.
            {
                int canopyRadius = 2;
                int canopyTop = y + height;
                for (int ci = canopyTop - 2; ci <= canopyTop; ci++) {
                    int yOff = ci - canopyTop;
                    this.func_150535_a(world, x, ci, z, canopyRadius + 1 - yOff, rand);
                }
            }

            // Branching layer — spirals branches off the 2×2 trunk
            for (int ly = y + height - 2 - rand.nextInt(4); ly > y + height / 2; ly -= 2 + rand.nextInt(4)) {
                float angle = rand.nextFloat() * (float) Math.PI * 2.0F;
                int bx = x + (int) (1.5F + MathHelper.cos(angle) * 4.0F);
                int bz = z + (int) (1.5F + MathHelper.sin(angle) * 4.0F);
                int bl;

                for (bl = 0; bl < 5; bl++) {
                    bx = x + (int) (1.5F + MathHelper.cos(angle) * bl);
                    bz = z + (int) (1.5F + MathHelper.sin(angle) * bl);
                    this.setBlockAndNotifyAdequately(world, bx, ly - 3 + bl / 2, bz, log, this.woodMetadata);
                }

                int leafRadius = 1 + rand.nextInt(2);
                int topY = ly;
                for (int ly2 = ly - leafRadius; ly2 <= topY; ly2++) {
                    int yOff = ly2 - topY;
                    this.func_150534_b(world, bx, ly2, bz, 1 - yOff, rand);
                }
            }

            // 2×2 trunk with vines
            for (int i = 0; i < height; i++) {
                placeHugeTrunkBlock(world, rand, x,     y + i, z);
                placeHugeTrunkBlock(world, rand, x + 1, y + i, z);
                placeHugeTrunkBlock(world, rand, x,     y + i, z + 1);
                placeHugeTrunkBlock(world, rand, x + 1, y + i, z + 1);
            }

            return true;
        }

        /**
         * Place a log block and optionally grow vines on exposed faces.
         * Matches the per-trunk-block vine logic in WorldGenTYellowHugeTrees.
         */
        private void placeHugeTrunkBlock(World world, Random rand, int x, int y, int z) {
            Block existing = world.getBlock(x, y, z);
            if (!existing.isAir(world, x, y, z) && !existing.isLeaves(world, x, y, z)) return;

            this.setBlockAndNotifyAdequately(world, x, y, z, log, this.woodMetadata);

            if (y > 0) {
                // Place vines outward from each face of the 2×2 trunk
                if (rand.nextInt(3) > 0 && world.isAirBlock(x - 1, y, z))
                    this.setBlockAndNotifyAdequately(world, x - 1, y, z, Blocks.vine, 8);
                if (rand.nextInt(3) > 0 && world.isAirBlock(x + 2, y, z))
                    this.setBlockAndNotifyAdequately(world, x + 2, y, z, Blocks.vine, 2);
                if (rand.nextInt(3) > 0 && world.isAirBlock(x, y, z - 1))
                    this.setBlockAndNotifyAdequately(world, x, y, z - 1, Blocks.vine, 1);
                if (rand.nextInt(3) > 0 && world.isAirBlock(x, y, z + 2))
                    this.setBlockAndNotifyAdequately(world, x, y, z + 2, Blocks.vine, 4);
            }
        }

        // func_150534_b and func_150535_a place circular leaf layers.
        // The vanilla WorldGenHugeTrees implementations use Blocks.leaves with
        // leafMetadata — we override BOTH to use our mod's custom leaf block.
        // Previously only func_150535_a was overridden, causing branch canopies
        // (placed by func_150534_b) to use vanilla oak leaves instead of the
        // colored mod leaves (yellow, purple, white, etc.).
        @Override
        protected void func_150534_b(World world, int x, int y, int z, int radius, Random rand) {
            int r = radius * radius;
            for (int lx = x - radius; lx <= x + radius + 1; lx++) {
                for (int lz = z - radius; lz <= z + radius + 1; lz++) {
                    int dx = lx - x;
                    int dz = lz - z;
                    int d1 = dx - 1;
                    int d2 = dz - 1;
                    if (dx * dx + dz * dz <= r || d1 * d1 + d2 * d2 <= r
                            || dx * dx + d2 * d2 <= r || d1 * d1 + dz * dz <= r) {
                        Block existing = world.getBlock(lx, y, lz);
                        if (existing.isAir(world, lx, y, lz) || existing.isLeaves(world, lx, y, lz)) {
                            this.setBlockAndNotifyAdequately(world, lx, y, lz, leaf, 0);
                        }
                    }
                }
            }
        }

        @Override
        protected void func_150535_a(World world, int x, int y, int z, int radius, Random rand) {
            for (int lx = x - radius; lx <= x + radius; lx++) {
                for (int lz = z - radius; lz <= z + radius; lz++) {
                    int dx = lx - x;
                    int dz = lz - z;
                    if (dx * dx + dz * dz <= radius * radius + radius) {
                        Block existing = world.getBlock(lx, y, lz);
                        if (existing.isAir(world, lx, y, lz) || existing.isLeaves(world, lx, y, lz)) {
                            this.setBlockAndNotifyAdequately(world, lx, y, lz, leaf, 0);
                        }
                    }
                }
            }
        }
    }
}
