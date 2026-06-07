# Plan A: Extend BiomeDefinition + Populate Vegetation Rates

## Goal
Add per-biome vegetation fields to BiomeDefinition, populated from tung362's original values. Then modify decorate() to use our rates instead of vanilla's.

## Ground Truth
- `decompiled/v7.0/BiomeDecoratorBicBiome.java` — defaults
- `decompiled/v7.0/tungmod2/common/BiomeGen*.java` — per-biome overrides
- `docs/DECORATOR_VALUES_MAPPING.md` — extracted rates (VERIFY against source, do not trust blindly)

## Step 1: Extend BiomeDefinition constructor

File: `src/main/java/com/bicbiomecraft/data/BiomeDefinition.java`

Add fields (with getters):
- `flowersPerChunk` (int, default 2)
- `grassPerChunk` (int, default 1)
- `reedsPerChunk` (int, default 0)
- `waterlilyPerChunk` (int, default 0)
- `deadBushPerChunk` (int, default 0)
- `cactiPerChunk` (int, default 0)
- `bigMushroomsPerChunk` (int, default 0)
- `clayPerChunk` (int, default 1)
- `hasVines` (boolean, default false)

NOTE: `treesPerChunk` and `mushroomsPerChunk` already exist — verify before adding duplicates.

Sentinel values:
- `-999` = skip this decoration entirely (not zero — zero means "use default")
- `-1` = special treesPerChunk trick (vanilla 10% increment makes it occasionally 0→1)

This is a DATA LAYER change — zero MC imports. The constructor already has ~20 params. Consider using a builder pattern or a VegetationProfile sub-object to avoid a 30-param constructor.

## Step 2: Populate all 54 BiomeDefinitions

File: `src/main/java/com/bicbiomecraft/data/BiomeDefinitions.java`

For EACH of the 54 definitions, set vegetation fields to match the original V7.0 class. 

**CRITICAL RULE:** For each definition, open the corresponding `decompiled/v7.0/tungmod2/common/BiomeGen{Name}.java` and read the actual constructor. Do NOT copy from docs/DECORATOR_VALUES_MAPPING.md without verifying. The mapping doc may have errors.

Values not explicitly set in the original class → use BiomeDecoratorBicBiome defaults (flowers=2, grass=1, etc.).

## Step 3: Use our rates in decorate()

File: `src/main/java/com/bicbiomecraft/impl/ParameterizedBiome.java` (1.14.4 workspace)

Current state: `super.decorate()` runs vanilla vegetation, then we add zone-specific stuff on top.

Change to: 
1. Still call `super.decorate()` for NON-vegetation stages (carvers, structures, etc.)
2. For VEGETAL_DECORATION: run our own vegetation placement at our rates INSTEAD of (or in addition to) vanilla's
3. Use vanilla WorldGen classes (WorldGenFlowers, WorldGenReed, WorldGenCactus, etc.) but with OUR counts from BiomeDefinition
4. Preserve existing zone-specific decoration (fire, crystal, mushrooms, trees) on top
5. Add vine generation: if `definition.hasVines()`, place 50 vines at y=64 using vanilla WorldGenVines

Key question to resolve: does `super.decorate()` already place flowers/grass/reeds? If yes, we're DOUBLING vanilla vegetation. We may need to suppress vanilla's vegetation features on our biomes and run our own exclusively. Test both approaches.

## Verification
- Build: `cd /home/eas/BicBiomeCraft-1.14.4-dev && ./build-dev.sh build`
- Launch and create world
- Visit jungle biome: should have 80 trees, 70 reeds, 15 waterlilies, 6 flowers
- Visit swamp: should have -999 flowers (ZERO), 8 mushrooms, 10 reeds, 4 waterlilies
- Visit meadow: should have 9 flowers, 12 grass
- Visit death: should have minimal vegetation
- Data layer must compile standalone: `javac src/main/java/com/bicbiomecraft/data/*.java`

## Files Modified
- `src/main/java/com/bicbiomecraft/data/BiomeDefinition.java` — constructor extension
- `src/main/java/com/bicbiomecraft/data/BiomeDefinitions.java` — all 54 definitions updated
- `src/main/java/com/bicbiomecraft/impl/ParameterizedBiome.java` — decorate() vegetation

## After Completion
Update `docs/UNCOMMITTED_CHANGES_TRACKER.md` with files changed.
Write `AGENT_SUMMARY.md` to workspace.

---

## MANDATORY: Launch Verification
After ALL changes, the agent MUST:
1. Build: `cd /home/eas/BicBiomeCraft-1.14.4-dev && ./build-dev.sh build` — 0 errors
2. Launch: `timeout 120 ./build-dev.sh runClient 2>&1 | tail -30`
3. Verify client reaches main menu (look for sound engine, texture atlas, Realms checker)
4. Kill Minecraft after verification (timeout handles it)
5. If launch fails, fix the issue before reporting completion
