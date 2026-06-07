# Audit: mc/1.15.2 vs mc/1.14.4

Systematic comparison of the 1.15.2 forward port against the known-good 1.14.4 branch.
Identifies missing/broken features causing the reported visual and behavioral issues.

---

## CRITICAL Issues (breaks gameplay/worldgen)

### 1. ZoneType missing cloud attempt fields (data-driven -> hardcoded)
**File:** `src/main/java/com/bicbiomecraft/data/ZoneType.java`
**Severity:** CRITICAL
**Symptom:** Cloud textures not loading / clouds not generating correctly

On 1.14.4, ZoneType has 4 cloud attempt fields per enum constant:
```java
TUNG("Tung", ..., 0x99FFFF, 1, 0, 1, 0),  // tclAttempts=1, ptclAttempts=0, ttpclAttempts=1, trclAttempts=0
GLASS("Glass", ..., 0xCCFFFF, 0, 1, 0, 0),  // ptclAttempts=1
NETHER("Nether", ..., 0xFF4400, 0, 0, 0, 1),  // trclAttempts=1
```

On 1.15.2, these fields are MISSING. ZoneType has only 8 constructor params (no cloud fields).
Instead, ParameterizedBiome uses LOCAL HELPER METHODS with WRONG VALUES:
- `getCloudTCLAttempts()` - only returns 1 for TUNG (correct)
- `getCloudPTCLAttempts()` - returns 1 for GLASS/GLASS_HYBRID (should be from data)
- `getCloudTTPCLAttempts()` - returns 1 for TUNG only (correct value per 1.14.4 data)
- `getCloudTRCLAttempts()` - returns 1 for NETHER/NETHER_HYBRID (correct value per 1.14.4 data)

The values happen to match the 1.14.4 data for the zones listed, BUT:
- The 1.14.4 approach calls `chunkZone.tclAttempts()` etc. directly from the data layer
- The 1.15.2 approach uses switch statements in ParameterizedBiome that duplicate/hardcode the data
- This is an architectural regression that will drift if zone data changes

**Impact:** Cloud generation logic IS functionally equivalent, but cloud textures may fail to load due to missing blockstate model references (see below).

**Fix:** Mechanical - restore the 4 cloud fields to ZoneType enum, call zone.tclAttempts() etc. instead of local helper methods.

---

### 2. Foliage color NOT overridden (white zone trees show BLUE grass)
**File:** `src/main/java/com/bicbiomecraft/impl/ParameterizedBiome.java` lines 590-611
**Severity:** CRITICAL
**Symptom:** White trees in white zone but BLUE grass

On 1.14.4:
```java
@Override
@OnlyIn(Dist.CLIENT)
public int getFoliageColor(BlockPos pos) {
    // Full zone-aware foliage color logic
}
```

On 1.15.2:
```java
// NOT an @Override - renamed to getZoneFoliageColor() as a "utility"
@OnlyIn(Dist.CLIENT)
public int getZoneFoliageColor(double posX, double posZ) {
    // Same logic, but NEVER CALLED by vanilla
}
```

The comment says "1.15.2: getFoliageColor() has no per-position overload." BUT in 1.15.2, the actual override signature IS `getFoliageColor(double posX, double posZ)` - same as `getGrassColor(double, double)` which IS correctly overridden. The foliage color method was renamed instead of adapted.

Additionally, the `getGrassColor` override on 1.15.2 takes `(double posX, double posZ)` which IS the correct 1.15.2 signature. But for foliage, the method was NOT overridden at all. Vanilla will fall through to the base Biome.getFoliageColor() which returns a temperature/humidity-based color, NOT the zone color.

**Impact:** All foliage (leaves) renders with vanilla biome colors instead of zone colors. In a WHITE zone, trees get white logs (correct, from block tint) but grass/foliage uses the wrong color from the vanilla temperature map. This directly explains "white trees but BLUE grass."

**Fix:** Mechanical - rename `getZoneFoliageColor` back to `getFoliageColor`, add `@Override`. The signature `int getFoliageColor(double posX, double posZ)` is correct for 1.15.2.

---

