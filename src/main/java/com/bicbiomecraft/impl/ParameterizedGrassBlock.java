package com.bicbiomecraft.impl;

import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * Per-zone tinted grass block for DH (Distant Horizons) compatibility.
 *
 * Vanilla grass_block uses runtime IBlockColor handlers for tinting, but LOD
 * renderers like Distant Horizons don't invoke those handlers -- they use the
 * block's MaterialColor (map color) for LOD rendering. By creating one grass
 * block variant per zone with the correct MaterialColor, DH renders the right
 * color at distance without any runtime handler.
 *
 * Close-up rendering still uses the IBlockColor handler registered in
 * ClientProxy.registerBlockColors() for full-quality tinting.
 *
 * Extends vanilla GrassBlock so spreading, bonemeal, silk-touch, and all other
 * grass behavior works identically.
 */
public class ParameterizedGrassBlock extends GrassBlock {

    private final String zoneName;
    private final int tintColor;

    public ParameterizedGrassBlock(String zoneName, int tintColor) {
        super(Properties.of().mapColor(nearestMaterialColor(tintColor))
            .randomTicks()
            .strength(0.6F)
            .sound(SoundType.GRASS));
        this.zoneName = zoneName;
        this.tintColor = tintColor;
    }

    public int getTintColor() { return tintColor; }

    public String getZoneName() { return zoneName; }

    @Override
    public net.minecraft.network.chat.MutableComponent getName() {
        return net.minecraft.network.chat.Component.translatable("block.bicbiomecraft.tinted_format",
            net.minecraft.network.chat.Component.translatable("color.minecraft." + zoneName),
            net.minecraft.network.chat.Component.translatable("block.minecraft.grass_block"));
    }

    /**
     * Maps a zone tint color to the nearest vanilla MaterialColor constant.
     * MaterialColor is what the map renderer and Distant Horizons use for block colors.
     *
     * Hardcoded mapping for the 8 zone colors (MATERIAL_COLORS is private in 1.18.2):
     *   TUNG    0x99FFFF -> COLOR_CYAN
     *   BLUE    0x0000FF -> COLOR_BLUE
     *   GREEN   0x66CC00 -> COLOR_GREEN
     *   ORANGE  0xFF6600 -> COLOR_ORANGE
     *   PURPLE  0xAA00FF -> COLOR_PURPLE
     *   RED     0x993300 -> TERRACOTTA_RED (closest to dark red-brown)
     *   YELLOW  0xFFFF00 -> COLOR_YELLOW
     *   WHITE   0xBBCCEE -> ICE (pale blue-white)
     */
    private static MapColor nearestMaterialColor(int rgb) {
        switch (rgb) {
            case 0x99FFFF: return MapColor.COLOR_CYAN;
            case 0x0000FF: return MapColor.COLOR_BLUE;
            case 0x66CC00: return MapColor.COLOR_GREEN;
            case 0xFF6600: return MapColor.COLOR_ORANGE;
            case 0xAA00FF: return MapColor.COLOR_PURPLE;
            case 0x993300: return MapColor.TERRACOTTA_RED;
            case 0xFFFF00: return MapColor.COLOR_YELLOW;
            case 0xBBCCEE: return MapColor.ICE;
            default:       return MapColor.GRASS;
        }
    }
}
