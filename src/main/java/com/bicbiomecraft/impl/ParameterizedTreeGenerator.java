package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.tags.BlockTags;

import java.util.Random;

public class ParameterizedTreeGenerator {
    private static final org.apache.logging.log4j.Logger LOGGER =
        org.apache.logging.log4j.LogManager.getLogger("BicBiomeCraft");
    private final TreeDefinition definition;
    public ParameterizedTreeGenerator(TreeDefinition definition) { this.definition = definition; }

    protected void setBlockState(LevelAccessor world, BlockPos pos, BlockState state) {
        world.setBlock(pos, state, 2);
    }

    public boolean generateTree(LevelAccessor world, Random rand, BlockPos pos) {
        Block log  = ModBlocks.get(definition.logBlockId());
        Block leaf = ModBlocks.get(definition.leafBlockId());
        if (log == null || leaf == null) return false;
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        switch (definition.shape()) {
            case HUGE: return new HugeTreeDelegate(definition, log, leaf).generate(world, rand, pos);
            case PILLAR: return generatePillarTree(world, rand, x, y, z, log, leaf);
            case TRIANGLE: return generateTriangleTree(world, rand, x, y, z, log, leaf);
            case SHRUB: return generateShrub(world, rand, x, y, z, log, leaf);
            case ACACIA: return generateAcaciaTree(world, rand, x, y, z, log, leaf);
            case SPRUCE: return generateSpruceTree(world, rand, x, y, z, log, leaf);
            case NORMAL: default: return generateNormalTree(world, rand, x, y, z, log, leaf);
        }
    }

    private boolean generateNormalTree(LevelAccessor world, Random rand, int x, int y, int z, Block log, Block leaf) {
        int height = definition.minHeight() + rand.nextInt(3);
        if (y < world.getMinBuildHeight() + 1 || y + height + 1 > world.getMaxBuildHeight()) return false;
        for (int iy = y; iy <= y + 1 + height; iy++) {
            byte radius = 1; if (iy == y) radius = 0; if (iy >= y + 1 + height - 2) radius = 2;
            for (int ix = x - radius; ix <= x + radius; ix++) for (int iz = z - radius; iz <= z + radius; iz++) {
                if (iy < world.getMinBuildHeight() || iy >= world.getMaxBuildHeight()) return false;
                if (!isReplaceableBlock(world, new BlockPos(ix, iy, iz))) return false;
            }
        }
        BlockPos soilPos = new BlockPos(x, y - 1, z);
        if (!isSoilBlock(world, soilPos) || y >= world.getMaxBuildHeight() - height - 1) return false;
        for (int ly = y + height - 3; ly <= y + height; ly++) {
            int yOff = ly - (y + height); int radius = 1 - yOff / 2;
            for (int lx = x - radius; lx <= x + radius; lx++) { int dx = lx - x;
                for (int lz = z - radius; lz <= z + radius; lz++) { int dz = lz - z;
                    if (Math.abs(dx) != radius || Math.abs(dz) != radius || rand.nextInt(2) != 0 && yOff != 0)
                        setLeafIfClear(world, new BlockPos(lx, ly, lz), leaf);
                }
            }
        }
        for (int i = 0; i < height; i++) {
            BlockPos trunkPos = new BlockPos(x, y + i, z);
            BlockState existing = world.getBlockState(trunkPos);
            if (existing.isAir() || existing.is(BlockTags.LEAVES)) {
                this.setBlockState(world, trunkPos, log.defaultBlockState());
                if (definition.hasVines() && i > 0) placeVineOnTrunk(world, rand, x, y + i, z);
            }
        }
        if (definition.hasVines()) placeLeafVines(world, rand, x, y, z, height);
        return true;
    }

