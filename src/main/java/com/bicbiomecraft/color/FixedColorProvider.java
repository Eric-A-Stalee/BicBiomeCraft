package com.bicbiomecraft.color;

import com.bicbiomecraft.api.IColorProvider;

public class FixedColorProvider implements IColorProvider {

    private final int grassColor;
    private final int foliageColor;

    public FixedColorProvider(int grassColor, int foliageColor) {
        this.grassColor = grassColor;
        this.foliageColor = foliageColor;
    }

    public FixedColorProvider(int color) {
        this(color, color);
    }

    @Override
    public int getGrassColor(long worldSeed, int x, int z) {
        return grassColor;
    }

    @Override
    public int getFoliageColor(long worldSeed, int x, int z) {
        return foliageColor;
    }

    @Override
    public boolean isDynamic() {
        return false;
    }
}
