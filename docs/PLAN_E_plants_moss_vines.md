# Plan E: Plants, Moss, and Vines

## Goal
Implement 4 decorative plants, 2 moss blocks, and vine generation for jungle biomes.

## Depends On
Plan A (vegetation rates — plants/moss scatter counts should come from decorator values)

## Ground Truth
Read these before implementing:
```
decompiled/v7.0/tungmod2/common/BlockYamariki.java
decompiled/v7.0/tungmod2/common/Blockhamuraika.java
decompiled/v7.0/tungmod2/common/Blocksajamila.java
decompiled/v7.0/tungmod2/common/Blockreyuki.java
decompiled/v7.0/tungmod2/common/BlockMoss.java
decompiled/v7.0/tungmod2/common/BlockMoss2.java
decompiled/v7.0/tungmod2/common/WorldGenTungMetadata.java
decompiled/v7.0/tungmod2/common/WorldGenTungMoss.java
decompiled/v7.0/tungmod2/common/WorldGenTungMoss2.java
```
Also PoisenFox reference for cleaner code:
```
reference/PoisenFox-1.7.10/src/main/java/com/tung/bicbiomecraft/Yamariki.java
reference/PoisenFox-1.7.10/src/main/java/com/tung/bicbiomecraft/Hamuraika.java
reference/PoisenFox-1.7.10/src/main/java/com/tung/bicbiomecraft/Sajamila.java
reference/PoisenFox-1.7.10/src/main/java/com/tung/bicbiomecraft/Reyuki.java
```

## Plants: Yamariki, Hamuraika, Sajamila, Reyuki

### Behavior (VERIFY)
- All extend BlockBush
- Mechanically identical (only texture differs)
- Can place on: grass, dirt, farmland, AND all colored grass variants
- Zero hardness, grass step sound
- Cross-shaped render (like vanilla flowers)
- Reyuki crafts into 5 dye colors

### Implementation
- One `ParameterizedPlantBlock` class with a plant name/texture field, OR 4 simple block registrations
- Register in ModBlocks with textures: yamariki.png, hamuraika.png, sajamila.png, reyuki.png
- Block models: cross shape (can use TintedBlockModelLoader cross model approach, or static JSON)
- Add reyuki dye recipes: 5 shapeless recipes → different dye colors (read mod_tung.java lines 640-644 for exact mappings)

### WorldGen
- Read WorldGenTungMetadata to understand scatter algorithm
- 10 total plant attempts per chunk across all mod biomes
- Place in VEGETAL_DECORATION stage
- Surface check: only on grass/dirt/colored grass

## Moss: BlockMoss, BlockMoss2

### Behavior (VERIFY)
- Two rotated variants (one wide in X, one wide in Z)
- Shade-seeking: melts/breaks in light level > 11
- Places only on vanilla grass/dirt (NOT mod colored grass)
- Random tick checks light → removes self if too bright

### Implementation
- Two blocks with random tick behavior
- Register in ModBlocks
- Textures: rename image_part_177.png → moss.png, image_part_178.png → moss2.png
- Block models: cross or flat depending on original render type

### WorldGen
- Read WorldGenTungMoss/WorldGenTungMoss2
- 6+4 attempts per chunk (10 combined)
- Place in shaded locations
- XZ offset ±8, Y offset ±4 from surface

## Vines

### Behavior
- Uses VANILLA vine block (not custom)
- Jungle archetypes get 50 vine placements at y=64
- Called in decorate() override after base decoration

### Implementation
- In ParameterizedBiome.decorate(): if archetype is JUNGLE/MEGA_JUNGLE/ALL_TREES, place 50 vines
- Use vanilla WorldGenVines or equivalent for the MC version
- Already have `hasVines` field from Plan A — use that flag

## Verification
- Explore world: plants scattered throughout mod biomes
- Break plant → drops item
- Craft reyuki → correct dye output
- Moss appears in shaded areas (under trees, overhangs)
- Moss breaks when exposed to bright light (break a tree above it?)
- Jungle biomes have hanging vines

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