    private boolean generatePillarTree(LevelAccessor world, Random rand, int x, int y, int z, Block log, Block leaf) {
        int height = definition.minHeight() + rand.nextInt(Math.max(1, definition.maxHeight() - definition.minHeight() + 1));
        if (y < world.getMinBuildHeight() + 1 || y + height > world.getMaxBuildHeight() - 1) return false;
        int baseY = y - 1;
        while (baseY >= world.getMinBuildHeight() + 1 && world.getBlockState(new BlockPos(x, baseY, z)).getFluidState().is(net.minecraft.tags.FluidTags.WATER)) baseY--;
        if (baseY < world.getMinBuildHeight() + 1) return false;
        // Soil check after water descent — CloudBlock is not valid soil
        if (!isSoilBlock(world, new BlockPos(x, baseY, z))) return false;
        for (int ty = baseY + 1; ty < y + height; ty++) this.setBlockState(world, new BlockPos(x, ty, z), log.defaultBlockState());
        int top = y + height;
        setLeafIfClear(world, new BlockPos(x, top, z), leaf);
        setLeafIfClear(world, new BlockPos(x+1, top, z), leaf);
        setLeafIfClear(world, new BlockPos(x-1, top, z), leaf);
        setLeafIfClear(world, new BlockPos(x, top, z+1), leaf);
        setLeafIfClear(world, new BlockPos(x, top, z-1), leaf);
        setLeafIfClear(world, new BlockPos(x, top+1, z), leaf);
        return true;
    }

    private boolean generateTriangleTree(LevelAccessor world, Random rand, int x, int y, int z, Block log, Block leaf) {
        int height = definition.minHeight() + rand.nextInt(Math.max(1, definition.maxHeight() - definition.minHeight() + 1));
        if (y < world.getMinBuildHeight() + 1 || y + height > world.getMaxBuildHeight() - 1) return false;
        if (!isSoilBlock(world, new BlockPos(x, y - 1, z))) return false;
        for (int i = 0; i < height; i++) { BlockPos tp = new BlockPos(x, y + i, z); if (isReplaceableBlock(world, tp)) this.setBlockState(world, tp, log.defaultBlockState()); }
        int maxRadius = definition.leafRadius() + 1, leafHeight = height / 2 + 1, leafBase = y + height - leafHeight;
        for (int ly = leafBase; ly <= y + height; ly++) { int progress = ly - leafBase; int radius = maxRadius - (progress * maxRadius / leafHeight); if (radius < 0) radius = 0;
            for (int lx = x - radius; lx <= x + radius; lx++) for (int lz = z - radius; lz <= z + radius; lz++) setLeafIfClear(world, new BlockPos(lx, ly, lz), leaf); }
        return true;
    }

