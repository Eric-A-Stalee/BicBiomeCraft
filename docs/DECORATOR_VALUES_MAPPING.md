# V7.0 Biome Decorator Values → Archetype+Zone Mapping

Complete extraction from all 54 V7.0 BiomeGen classes mapped to our archetype+zone system.

## Defaults (BiomeDecoratorBicBiome baseline)

| Field | Default |
|-------|---------|
| treesPerChunk | 0 |
| flowersPerChunk | 2 |
| grassPerChunk | 1 |
| mushroomsPerChunk | 0 |
| reedsPerChunk | 0 |
| clayPerChunk | 1 |
| waterlilyPerChunk | 0 |
| deadBushPerChunk | 0 |
| cactiPerChunk | 0 |
| generateLakes | true |

NOTE: vanilla also adds a fixed +10 reed bonus every chunk regardless of reedsPerChunk.

## Complete Mapping Table

| Original Class | Archetype | Zone/Color | Trees | Flowers | Grass | Mushrooms | Reeds | Clay | Waterlily | DeadBush | Cacti | Custom |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| BiomeGenTung | GRASSLAND | TUNG | 0 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungeadow | MEADOW | TUNG | -1 | 9 | 12 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungSland | GRASSLAND | NETHER | -999 | 3 | -999 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungSeharra | SAVANNA | TUNG | -999 | 1 | 17 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungGHills | HILLS | ORANGE | 0 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungFHills | FOREST | TUNG | 7 | 1 | 5 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungATWoods | FOREST | GREEN | 9 | 2 | 6 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungBTForest | FOREST | PURPLE | 7 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungRainforest | RAINFOREST | PURPLE | 7 | 2 | 4 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungSForest | FOREST | WHITE | 10 | 1 | 4 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungGlass | GLACIER | GLASS | 20 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungFIsland | ISLAND | GREEN | 10 | 2 | 3 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungJungle | JUNGLE | TUNG | 80 | 6 | 20 | 4 | 70 | 4 | 15 | 0 | 0 | — |
| BiomeGenTungGSwamp | SWAMP | GREEN | 2 | -999 | 1 | 8 | 10 | 1 | 4 | 1 | 0 | — |
| BiomeGenTungWland | WASTELAND | YELLOW | 1 | 0 | 1 | 0 | -999 | 1 | 0 | 3 | 0 | — |
| BiomeGenTungDMountain | DESERT_MOUNTAIN | CHROMATIC | 1 | 0 | 1 | 0 | 50 | 1 | 0 | 2 | 10 | — |
| BiomeGenTungTMountain | MOUNTAIN | TUNG | 10 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenTungDeath | DEATH | DEAD | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | — |
| BiomeGenTTungJungle | MEGA_JUNGLE | TUNG | 80 | 6 | 20 | 4 | 70 | 4 | 15 | 0 | 0 | vines(50) |
| BiomeGenTNetherJungle | MEGA_JUNGLE | NETHER | 80 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | vines(50) |
| BiomeGenTGlassJungle | MEGA_JUNGLE | GLASS | 80 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | vines(50) |
| BiomeGenTPurpleJungle | MEGA_JUNGLE | PURPLE | 80 | 10 | 10 | 10 | 10 | 10 | 0 | 0 | 0 | vines(50) |
| BiomeGenSBigJungle | MEGA_JUNGLE | GREEN | 80 | 10 | 10 | 10 | 10 | 10 | 0 | 0 | 0 | — |
| BiomeGenSSnowBigJungle | MEGA_JUNGLE | WHITE | 80 | 10 | 10 | 10 | 10 | 10 | 0 | 0 | 0 | — |
| BiomeGenSAllTrees | ALL_TREES | CHROMATIC | 100 | 10 | 24 | 10 | 70 | 10 | 20 | 0 | 0 | vines(50) |
| BiomeGenBlueGrass | GRASSLAND | BLUE | 14 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenGreenGrass | GRASSLAND | GREEN | 14 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenOrangeGrass | GRASSLAND | ORANGE | 14 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenPurpleGrass | GRASSLAND | PURPLE | 14 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenRedGrass | GRASSLAND | RED | 14 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenYellowGrass | GRASSLAND | YELLOW | 14 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | — |
| BiomeGenBlueJungle | MEGA_JUNGLE | BLUE | 80 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | vines(50) |
| BiomeGenGreenJungle | MEGA_JUNGLE | GREEN(alt) | 80 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | vines(50) |
| BiomeGenOrangeJungle | MEGA_JUNGLE | ORANGE | 80 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | vines(50) |
| BiomeGenPurpleJungle | MEGA_JUNGLE | PURPLE(alt) | 80 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | vines(50) |
| BiomeGenRedJungle | MEGA_JUNGLE | RED | 80 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | vines(50) |
| BiomeGenYellowJungle | MEGA_JUNGLE | YELLOW | 80 | 2 | 1 | 0 | 0 | 1 | 0 | 0 | 0 | vines(50) |
| BiomeGenSYellowForest | FOREST | YELLOW | 10 | 4 | 4 | 3 | 3 | 4 | 0 | 0 | 0 | — |
| BiomeGenSWinter | WINTER | WHITE | 7 | 1 | 2 | 1 | 1 | 2 | 0 | 0 | 0 | — |
| BiomeGenSwamp | SWAMP | WHITE | 2 | -999 | 1 | 8 | 10 | 1 | 4 | 1 | 0 | — |
| All GEOMETRIC_PILLAR (6) | GEOMETRIC_PILLAR | varies | 10 | 4 | 4 | 3 | 3 | 4 | 0 | 0 | 0 | — |
| All GEOMETRIC_TRIANGLE (6) | GEOMETRIC_TRIANGLE | varies | 10 | 4 | 4 | 3 | 3 | 4 | 0 | 0 | 0 | — |

