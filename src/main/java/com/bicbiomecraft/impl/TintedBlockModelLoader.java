package com.bicbiomecraft.impl;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class TintedBlockModelLoader {
    private final Set<String> handledLogPaths=new HashSet<>();
    private final Set<String> handledLeafPaths=new HashSet<>();
    private final Set<String> handledSaplingPaths=new HashSet<>();
    private final Map<String,TextureConfig> configMap=new HashMap<>();
    private static final Map<String,String[]> VANILLA_TEXTURES=new HashMap<>();
    static { VANILLA_TEXTURES.put("oak",new String[]{"minecraft:blocks/log_oak","minecraft:blocks/log_oak_top","minecraft:blocks/leaves_oak","minecraft:blocks/sapling_oak"});
        VANILLA_TEXTURES.put("birch",new String[]{"minecraft:blocks/log_birch","minecraft:blocks/log_birch_top","minecraft:blocks/leaves_birch","minecraft:blocks/sapling_birch"});
        VANILLA_TEXTURES.put("spruce",new String[]{"minecraft:blocks/log_spruce","minecraft:blocks/log_spruce_top","minecraft:blocks/leaves_spruce","minecraft:blocks/sapling_spruce"});
        VANILLA_TEXTURES.put("acacia",new String[]{"minecraft:blocks/log_acacia","minecraft:blocks/log_acacia_top","minecraft:blocks/leaves_acacia","minecraft:blocks/sapling_acacia"}); }
    private static final String[] TINTED_COLORS={"purple","white","yellow","blue","green","orange","red"};
    private static final String[] VANILLA_TYPES={"birch","spruce","acacia"};
    private static final String[] ALL_TREE_COLORS={"tung","nether","glass","purple","white","yellow","blue","green","orange","red"};
    public TintedBlockModelLoader() {
        for (String c:TINTED_COLORS) for (String t:VANILLA_TYPES) { String[] tex=VANILLA_TEXTURES.get(t);
            configMap.put(c+"_"+t+"_log",new TextureConfig(tex[0],tex[1])); handledLogPaths.add(c+"_"+t+"_log");
            configMap.put(c+"_"+t+"_leaf",new TextureConfig(tex[2],null)); handledLeafPaths.add(c+"_"+t+"_leaf");
            configMap.put(c+"_"+t+"_sapling",new TextureConfig(tex[3],null)); handledSaplingPaths.add(c+"_"+t+"_sapling"); }
        String oakSap=VANILLA_TEXTURES.get("oak")[3];
        for (String c:ALL_TREE_COLORS) { String sp=c+"_sapling"; if(!handledSaplingPaths.contains(sp)){configMap.put(sp,new TextureConfig(oakSap,null));handledSaplingPaths.add(sp);} }
    }
    public void register() { System.out.println("[BicBiomeCraft] TintedBlockModelLoader: using blockstate JSON + IBlockColor tinting (1.18.2)."); }
    private static final class TextureConfig { final String texture1,texture2; TextureConfig(String t1,String t2){this.texture1=t1;this.texture2=t2;} }
}
