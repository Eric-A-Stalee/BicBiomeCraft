package com.bicbiomecraft.mixin;

import java.util.BitSet;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * Fixes RTF crash with extended world heights (768+).
 *
 * BufferBitSet.set(x1,y1,z1,x2,y2,z2) computes sizeX*sizeY*sizeZ as int
 * which overflows with large Y ranges. We replace the method entirely,
 * using long arithmetic for the product and capping the BitSet size.
 *
 * @Pseudo makes this mixin optional — only applies when RTF is loaded.
 */
@Pseudo
@Mixin(targets = "raccoonman.reterraforged.world.worldgen.feature.template.buffer.BufferBitSet", remap = false)
public class RTFBufferBitSetMixin {

    @Shadow private int minX;
    @Shadow private int minY;
    @Shadow private int minZ;
    @Shadow private int sizeX;
    @Shadow private int sizeY;
    @Shadow private int sizeZ;
    @Shadow private int sizeXZ;
    @Shadow private BitSet bitSet;

    /**
     * @author BicBiomeCraft
     * @reason Fix int overflow in buffer size calculation with extended world heights
     */
    @Overwrite(remap = false)
    public void set(int x1, int y1, int z1, int x2, int y2, int z2) {
        this.minX = Math.min(x1, x2);
        this.minY = Math.min(y1, y2);
        this.minZ = Math.min(z1, z2);
        this.sizeX = Math.max(x1, x2) - this.minX;
        this.sizeY = Math.max(y1, y2) - this.minY;
        this.sizeZ = Math.max(z1, z2) - this.minZ;
        this.sizeXZ = this.sizeX * this.sizeZ;

        long total = (long) this.sizeX * (long) this.sizeY * (long) this.sizeZ;
        int nbits = (int) Math.min(Math.max(total, 1L), 16_777_216L);

        if (this.bitSet == null || this.bitSet.length() < nbits) {
            this.bitSet = new BitSet(nbits);
        } else {
            this.bitSet.clear();
        }
    }
}
