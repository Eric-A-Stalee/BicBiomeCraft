package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.BiomeType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.ComponentScatteredFeaturePieces;
import net.minecraft.world.gen.structure.MapGenScatteredFeature;
import net.minecraft.world.gen.structure.StructureStart;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Extends MapGenScatteredFeature to spawn the correct structure type
 * (jungle temple, desert pyramid, or witch hut) in BicBiomeCraft biomes.
 *
 * Vanilla's Start constructor checks biome instances (Biome.getBiome(21),
 * Biome.getBiome(2), etc.) — our ParameterizedBiome instances never match.
 * This subclass overrides getStructureStart() to check BiomeType instead.
 */
public class BicScatteredFeature extends MapGenScatteredFeature {

    /**
     * Adds biomes to the vanilla BIOMELIST via reflection (it's private static).
     * The BIOMELIST is backed by Arrays.asList which is fixed-size, so we
     * replace it with a mutable ArrayList copy first.
     */
    @SuppressWarnings("unchecked")
    public static void addBiomesToList(List<Biome> biomes) {
        try {
            Field field;
            try {
                field = MapGenScatteredFeature.class.getDeclaredField("BIOMELIST");
            } catch (NoSuchFieldException e) {
                // Fallback to SRG name in obfuscated environments
                field = MapGenScatteredFeature.class.getDeclaredField("field_75061_e");
            }
            field.setAccessible(true);
            // Remove final modifier so we can replace the fixed-size Arrays.asList
            Field modifiersField = Field.class.getDeclaredField("modifiers");
            modifiersField.setAccessible(true);
            modifiersField.setInt(field, field.getModifiers() & ~Modifier.FINAL);
            List<Biome> current = (List<Biome>) field.get(null);
            ArrayList<Biome> mutable = new ArrayList<Biome>(current);
            mutable.addAll(biomes);
            field.set(null, mutable);
        } catch (Exception e) {
            System.err.println("[BicBiomeCraft] Failed to add biomes to scattered feature list: " + e.getMessage());
        }
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        return new BicStart(this.worldObj, this.rand, chunkX, chunkZ);
    }

    public static class BicStart extends StructureStart {

        public BicStart() {}

        public BicStart(World world, Random rand, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            Biome biome = world.getBiomeGenForCoords(new net.minecraft.util.math.BlockPos(chunkX * 16 + 8, 0, chunkZ * 16 + 8));

            if (biome instanceof ParameterizedBiome) {
                ParameterizedBiome pb = (ParameterizedBiome) biome;
                BiomeType type = pb.getDefinition().type();

                if (type == BiomeType.JUNGLE || type == BiomeType.MEGA_JUNGLE
                        || type == BiomeType.RAINFOREST || type == BiomeType.ALL_TREES) {
                    this.components.add(new ComponentScatteredFeaturePieces.JunglePyramid(rand, chunkX * 16, chunkZ * 16));
                } else if (type == BiomeType.SWAMP) {
                    this.components.add(new ComponentScatteredFeaturePieces.SwampHut(rand, chunkX * 16, chunkZ * 16));
                } else {
                    this.components.add(new ComponentScatteredFeaturePieces.DesertPyramid(rand, chunkX * 16, chunkZ * 16));
                }
            } else {
                if (biome == Biome.getBiome(21) || biome == Biome.getBiome(22)) {
                    this.components.add(new ComponentScatteredFeaturePieces.JunglePyramid(rand, chunkX * 16, chunkZ * 16));
                } else if (biome == Biome.getBiome(6)) {
                    this.components.add(new ComponentScatteredFeaturePieces.SwampHut(rand, chunkX * 16, chunkZ * 16));
                } else {
                    this.components.add(new ComponentScatteredFeaturePieces.DesertPyramid(rand, chunkX * 16, chunkZ * 16));
                }
            }

            this.updateBoundingBox();
        }
    }
}