### 3. Flowers/reeds placed at random Y instead of heightmap
**File:** `src/main/java/com/bicbiomecraft/impl/ParameterizedBiome.java` (generateVegetation)
**Severity:** CRITICAL
**Symptom:** Terrain gen seems weaker/tamer; vegetation invisible (placed underground)

On 1.14.4, flowers use HEIGHTMAP:
```java
int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
```

On 1.15.2, flowers use RANDOM Y:
```java
int y = random.nextInt(128);
```

This affects:
- Flowers (line 1331-1332): `int y = random.nextInt(128)` instead of heightmap
- Reeds main loop (line 1484): `int y = random.nextInt(128)` instead of heightmap

The 1.14.4 flower code uses heightmap for the Y coordinate, placing flowers ON the surface where they're visible. The 1.15.2 port uses `random.nextInt(128)` which means flowers are placed at random depths in the underground where they fail placement checks or are invisible.

Dead bushes (line 1393) also use `int y = random.nextInt(128)` on 1.15.2 vs heightmap on 1.14.4.

Note: The tall grass section (line 1372) correctly uses heightmap on BOTH versions. The reeds bonus +10 section also correctly uses `random.nextInt(128)` on both versions (matching V7.0 behavior for the bonus reeds).

**Impact:** Most flowers, dead bushes, and primary reeds never appear on the surface. The world looks barren/tamer.

**Fix:** Mechanical - change flowers (line 1331-1332), dead bushes (line 1393), and reeds main loop (line 1484) to use `iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z)` matching 1.14.4.

---

### 4. Missing moss textures, blockstate/model JSONs on 1.15.2
**File:** Resources directory
**Severity:** CRITICAL
**Symptom:** Moss textures not loading; custom grass block textures appear wrong

On BOTH branches, `ModBlocks.get("bicbiome:tung_grass")` returns null and falls back to `Blocks.GRASS_BLOCK`. The tung_grass/tung_dirt blocks are NOT registered in ModBlocks -- this is by design (zone surface uses vanilla grass_block + zone color tinting via getGrassColor/getFoliageColor).

However, on 1.15.2:
- NO moss textures exist (1.14.4 has `textures/blocks/moss.png` and `textures/blocks/moss2.png`)
- NO moss blockstate JSONs exist (1.14.4 has `blockstates/moss.json` and `blockstates/moss2.json`)
- NO moss model JSONs exist (1.14.4 has `models/block/moss.json`, `models/block/moss2.json`, `models/item/moss.json`, `models/item/moss2.json`)
- NO plant blockstate JSONs for hamuraika/sajamila/reyuki (1.14.4 has all three)
- 1.14.4 also has yamariki.json blockstate which exists on 1.15.2

Note: The texture PNGs for hamuraika, sajamila, reyuki DO exist on 1.15.2 under `textures/block/` but their blockstate/model JSONs are MISSING.

The "custom grass block textures not loading" is actually Issue #2 (foliage color override missing) -- the grass itself renders correctly via getGrassColor() override, but leaves/foliage does not match because getFoliageColor is not overridden.

**Impact:** Moss blocks render as pink/black missing texture. Plant blocks (hamuraika, sajamila, reyuki) have no model definition so they also render incorrectly.

**Fix:** Copy from 1.14.4 (adapting `textures/blocks/` to `textures/block/`):
- Moss textures: `moss.png`, `moss2.png`
- Moss blockstate/model JSONs
- Plant blockstate/model JSONs for hamuraika, sajamila, reyuki
- Plant loot table JSONs

---

## HIGH Issues (visible bug, affects appearance)

### 5. getSkyColorByTemp removed without equivalent
**File:** `src/main/java/com/bicbiomecraft/impl/ParameterizedBiome.java` line 555
**Severity:** HIGH
**Symptom:** No zone-based sky color variation

On 1.14.4:
```java
@Override
public int getSkyColorByTemp(float temp) {
    // Full zone-aware sky color with client-side player position lookup
}
```

On 1.15.2: Comment says "getSkyColorByTemp removed in 1.15.2" and the method is gone entirely. No replacement was implemented.

In 1.15.2, sky color can be set via `Biome.Builder` but that's a static value. Zone-based dynamic sky color requires a different approach (possibly an event handler or mixin to the sky rendering).

