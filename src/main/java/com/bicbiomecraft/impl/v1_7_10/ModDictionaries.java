package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Registers BicBiomeCraft items and blocks with the Forge OreDictionary so that
 * other mods (Thermal Expansion, Applied Energistics, Tinkers' Construct, etc.)
 * can use our materials in their recipes without explicit compatibility patches.
 *
 * Convention (following standard Forge ore dictionary naming):
 *   Ore blocks  -> "ore"    + CapitalizedName   (e.g. "oreHarmura")
 *   Ingots      -> "ingot"  + CapitalizedName   (e.g. "ingotHarmura")
 *   Gems/Crystals -> "gem"  + CapitalizedName   (e.g. "gemSkinkium")
 *   Logs        -> "logWood"    (generic; all mod logs register under this)
 *   Leaves      -> "treeLeaves" (generic; all mod leaves register under this)
 *
 * Called from BicBiomeCraft.init() after ModBlocks and ModItems have registered.
 */
public class ModDictionaries {

    private ModDictionaries() {}

    public static void registerOreDictionary() {
        registerMaterials();
        registerTreeBlocks();
        System.out.println("[BicBiomeCraft] Registered OreDictionary entries.");
    }

    // -------------------------------------------------------------------------
    // Material ores and ingots
    // -------------------------------------------------------------------------

    private static void registerMaterials() {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String base = stripNamespace(mat.id());           // e.g. "harmura"
            String capName = capitalize(base);                // e.g. "Harmura"

            // Ore block: "oreHarmura", "oreSkinkium", etc.
            Block ore = ModBlocks.get(mat.id() + "_ore");
            if (ore != null) {
                OreDictionary.registerOre("ore" + capName, new ItemStack(ore));
            }

            // Ingot/crystal item: "ingotHarmura", "ingotSkinkium", etc.
            Item ingot = ModItems.get(base + "_ingot");
            if (ingot != null) {
                OreDictionary.registerOre("ingot" + capName, new ItemStack(ingot));

                // Crystal materials also register under "gem" + name so mods
                // that accept generic gems (e.g. Thaumcraft) can use them.
                if (isCrystalMaterial(mat)) {
                    OreDictionary.registerOre("gem" + capName, new ItemStack(ingot));
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Tree blocks -- logs and leaves
    // -------------------------------------------------------------------------

    private static void registerTreeBlocks() {
        // All mod logs register under the generic "logWood" ore-dict name so
        // recipes from other mods that accept any wooden log will work with ours.
        // Logs with a vanilla tree type also get a plank crafting recipe.
        if (ModBlocks.logBlocks != null) {
            for (Block log : ModBlocks.logBlocks) {
                if (log == null) continue;
                OreDictionary.registerOre("logWood", new ItemStack(log));

                if (log instanceof ParameterizedLogBlock) {
                    String vanillaType = ((ParameterizedLogBlock) log).getVanillaTreeType();
                    int plankMeta = getPlankMeta(vanillaType);
                    if (plankMeta >= 0) {
                        GameRegistry.addShapelessRecipe(
                            log.getRegistryName(),
                            null,
                            new ItemStack(Blocks.PLANKS, 4, plankMeta),
                            net.minecraftforge.common.crafting.CraftingHelper.getIngredient(new ItemStack(log)));
                    }
                }
            }
        }

        // All mod leaves register under "treeLeaves" for composters, leaf-decay
        // behaviour, and mod compatibility.
        if (ModBlocks.leafBlocks != null) {
            for (Block leaf : ModBlocks.leafBlocks) {
                if (leaf != null) {
                    OreDictionary.registerOre("treeLeaves", new ItemStack(leaf));
                }
            }
        }
    
        // All mod saplings register under "treeSapling" for mod compatibility.
        if (ModBlocks.saplingBlocks != null) {
            for (Block sapling : ModBlocks.saplingBlocks) {
                if (sapling != null) {
                    OreDictionary.registerOre("treeSapling", new ItemStack(sapling));
                }
            }
        }
    }

    private static int getPlankMeta(String vanillaType) {
        if (vanillaType == null) return 0; // custom logs -> oak planks
        if ("oak".equals(vanillaType))    return 0;
        if ("spruce".equals(vanillaType)) return 1;
        if ("birch".equals(vanillaType))  return 2;
        if ("jungle".equals(vanillaType)) return 3;
        if ("acacia".equals(vanillaType)) return 4;
        return 0; // unknown -> oak planks
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Returns true if the material's source items include a "Crystal" variant
     * (Skinkium, Wakadewia, Crevbura in the original mod).
     */
    private static boolean isCrystalMaterial(MaterialDefinition mat) {
        for (String src : mat.consolidatedFrom()) {
            if (src.contains("Crystal")) {
                return true;
            }
        }
        return false;
    }

    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
