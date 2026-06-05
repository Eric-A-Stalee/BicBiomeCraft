package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.color.IBlockColor;
import net.minecraft.client.renderer.color.IItemColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.model.ModelLoader;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Centralized registration of block/item model resource locations and
 * IBlockColor/IItemColor handlers for tinted tree blocks.
 *
 * In 1.11.2, tinting is handled via IBlockColor registered against the
 * block instance (not via colorMultiplier override as in 1.7.10). The
 * block model JSON must use tintindex=0 on faces that should receive
 * the tint color.
 *
 * This class is called from ClientProxy to avoid cluttering the proxy
 * with tint registration boilerplate.
 */
public final class TintedBlockModelLoader {

    private TintedBlockModelLoader() {}

    /**
     * Register model resource locations for sapling blocks.
     * Must be called during preInit, after ModBlocks.registerAll().
     */
    public static void registerSaplingModels() {
        Set<String> registered = new HashSet<String>();
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            if (tree.saplingId() == null) continue;
            if (registered.contains(tree.saplingId())) continue;
            registered.add(tree.saplingId());

            String baseName = stripNamespace(tree.id()).replace("_tree", "");
            String saplingName = baseName + "_sapling";

            Block sapling = ModBlocks.get(tree.saplingId());
            if (sapling != null) {
                Item itemBlock = Item.getItemFromBlock(sapling);
                if (itemBlock != null) {
                    ModelLoader.setCustomModelResourceLocation(itemBlock, 0,
                        new ModelResourceLocation(BicBiomeCraft.MODID + ":" + saplingName, "inventory"));
                }
            }
        }
    }

    /**
     * Register IBlockColor and IItemColor handlers for tinted sapling blocks.
     * Must be called during init when BlockColors is available.
     */
    public static void registerSaplingColors() {
        List<Block> tintedSaplings = new ArrayList<Block>();

        Set<String> seen = new HashSet<String>();
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            if (!tree.isTinted()) continue;
            if (tree.saplingId() == null) continue;
            if (seen.contains(tree.saplingId())) continue;
            seen.add(tree.saplingId());

            Block sapling = ModBlocks.get(tree.saplingId());
            if (sapling != null) tintedSaplings.add(sapling);
        }

        if (!tintedSaplings.isEmpty()) {
            Minecraft.getMinecraft().getBlockColors().registerBlockColorHandler(
                new IBlockColor() {
                    public int colorMultiplier(IBlockState state, IBlockAccess worldIn, BlockPos pos, int tintIndex) {
                        if (tintIndex == 0 && state.getBlock() instanceof ParameterizedSaplingBlock) {
                            return ((ParameterizedSaplingBlock) state.getBlock()).getTintColor();
                        }
                        return 0xFFFFFF;
                    }
                },
                tintedSaplings.toArray(new Block[0])
            );

            Minecraft.getMinecraft().getItemColors().registerItemColorHandler(
                new IItemColor() {
                    public int getColorFromItemstack(ItemStack stack, int tintIndex) {
                        if (tintIndex == 0 && Block.getBlockFromItem(stack.getItem()) instanceof ParameterizedSaplingBlock) {
                            return ((ParameterizedSaplingBlock) Block.getBlockFromItem(stack.getItem())).getTintColor();
                        }
                        return 0xFFFFFF;
                    }
                },
                tintedSaplings.toArray(new Block[0])
            );
        }
    }

    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