**Impact:** Sky is always the same color regardless of zone. Loses the red-sky-in-nether-zone, purple-sky-in-purple-zone effect.

**Fix:** Needs API adaptation - investigate 1.15.2's sky color rendering path for a hook point.

---

### 6. Missing blockstate/model JSONs for moss and plant blocks
**File:** Resources: `assets/bicbiomecraft/blockstates/`
**Severity:** HIGH
**Symptom:** Moss textures not loading, plants possibly missing

No blockstate JSONs exist for:
- `moss.json` / `moss2.json` (or whatever the registry names are)
- `yamariki.json` / `hamuraika.json` / `sajamila.json` / `reyuki.json` (plant blocks)

The texture PNGs exist (`yamariki.png`, `hamuraika.png`, `sajamila.png`, `reyuki.png`) but without blockstate JSONs pointing to them, the blocks render as missing texture.

**Impact:** All moss and plant blocks render as pink/black error texture or are invisible.

**Fix:** Mechanical - create blockstate JSONs and block model JSONs for these blocks matching the pattern from 1.14.4.

---

### 7. Cloud block texture path uses "block/" but models may reference "blocks/"
**File:** `src/main/java/com/bicbiomecraft/impl/TintedBlockModelLoader.java` line 139
**Severity:** HIGH (if clouds don't render)
**Symptom:** Cloud textures not loading

On 1.14.4: `"bicbiomecraft:blocks/huge_" + color + "_sapling"` (plural "blocks/")
On 1.15.2: `"bicbiomecraft:block/huge_" + color + "_sapling"` (singular "block/")

The 1.15.2 version correctly uses "block/" (which is the 1.13+ convention for the textures folder path). The texture files exist at `textures/block/cloud.png`, `textures/block/cloudred.png`, `textures/block/cloudpendulum.png`.

Cloud blockstate JSONs exist (`cloud.json`, `cloud_pendulum.json`, `cloud_red.json`). However, the cloud blocks also need proper `models/block/` JSON files that reference these textures. Need to verify these model JSONs exist and have correct paths.

**Fix:** Verify the cloud model JSONs exist and reference `bicbiomecraft:block/cloud` etc. If missing, create them.

---

## MEDIUM Issues (functional but degraded)

### 8. Cloud attempt values duplicated in local methods instead of data layer
**File:** `src/main/java/com/bicbiomecraft/impl/ParameterizedBiome.java` lines 2174-2222
**Severity:** MEDIUM
**Symptom:** Cloud generation works but architecture is degraded

The 1.15.2 version has 4 local `getCloudXXXAttempts(ZoneType)` methods with hardcoded switch statements instead of reading from ZoneType's data fields. The FUNCTIONAL values are correct (TUNG=1 TCL + 1 TTPCL, GLASS=1 PTCL, NETHER=1 TRCL) but they're duplicated from the data layer.

**Fix:** Restore cloud fields to ZoneType and use data-driven approach from 1.14.4.

---

### 9. RenderType registration exists but may be incomplete
**File:** `src/main/java/com/bicbiomecraft/impl/ClientProxy.java` lines 84-106
**Severity:** MEDIUM

The 1.15.2 ClientProxy correctly registers:
- Leaves -> `RenderType.getCutoutMipped()`
- Saplings -> `RenderType.getCutout()`
- Clouds -> `RenderType.getTranslucent()`

This is a 1.15.2 requirement (blocks render as solid by default). BUT if plant/moss blocks aren't included in this registration, they'll render as solid cubes instead of cross models.

**Fix:** Verify plant and moss blocks have `RenderType.getCutout()` registration in ClientProxy.

---

### 10. BiomeProvider.getBiome() -> getNoiseBiome() correctly adapted
**File:** `src/main/java/com/bicbiomecraft/impl/ZoneStorage.java` line 223
**Severity:** MEDIUM (correctly adapted, noting for reference)

ZoneStorage.findNeighborZone() correctly uses:
```java
Biome biome = biomeProvider.getNoiseBiome(blockX >> 2, 0, blockZ >> 2);
```
instead of the 1.14.4:
```java
Biome biome = biomeProvider.getBiome((cx + dx) * 16 + 8, (cz + dz) * 16 + 8);
```

This is a CORRECT adaptation for 1.15.2's changed BiomeProvider API. No fix needed.

---

## LOW Issues (cosmetic/polish)

### 11. IEnviromentBlockReader -> ILightReader correctly adapted
**File:** `src/main/java/com/bicbiomecraft/impl/ClientProxy.java`
**Severity:** LOW (correctly adapted)

The 1.15.2 port correctly uses `net.minecraft.world.ILightReader` instead of 1.14.4's `net.minecraft.world.IEnviromentBlockReader` for block color handlers. No fix needed.

### 12. BigMushroomFeatureConfig constructor change correctly adapted
**File:** `src/main/java/com/bicbiomecraft/impl/ParameterizedBiome.java`
**Severity:** LOW (correctly adapted)

1.14.4: `new BigMushroomFeatureConfig(false)`
1.15.2: `new BigMushroomFeatureConfig(SimpleBlockStateProvider, SimpleBlockStateProvider, int)`

Correctly adapted with proper block state providers and foliage radius. No fix needed.

### 13. Structure registration correctly adapted
**File:** `src/main/java/com/bicbiomecraft/impl/ParameterizedBiome.java` lines 243-275
**Severity:** LOW (correctly adapted)

1.14.4: `this.addStructure(Feature.JUNGLE_TEMPLE, IFeatureConfig.NO_FEATURE_CONFIG)`
1.15.2: `this.addStructure(Feature.JUNGLE_TEMPLE.withConfiguration(IFeatureConfig.NO_FEATURE_CONFIG))`

The `.withConfiguration()` call is the correct 1.15.2 pattern. No fix needed.

---

## Summary of Required Fixes

| # | Issue | Severity | Fix Type |
|---|-------|----------|----------|
| 1 | ZoneType missing cloud data fields | CRITICAL | Mechanical |
| 2 | Foliage color not overridden (white zone = blue grass) | CRITICAL | Mechanical |
| 3 | Flowers/reeds at random Y not heightmap | CRITICAL | Mechanical |
| 4 | Missing tung_grass/tung_dirt/moss textures & JSONs | CRITICAL | Copy from 1.14.4 |
| 5 | getSkyColorByTemp removed without replacement | HIGH | Needs research |
| 6 | Missing moss/plant blockstate JSONs | HIGH | Copy from 1.14.4 |
| 7 | Cloud model JSONs may be missing | HIGH | Verify/create |
| 8 | Cloud attempts hardcoded vs data-driven | MEDIUM | Mechanical |
| 9 | Plant/moss RenderType registration may be missing | MEDIUM | Verify/add |

### Root Cause of Reported Issues:
- **"White trees in white zone but BLUE grass"** -> Issue #2 (foliage color override missing). getGrassColor() IS overridden and returns zone color correctly for GRASS blocks. But getFoliageColor() is NOT overridden, so leaf blocks and foliage use vanilla temperature-based colors (greenish-blue) instead of zone white (0xBBCCEE). The user sees white tree trunks (correct, from tint) but wrong-colored foliage.
- **"No huge/massive trees spawning"** -> NOT found in code audit. hugeTreeChance logic is IDENTICAL on both branches. FOREST has hugeTreeChance=15, ALL_TREES has 5, MEGA_JUNGLE has 5. The 1-in-N chance is working but may be less visible without proper foliage colors. Verify in-game that the getHugeVariant() path actually triggers.
- **"Terrain gen seems weaker/tamer"** -> Issue #3 (flowers/reeds/dead bushes at random Y = placed underground, invisible). Combined with missing foliage colors making the landscape look flat/wrong.
- **"Cloud textures not loading"** -> Issue #7 (verify cloud model JSONs reference correct texture paths). The cloud blockstate JSONs DO exist on 1.15.2. The textures also exist. The issue may be the model JSON referencing wrong path, or missing model JSON entirely.
- **"Moss textures not loading"** -> Issue #4 + #6 (moss texture PNGs missing from 1.15.2, plus no blockstate/model JSONs)
- **"Custom grass block textures not loading"** -> Issue #2 (foliage color not zone-aware). The ground IS vanilla grass_block on both branches -- the "custom" appearance comes from getGrassColor()/getFoliageColor() overrides applying zone color. Since getFoliageColor() is broken, everything looks wrong.
