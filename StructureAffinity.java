package com.bicbiomecraft.data;

/**
 * Structure types that can spawn in our biomes, mapped to vanilla structure tag filenames.
 *
 * Each constant corresponds to a vanilla {@code data/minecraft/tags/worldgen/biome/has_structure/}
 * JSON file. The tag filename is derived from the enum name: lowercase with underscores.
 *
 * Version-neutral: the data layer defines WHICH structures belong in which BiomeType.
 * The implementation layer (version-specific) generates the actual JSON tag files or
 * injects tags at runtime as appropriate for that MC version's API.
 */
public enum StructureAffinity {
    STRONGHOLD("stronghold"),
    MINESHAFT("mineshaft"),
    JUNGLE_TEMPLE("jungle_temple"),
    SWAMP_HUT("swamp_hut"),
    DESERT_PYRAMID("desert_pyramid"),
    VILLAGE_PLAINS("village_plains"),
    VILLAGE_SAVANNA("village_savanna"),
    VILLAGE_DESERT("village_desert"),
    VILLAGE_SNOWY("village_snowy"),
    PILLAGER_OUTPOST("pillager_outpost"),
    WOODLAND_MANSION("woodland_mansion"),
    IGLOO("igloo"),
    SHIPWRECK_BEACHED("shipwreck_beached"),
    RUINED_PORTAL_STANDARD("ruined_portal_standard"),
    RUINED_PORTAL_JUNGLE("ruined_portal_jungle"),
    RUINED_PORTAL_MOUNTAIN("ruined_portal_mountain"),
    RUINED_PORTAL_DESERT("ruined_portal_desert"),
    RUINED_PORTAL_SWAMP("ruined_portal_swamp");

    private final String tagFilename;

    StructureAffinity(String tagFilename) {
        this.tagFilename = tagFilename;
    }

    /** Returns the vanilla tag filename (without .json extension). */
    public String tagFilename() { return tagFilename; }
}