    private boolean generateShrub(LevelAccessor world, Random rand, int x, int y, int z, Block log, Block leaf) {
        BlockPos basePos = new BlockPos(x, y, z);
        if (y < world.getMinBuildHeight() + 1 || !isReplaceableBlock(world, basePos)) return false;
        if (!isSoilBlock(world, new BlockPos(x, y - 1, z))) return false;
        this.setBlockState(world, basePos, log.defaultBlockState());
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = 0; dy <= 1; dy++) {
            if (dx == 0 && dz == 0 && dy == 0) continue;
            setLeafIfClear(world, new BlockPos(x + dx, y + dy, z + dz), leaf);
        }
        return true;
    }

    private boolean generateAcaciaTree(LevelAccessor world, Random rand, int x, int y, int z, Block log, Block leaf) {
        int height = rand.nextInt(3) + rand.nextInt(3) + 5;
        if (y < world.getMinBuildHeight() + 1 || y + height + 1 > world.getMaxBuildHeight()) return false;
        if (!isSoilBlock(world, new BlockPos(x, y - 1, z))) return false;
        Direction bendDir = Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(rand.nextLong()));
        int bendStart = height - rand.nextInt(4) - 1, bendRemaining = 3 - rand.nextInt(3);
        int trunkX = x, trunkZ = z, topTrunkY = 0;
        for (int i = 0; i < height; i++) { int iy = y + i;
            if (i >= bendStart && bendRemaining > 0) { trunkX += bendDir.getStepX(); trunkZ += bendDir.getStepZ(); bendRemaining--; }
            BlockPos trunkPos = new BlockPos(trunkX, iy, trunkZ); BlockState existing = world.getBlockState(trunkPos);
            if (existing.isAir() || existing.is(BlockTags.LEAVES)) { this.setBlockState(world, trunkPos, log.defaultBlockState()); topTrunkY = iy; }
        }
        BlockPos canopyCenter = new BlockPos(trunkX, topTrunkY, trunkZ);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (Math.abs(dx) != 3 || Math.abs(dz) != 3) setLeafIfClear(world, canopyCenter.offset(dx, 0, dz), leaf);
        BlockPos above = canopyCenter.above();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) setLeafIfClear(world, above.offset(dx, 0, dz), leaf);
        setLeafIfClear(world, above.east(2), leaf); setLeafIfClear(world, above.west(2), leaf);
        setLeafIfClear(world, above.south(2), leaf); setLeafIfClear(world, above.north(2), leaf);
        return true;
    }

    private boolean generateSpruceTree(LevelAccessor world, Random rand, int x, int y, int z, Block log, Block leaf) {
        int height = rand.nextInt(4) + 6, bareTrunk = 1 + rand.nextInt(2);
        int leafLayers = height - bareTrunk, maxLeafRadius = 2 + rand.nextInt(2);
        if (y < world.getMinBuildHeight() + 1 || y + height + 1 > world.getMaxBuildHeight()) return false;
        if (!isSoilBlock(world, new BlockPos(x, y - 1, z))) return false;
        int currentRadius = rand.nextInt(2), nextShrink = 1, shrinkCounter = 0;
        for (int layer = 0; layer <= leafLayers; layer++) { int iy = y + height - layer;
            for (int ix = x - currentRadius; ix <= x + currentRadius; ix++) { int dx = ix - x;
                for (int iz = z - currentRadius; iz <= z + currentRadius; iz++) { int dz = iz - z;
                    if (Math.abs(dx) != currentRadius || Math.abs(dz) != currentRadius || currentRadius <= 0) {
                        BlockPos leafPos = new BlockPos(ix, iy, iz); BlockState existing = world.getBlockState(leafPos);
                        if (existing.isAir() || existing.is(BlockTags.LEAVES)) this.setBlockState(world, leafPos, leaf.defaultBlockState());
                    }
                }
            }
            if (currentRadius >= nextShrink) { currentRadius = shrinkCounter; shrinkCounter = 1; nextShrink++; if (nextShrink > maxLeafRadius) nextShrink = maxLeafRadius; } else currentRadius++;
        }
        int trunkTop = rand.nextInt(3);
        for (int i = 0; i < height - trunkTop; i++) { BlockPos trunkPos = new BlockPos(x, y + i, z); BlockState existing = world.getBlockState(trunkPos);
            if (existing.isAir() || existing.is(BlockTags.LEAVES)) this.setBlockState(world, trunkPos, log.defaultBlockState()); }
        return true;
    }

    private void placeVineOnTrunk(LevelAccessor world, Random rand, int x, int y, int z) {
        if (rand.nextInt(3) > 0 && world.isEmptyBlock(new BlockPos(x-1,y,z))) this.setBlockState(world, new BlockPos(x-1,y,z), Blocks.VINE.defaultBlockState().setValue(VineBlock.EAST, true));
        if (rand.nextInt(3) > 0 && world.isEmptyBlock(new BlockPos(x+1,y,z))) this.setBlockState(world, new BlockPos(x+1,y,z), Blocks.VINE.defaultBlockState().setValue(VineBlock.WEST, true));
        if (rand.nextInt(3) > 0 && world.isEmptyBlock(new BlockPos(x,y,z-1))) this.setBlockState(world, new BlockPos(x,y,z-1), Blocks.VINE.defaultBlockState().setValue(VineBlock.SOUTH, true));
        if (rand.nextInt(3) > 0 && world.isEmptyBlock(new BlockPos(x,y,z+1))) this.setBlockState(world, new BlockPos(x,y,z+1), Blocks.VINE.defaultBlockState().setValue(VineBlock.NORTH, true));
    }
    private void placeLeafVines(LevelAccessor world, Random rand, int x, int y, int z, int height) {
        for (int ly = y + height - 3; ly <= y + height; ly++) { int yOff = ly - (y + height), radius = 2 - yOff / 2;
            for (int lx = x - radius; lx <= x + radius; lx++) for (int lz = z - radius; lz <= z + radius; lz++) {
                BlockPos lpos = new BlockPos(lx, ly, lz);
                if (world.getBlockState(lpos).is(BlockTags.LEAVES)) {
                    if (rand.nextInt(4)==0 && world.getBlockState(lpos.west()).isAir()) growVines(world, lx-1, ly, lz, 8);
                    if (rand.nextInt(4)==0 && world.getBlockState(lpos.east()).isAir()) growVines(world, lx+1, ly, lz, 2);
                    if (rand.nextInt(4)==0 && world.getBlockState(lpos.north()).isAir()) growVines(world, lx, ly, lz-1, 1);
                    if (rand.nextInt(4)==0 && world.getBlockState(lpos.south()).isAir()) growVines(world, lx, ly, lz+1, 4);
                }
            }
        }
    }
    private void growVines(LevelAccessor world, int x, int y, int z, int meta) {
        this.setBlockState(world, new BlockPos(x,y,z), Blocks.VINE.defaultBlockState());
        int remaining = 4;
        while (true) { y--; BlockPos pos = new BlockPos(x,y,z); if (!world.getBlockState(pos).isAir() || remaining <= 0) return; this.setBlockState(world, pos, Blocks.VINE.defaultBlockState()); remaining--; }
    }
    private boolean isReplaceableBlock(LevelAccessor world, BlockPos pos) {
        BlockState state = world.getBlockState(pos); Block block = state.getBlock();
        return state.isAir() || state.is(BlockTags.LEAVES) || block == Blocks.GLASS || block == Blocks.ICE || block == Blocks.PACKED_ICE || block instanceof CloudBlock;
    }
    private static boolean isSoilBlock(LevelAccessor world, BlockPos pos) {
        Block soil = world.getBlockState(pos).getBlock();
        if (soil instanceof CloudBlock) return false;
        // ZoneSurfaceFeature (LOCAL_MODIFICATIONS, runs before trees at
        // VEGETAL_DECORATION) replaces every grassy zone column with a per-zone
        // tinted ParameterizedGrassBlock. Not accepting it here meant the soil
        // check failed for ALL grassy zone surfaces -> zero trees in our biomes.
        if (soil instanceof ParameterizedGrassBlock) return true;
        if (soil == Blocks.GRASS_BLOCK || soil == Blocks.DIRT || soil == Blocks.NETHERRACK || soil == Blocks.SOUL_SAND || soil == Blocks.MYCELIUM || soil == Blocks.QUARTZ_BLOCK || soil == Blocks.GLASS) return true;
        // Use the cached zone blocks: the old ModBlocks.get("tung_grass") lookup
        // used an unnamespaced id (registry keys are "bicbiome:tung_grass") so it
        // always returned null (and spammed missing-block warnings).
        Block tungGrass = ModBlocks.get("bicbiome:tung_grass");
        if (tungGrass == null) tungGrass = Blocks.GRASS_BLOCK;
        Block tungDirt = Blocks.DIRT;
        if (soil == tungGrass || soil == tungDirt) return true;
        if (soil == Blocks.SAND || soil == Blocks.SANDSTONE) return true;
        // Fabric: no IPlantable/canSustainPlant. Check standard soils directly.
        boolean ok = soil == Blocks.GRASS_BLOCK || soil == Blocks.DIRT
            || soil == Blocks.PODZOL || soil == Blocks.FARMLAND
            || soil == Blocks.COARSE_DIRT || soil == Blocks.ROOTED_DIRT
            || soil == Blocks.MUD || soil == Blocks.MUDDY_MANGROVE_ROOTS
            || soil instanceof ParameterizedGrassBlock;
        if (!ok) LOGGER.debug("[trees] soil rejected at {}: {}", pos, soil);
        return ok;
    }
    private void setLeafIfClear(LevelAccessor world, BlockPos pos, Block leaf) {
        BlockState existing = world.getBlockState(pos);
        if (existing.isAir() || existing.is(BlockTags.LEAVES)) this.setBlockState(world, pos, leaf.defaultBlockState());
    }

    private static final class HugeTreeDelegate {
        private final TreeDefinition definition; private final Block log; private final Block leaf; private final int baseHeight;
        HugeTreeDelegate(TreeDefinition d, Block l, Block lf) { this.definition=d; this.log=l; this.leaf=lf; this.baseHeight=d.minHeight(); }
        private void sb(LevelAccessor w, BlockPos p, BlockState s) { w.setBlock(p, s, 2); }
        public boolean generate(LevelAccessor world, Random rand, BlockPos pos) {
            int x=pos.getX(),y=pos.getY(),z=pos.getZ(),height=baseHeight+rand.nextInt(Math.max(1,baseHeight*9));
            for (int[] f : new int[][]{{x,z},{x+1,z},{x,z+1},{x+1,z+1}}) { BlockPos sp=new BlockPos(f[0],y-1,f[1]); Block b=world.getBlockState(sp).getBlock(); if (b!=Blocks.GRASS_BLOCK&&b!=Blocks.DIRT&&!isSoilBlock(world,sp)) return false; }
            if (!ensureGrowable(world,pos,height)) return false;
            int ct=y+height; for(int ci=ct-2;ci<=ct;ci++){int yo=ci-ct;placeLeafDisc(world,new BlockPos(x,ci,z),3-yo,rand);}
            for(int ly=y+height-2-rand.nextInt(4);ly>y+height/2;ly-=2+rand.nextInt(4)){float a=rand.nextFloat()*(float)Math.PI*2F;int bx=x,bz=z;for(int bl=0;bl<5;bl++){bx=x+(int)(1.5F+Mth.cos(a)*bl);bz=z+(int)(1.5F+Mth.sin(a)*bl);sb(world,new BlockPos(bx,ly-3+bl/2,bz),log.defaultBlockState());}int lr=1+rand.nextInt(2);for(int l2=ly-lr;l2<=ly;l2++){int yo=l2-ly;placeLeafRound(world,new BlockPos(bx,l2,bz),1-yo,rand);}}
            for(int i=0;i<height;i++){for(int[] f:new int[][]{{x,z},{x+1,z},{x,z+1},{x+1,z+1}}){BlockPos tp=new BlockPos(f[0],y+i,f[1]);BlockState e=world.getBlockState(tp);if(e.isAir()||e.is(BlockTags.LEAVES))sb(world,tp,log.defaultBlockState());}}
            return true;
        }
        private boolean ensureGrowable(LevelAccessor w,BlockPos p,int h){int x=p.getX(),y=p.getY(),z=p.getZ();for(int iy=y;iy<=y+1+h;iy++){int r=(iy==y)?1:2;for(int ix=x-r;ix<=x+r+1;ix++)for(int iz=z-r;iz<=z+r+1;iz++){if(iy<w.getMinBuildHeight()||iy>=w.getMaxBuildHeight())return false;BlockState st=w.getBlockState(new BlockPos(ix,iy,iz));if(!st.isAir()&&!st.is(BlockTags.LEAVES))return false;}}return true;}
        private void placeLeafRound(LevelAccessor w,BlockPos p,int r,Random rand){int rr=r*r,px=p.getX(),py=p.getY(),pz=p.getZ();for(int lx=px-r;lx<=px+r+1;lx++)for(int lz=pz-r;lz<=pz+r+1;lz++){int dx=lx-px,dz=lz-pz,d1=dx-1,d2=dz-1;if(dx*dx+dz*dz<=rr||d1*d1+d2*d2<=rr||dx*dx+d2*d2<=rr||d1*d1+dz*dz<=rr){BlockPos lp=new BlockPos(lx,py,lz);BlockState e=w.getBlockState(lp);if(e.isAir()||e.is(BlockTags.LEAVES))sb(w,lp,leaf.defaultBlockState());}}}
        private void placeLeafDisc(LevelAccessor w,BlockPos p,int r,Random rand){int px=p.getX(),py=p.getY(),pz=p.getZ();for(int lx=px-r;lx<=px+r;lx++)for(int lz=pz-r;lz<=pz+r;lz++){int dx=lx-px,dz=lz-pz;if(dx*dx+dz*dz<=r*r+r){BlockPos lp=new BlockPos(lx,py,lz);BlockState e=w.getBlockState(lp);if(e.isAir()||e.is(BlockTags.LEAVES))sb(w,lp,leaf.defaultBlockState());}}}
    }
}
