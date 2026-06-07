# Plan C: Expand Multi-Tree Support

## Goal
Apply correct tree generator selection to ALL biomes that need it. Fix cross-color tree mapping.

## Depends On
Plan B (huge saplings — some biomes mix huge trees into their rotation)

## Ground Truth
Read the tree generator method `a(Random)` in each BiomeGen class:
- `decompiled/v7.0/tungmod2/common/BiomeGen*.java`
- `docs/BIOME_FIDELITY_CROSSREF.md` section on tree generators (VERIFY against source)

## Cross-Color Tree Mapping (from original — VERIFY each one)

| Biome Color | Tree Generator Used | Tree Color |
|---|---|---|
| Blue (BlueGrass, BlueJungle) | WorldGenWhiteShrub / worldGenTWhiteTree | WHITE trees |
| Green (GreenGrass, GreenJungle) | WorldGenYellowShrub | YELLOW trees |
| Orange (OrangeGrass, OrangeJungle) | WorldGenNetherShrub | NETHER trees |
| Red (RedGrass, RedJungle) | WorldGenNetherShrub | NETHER trees |
| Purple (PurpleGrass, PurpleJungle) | WorldGenPurpleShrub / worldGenTPurpleTree | PURPLE trees |
| Yellow (YellowGrass, YellowJungle) | WorldGenYellowShrub | YELLOW trees |

This means our zone system's tree-color mapping needs adjustment. Currently blue zones get blue-tinted trees. The original gave blue zones WHITE trees.

## Biomes Needing Multi-Tree or Specific-Tree Fixes

| Biome | Original Tree Selection | Our Current | Fix Needed |
|---|---|---|---|
| BTForest | always birch (nextInt(1)==0) | null (oak) | Set to birch |
| TMountain | 33% small spruce, 67% tall spruce | null (oak) | Set to spruce weights |
| Swamp/GSwamp | always swamp tree (this.R) | null (oak) | Set to swamp |
| TungJungle | swamp 50%, big oak 50%, small oak fallback | null (oak) | Set weighted mix |
| TTungJungle | swamp 50%, huge tung, small oak | null (oak) | Set weighted mix |
| AllTrees | 8-way mix of all types | weighted mix (existing) | Verify matches original |
| BigJungle | always huge jungle | null (oak) | Set to huge jungle |
| SnowBigJungle | always huge jungle | null (oak) | Set to huge jungle |
| DMountain | always purple tree | yellow_tree | Fix to purple |

## Implementation

### Existing Mechanism
BiomeType already has `treeTypeWeights` (TreeTypeWeight[]). Currently used for:
- FOREST: [oak 0.70, birch 0.30]
- HILLS/MOUNTAIN: [spruce 0.67, oak 0.33]
- SAVANNA: [acacia 1.0]
- ALL_TREES: [all types mixed]

### What Needs Adding/Fixing
- SWAMP: [swamp 1.0] — new tree shape SWAMP needed?
- JUNGLE: weighted mix of swamp + big + small
- MEGA_JUNGLE: per-color variant (TTungJungle different from TNetherJungle)
- Per-BiomeDefinition tree override (some definitions need different trees than their archetype default)

### Cross-Color Mapping
The zone-to-tree-color mapping in ParameterizedBiome needs updating:
- Currently: zone color → same color tree
- Original: zone color → specific OTHER color tree (Blue→White, Green→Yellow, etc.)
- This could be a field on ZoneType: `treeFamily()` or `defaultTreeColor()`

### Data Layer Changes
- Possibly add `treeTypeWeights` override to BiomeDefinition (for definitions that differ from their archetype)
- Add cross-color tree mapping to ZoneType or as a lookup table

## Verification
- Visit BTForest → only birch trees
- Visit TMountain → only spruce trees
- Visit Swamp → swamp trees with vines
- Visit Jungle → mixed canopy
- Visit Blue Grassland → WHITE trees (not blue)
- Visit Orange Grassland → NETHER trees (not orange)

## After Completion
Update `docs/UNCOMMITTED_CHANGES_TRACKER.md`.

---

## MANDATORY: Launch Verification
After ALL changes, the agent MUST:
1. Build: `cd /home/eas/BicBiomeCraft-1.14.4-dev && ./build-dev.sh build` — 0 errors
2. Launch: `timeout 120 ./build-dev.sh runClient 2>&1 | tail -30`
3. Verify client reaches main menu (look for sound engine, texture atlas, Realms checker)
4. Kill Minecraft after verification (timeout handles it)
5. If launch fails, fix the issue before reporting completion
