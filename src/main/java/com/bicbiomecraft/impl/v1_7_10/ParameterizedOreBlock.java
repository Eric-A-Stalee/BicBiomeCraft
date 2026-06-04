package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.world.IBlockAccess;

import java.util.Random;

/**
 * One ore block class for all 8 material ores.
 * Consolidated from: BlockHarmura, BlockSkinkium, BlockWakadewia, BlockBicboinium,
 *   BlockWhlopmore, BlockCrevbura, BlockPenoium, BlockTung
 */
public class ParameterizedOreBlock extends Block {

    private final MaterialDefinition material;
    private final Random dropRand = new Random();

    public ParameterizedOreBlock(MaterialDefinition material) {
        super(Material.ROCK);
        this.material = material;
        this.setHardness(3.0F);
        this.setResistance(5.0F);
        this.setSoundType(net.minecraft.block.SoundType.STONE);
        String baseName = material.id().replace("bicbiome:", "");
        this.setUnlocalizedName(baseName + "_ore");
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
        this.setHarvestLevel("pickaxe", material.harvestLevel());
        // Register texture: maps to assets/bicbiomecraft/textures/blocks/block<name>.png
        // e.g. "harmura" -> "bicbiomecraft:blockharmura"
    }

    /**
     * Drops the corresponding ingot item rather than the ore block itself,
     * matching the behaviour of BlockWakadewia.getItemDropped() in the reference.
     * Returns null if no ingot item is registered yet (safe during init ordering).
     */
    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        Item ingot = ModItems.get(material.id().replace("bicbiome:", "") + "_ingot");
        return ingot != null ? ingot : super.getItemDropped(state, rand, fortune);
    }

    /**
     * Drops 1–5 XP when mined, mirroring BlockWakadewia.getExpDrop().
     */
    public int getExpDrop(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos, int fortune) {
        if (this.getItemDropped(this.getDefaultState(), dropRand, fortune) != Item.getItemFromBlock(this)) {
            return 1 + dropRand.nextInt(5);
        }
        return 0;
    }

    public MaterialDefinition getMaterialDefinition() {
        return material;
    }
}