## Pattern Analysis

### ARCHETYPE-DRIVEN (consistent across all zones for a given archetype)

**GEOMETRIC_PILLAR / GEOMETRIC_TRIANGLE** — ALL 12 variants identical:
trees=10, flowers=4, grass=4, mushrooms=3, reeds=3, clay=4

**GRASSLAND color variants** (Blue/Green/Orange/Purple/Red/Yellow) — ALL identical:
trees=14, everything else default

**MEGA_JUNGLE base** — ALL have trees=80, vines=50

### ZONE-DRIVEN

**TUNG zone in jungle** gets high reeds (70) and waterlily (15) — other zones in jungle don't
**Purple/Green/White MEGA_JUNGLE** get elevated everything (flowers=10, grass=10, mushrooms=10, reeds=10, clay=10)
**Simple color jungles** (Blue/Orange/Red/Yellow + Nether/Glass) get minimal: just trees=80, vines, defaults

### COMBINATION-SPECIFIC (unique to one biome)

- DESERT_MOUNTAIN: cacti=10, reeds=50, deadBush=2
- WASTELAND: deadBush=3, reeds=-999 (explicit none)
- ALL_TREES: trees=100, everything maxed
- MEADOW: flowers=9, grass=12 (high vegetation)
- SAVANNA: grass=17, trees=-999 (grassland, no trees)

### Special Values
- `-999` = skip this decoration entirely (NOT zero — zero means use default)
- `-1` = treesPerChunk -1 trick (vanilla's 10% random increment makes it occasionally 0)
- Vines: NOT a decorator field — injected in decorate() override, 50 iterations at y=64

## Recommendation: Where to Put the Data

**BiomeType (archetype defaults):**
- treesPerChunk, flowersPerChunk, grassPerChunk, mushroomsPerChunk
- These are consistent within archetypes

**BiomeDefinition (per-biome overrides):**
- reedsPerChunk, waterlilyPerChunk, cactiPerChunk, deadBushPerChunk, clayPerChunk
- These vary by specific biome definition, not pure archetype

**Decorator logic (code, not data):**
- Vines for jungle archetypes (50 iterations at y=64)
- The fixed +10 reed bonus (always, regardless of reedsPerChunk)
- -999 sentinel handling
