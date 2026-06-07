# Plan F: Fix Tree Generator Assignments (F2, F3)

## Goal
Fix BTForest to generate birch trees and TMountain to generate spruce trees.

## Ground Truth
Verify against decompiled source before fixing:
```
decompiled/v7.0/tungmod2/common/BiomeGenTungBTForest.java
decompiled/v7.0/tungmod2/common/BiomeGenTungTMountain.java
```

## F2: TUNG_BTFOREST → birch

### Original
```java
public WorldGenerator a(Random random) {
    if (random.nextInt(1) == 0) return this.Q;  // nextInt(1) ALWAYS returns 0 → always true
    if (random.nextInt(9001) == 0) return this.P; // never reached
    return this.O; // never reached
}
```
this.Q = birch (WorldGenForest). This biome ALWAYS generates birch trees.

### Fix
In BiomeDefinitions.java, set TUNG_BTFOREST's treeGeneratorId to the birch tree definition, or set TreeTypeWeight[] = [birch 1.0].

Also fix TUNG_BTFOREST_HILLS if it exists as a separate definition.

## F3: TUNG_TMOUNTAIN → spruce

### Original
```java
public WorldGenerator a(Random random) {
    if (random.nextInt(3) == 0) return new aba(); // 33% → small spruce (WorldGenTaiga1)
    return new abg(false); // 67% → tall spruce (WorldGenTaiga2)
}
```
Always spruce trees, 33/67 split between small and tall variants.

### Fix
Set TUNG_TMOUNTAIN's TreeTypeWeight[] = [spruce 0.67, small_spruce 0.33] or equivalent.

Note: TreeShape.SPRUCE already exists. Check if we need a SMALL_SPRUCE variant or if the existing SPRUCE shape covers both sizes via height randomization.

Also fix TUNG_TMOUNTAIN_HILLS if it exists.

## Verification
- Visit BTForest biome → ONLY birch trees, no oak
- Visit TMountain biome → ONLY spruce trees, no oak
- Hills variants should match

## Files Modified
- `src/main/java/com/bicbiomecraft/data/BiomeDefinitions.java`
- Possibly `src/main/java/com/bicbiomecraft/data/TreeDefinitions.java` if new tree defs needed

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
