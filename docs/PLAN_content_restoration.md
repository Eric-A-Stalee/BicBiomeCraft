# Content Restoration Plans

Separate from the migration plan. Each plan is for a specific agent or agent chain.
All work starts on 1.14.4, propagates forward only after verified working.

**Ground truth sources:**
- `decompiled/v7.0/tungmod2/common/mod_tung.java` lines 221-275 (block registry)
- `decompiled/v7.0/BiomeDecoratorBicBiome.java` (decorator defaults + flow)
- `decompiled/v7.0/tungmod2/common/BiomeGen*.java` (54 biome classes — per-biome overrides)
- `docs/BIOME_FIDELITY_CROSSREF.md` (cross-reference of original vs rebuild)
- `docs/DECORATOR_VALUES_MAPPING.md` (per-biome vegetation rates)
- `docs/V7_MISSING_CONTENT_ANALYSIS.md` (missing content deep analysis)

**Data layer rule:** Changes to `src/main/java/com/bicbiomecraft/data/` affect ALL versions. Design carefully.

---

## Plan A: Extend BiomeDefinition + Populate Vegetation Rates

### Goal
Add per-biome vegetation fields to BiomeDefinition, populated from tung362's original values.

### Step 1: Extend BiomeDefinition constructor
Add fields to BiomeDefinition.java (data layer):
- `flowersPerChunk` (int)
- `grassPerChunk` (int)
- `reedsPerChunk` (int)
- `waterlilyPerChunk` (int)
- `deadBushPerChunk` (int)
- `cactiPerChunk` (int)
- `mushroomsPerChunk` (int) — NOTE: we already have this? Verify.
- `clayPerChunk` (int)
- `bigMushroomsPerChunk` (int)
- `hasVines` (boolean) — jungle biomes get 50 vine placements

Add getter methods for each. Default values should match BiomeDecoratorBicBiome defaults:
flowers=2, grass=1, reeds=0, waterlily=0, deadBush=0, cacti=0, mushrooms=0, clay=1, bigMushrooms=0, vines=false.

Consider: use -1 as "use default" sentinel vs explicit defaults. The original used -999 as "skip entirely."

### Step 2: Populate all 54 BiomeDefinitions
Using the values from `docs/DECORATOR_VALUES_MAPPING.md`, update every BiomeDefinition constructor call with the correct per-biome values. 

**CRITICAL:** Verify EACH value against the actual decompiled source at `decompiled/v7.0/tungmod2/common/BiomeGen{Name}.java`. Do NOT trust the mapping doc blindly — read the original class constructor and confirm each field.

Values that are "-" (not set) in the original → use BiomeDecoratorBicBiome default.
Values that are -999 → preserve as -999 (means "skip entirely").
Values that are -1 → preserve as -1 (vanilla's 10% increment trick for treesPerChunk).

### Step 3: Use our rates in decorate()
Modify ParameterizedBiome.decorate() on 1.14.4 to:
1. Still call `super.decorate()` for non-vegetation stages
2. For VEGETAL_DECORATION: suppress vanilla's vegetation and run our own at the rates from BiomeDefinition
3. Use vanilla's WorldGenFlowers, WorldGenReed, WorldGenCactus etc. but with OUR counts
4. Preserve zone-specific decoration (fire, crystal, mushrooms) on top
5. Add vine generation for biomes where `hasVines=true` (50 placements at y=64)

### Verification
- Build: `cd /home/eas/BicBiomeCraft-1.14.4-dev && ./build-dev.sh build`
- Launch and verify: compare vegetation density in different biome types vs original
- Check: jungle has 80 trees + 70 reeds + 15 waterlilies? Swamp has -999 flowers (none)?
- Data layer must still compile standalone with zero MC imports

### Files Modified
- `src/main/java/com/bicbiomecraft/data/BiomeDefinition.java` — constructor extension
- `src/main/java/com/bicbiomecraft/data/BiomeDefinitions.java` — all 54 definitions updated
- `src/main/java/com/bicbiomecraft/impl/ParameterizedBiome.java` — decorate() vegetation override

---

## Plan B: Implement Huge Saplings

### Goal
Add 6 huge sapling block types that grow into huge trees on single-block placement.

### Reference
- `decompiled/v7.0/tungmod2/common/BlockHugeTungSapling.java` (and 5 others)
- `decompiled/v7.0/tungmod2/common/mod_tung.java` lines 242-247 (registration)

### Behavior (from V7_MISSING_CONTENT_ANALYSIS.md — VERIFY against decompiled source)
- Extend BlockBush (like normal saplings)
- Single block placement (NOT 2x2)
- Two-stage growth: metadata bit 3 flag, then grow on second 1-in-7 tick
- Trees 10-100 blocks tall (10 + random.nextInt(60) height parameter)
- Obtained from leaf drops: when a leaf drops a sapling, 10% chance it's huge instead of normal
- Each family has matching huge sapling: tung, nether, glass, purple, white, yellow
- Textures: image_part_001 through image_part_005 + hugeyellowsapling.png (sprite indices 0-5)

### Implementation
Options:
1. Extend ParameterizedSaplingBlock with a `huge` flag
2. Create separate HugeSaplingBlock class
3. Add huge variant data to TreeDefinition

Prefer option 1 — ParameterizedSaplingBlock already handles growth, just needs huge tree gen path.

### Changes needed
- Data: possibly add `hugeSaplingBlockId` to TreeDefinition, or `isHuge` field
- Impl: ParameterizedSaplingBlock growth → call ParameterizedTreeGenerator with HUGE shape
- Impl: ParameterizedLeafBlock drop → 10% chance huge sapling instead of normal
- Impl: ModBlocks — register 6 huge sapling blocks
- Resources: rename image_part_001-005 + hugeyellowsapling to proper names, create blockstate/model JSONs or add to dynamic loader

### Verification
- Place huge sapling, bonemeal → grows into 10-100 block tall tree
- Break leaves → occasionally drops huge sapling (10% of sapling drops)
- Each family's huge sapling grows with correct log/leaf blocks

---

## Plan C: Expand Multi-Tree Support

### Goal
Apply TreeTypeWeight[] to all biomes that need multi-tree selection, not just the ones currently using it.

### Depends on
Plan B (huge saplings must exist first — some biomes mix huge trees into their rotation)

### Reference
Cross-color tree mapping from original:
- Blue biomes → White tree generators (shrub + normal)
- Green biomes → Yellow tree generators
- Orange/Red biomes → Nether tree generators
- Swamp → always swamp tree (this.R)
- TungJungle → swamp(50%) / big oak(50%) / small oak(fallback)
- BTForest → always birch
- TMountain → spruce 33% / tall spruce 67%
- AllTrees → 8-way mix of all types
- BigJungle → always huge jungle
- SnowBigJungle → always huge jungle

### Implementation
- Review BiomeType.treeTypeWeights for each archetype
- Add/fix entries for: FOREST (birch variant), MOUNTAIN (spruce), SWAMP (swamp tree), JUNGLE (swamp/big/small mix), MEGA_JUNGLE variants
- The cross-color mapping (Blue→White trees) may need to be encoded in ZoneType or as a zone-to-tree-family override

### Verification
- Generate worlds, visit each biome type, verify tree shapes match original
- BTForest should have ONLY birch
- Mountains should have spruce
- Jungles should have the swamp/big/small mix

---

## Plan D: Cloud System Deep Investigation + Implementation

### Goal
First: deeply understand the cloud block behavior and worldgen from original source.
Then: implement cloud blocks and worldgen for geometric biomes.

### Phase 1: Investigation
Read thoroughly:
- `decompiled/v7.0/tungmod2/common/BlockCL.java` — cloud block behavior
- `decompiled/v7.0/tungmod2/common/BlockRCL.java` — red cloud
- `decompiled/v7.0/tungmod2/common/BlockPCL.java` — pendulum cloud (entity push)
- `decompiled/v7.0/tungmod2/common/WorldGenTTPCL.java` — cloud generation algorithm
- `decompiled/v7.0/tungmod2/common/WorldGenTRCL.java` — red cloud generation
- ALL geometric BiomeGen classes to find WHERE cloud gen is actually called (it's NOT in BiomeDecoratorBicBiome — find the actual invocation)
- CloudHuge and CloudRedHuge classes for the 5x1x5 variant behavior

Document:
- Exact block properties (material, light, opacity, collision, entity interaction)
- Exact worldgen algorithm (shapes, heights, density, biome conditions)
- How entity push works (motionY += 1.0 for pendulum)
- Light-based melting mechanics
- Which geometric biomes get which cloud types

### Phase 2: Implementation
- Register 3 cloud block types (CL, RCL, PCL) — can be parameterized or separate classes
- CL: semi-transparent, cloth material, light level 3
- RCL: same but red texture
- PCL: bounces entities upward on walk
- Register worldgen Feature for cloud placement
- Wire into geometric biome decoration
- Textures: cloud.png, cloudred.png, cloudpendulum.png (already exist)

### Verification
- Find geometric biome in world
- Verify cloud blocks generate in correct shapes
- Walk on clouds — verify entity push for PCL
- Verify light-based melting if applicable

---

## Plan E: Plants, Moss, and Vines

### Goal
Implement decorative plants (4 types), moss (2 types), and vine generation.

### Plants: Yamariki, Hamuraika, Sajamila, Reyuki
- All extend BlockBush, mechanically identical
- Can place on: grass, dirt, farmland, colored grass blocks
- Generated globally in all biomes, 10 total attempts per chunk
- Reyuki crafts into 5 dye colors (recipes)
- Textures: yamariki.png, hamuraika.png, sajamila.png, reyuki.png (already exist)

### Implementation
- Could be 4 separate simple blocks, or one ParameterizedPlantBlock with variant
- Register blocks + items
- Add WorldGen scatter Feature (10 per chunk in all mod biomes)
- Add reyuki→dye recipes (5 colors)
- Block models: cross shape (like saplings)

### Moss: BlockMoss, BlockMoss2
- Two rotated variants
- Shade-seeking: melts in light > 11 (opposite of plants)
- Places only on vanilla grass/dirt, not mod grass
- 6+4 attempts per chunk globally
- Textures: image_part_177.png, image_part_178.png (rename to moss.png, moss2.png)

### Implementation
- Two blocks with random tick checking light level
- WorldGen scatter Feature (10 per chunk combined)

### Vines
- NOT a new block — uses vanilla vine block
- Jungle archetypes get 50 vine placements at y=64 during decoration
- Wire into decorate() based on BiomeType being JUNGLE/MEGA_JUNGLE/ALL_TREES

### Verification
- Explore different biomes, verify plants scattered
- Check moss spawns in shaded areas
- Jungle biomes should have hanging vines

---

## Plan F2-F3: Fix Tree Generator Assignments

### Goal
Fix BTForest to generate birch trees and TMountain to generate spruce trees.

### F2: TUNG_BTFOREST → birch
Original: `nextInt(1)==0` always returns this.Q (birch/WorldGenForest).
Fix: Set treeGeneratorId to birch tree definition, or add birch to TreeTypeWeight[] with weight 1.0.

### F3: TUNG_TMOUNTAIN → spruce
Original: 33% WorldGenTaiga1 (small spruce), 67% WorldGenTaiga2 (tall spruce).
Fix: Set TreeTypeWeight[] = [spruce 0.67, small_spruce 0.33] or equivalent.

### Also fix associated hills variants
If TUNG_BTFOREST_HILLS and TUNG_TMOUNTAIN_HILLS exist, apply same fix.

### Verification
- Visit BTForest biome → only birch trees
- Visit TMountain biome → only spruce trees

---

## Plan G: Fix Death/Nether Spawn Weights

### Goal
Fix DEATH_MONSTERS to match original spawn weights and add missing Blaze.

### Original (from BiomeGenTungDeath decompiled source — VERIFY):
```
PigZombie: weight 30, min 4, max 4
Ghast: weight 30, min 4, max 4
MagmaCube: weight 5, min 4, max 4
TungMonster: weight 1, min 4, max 4
SoulEater: weight 1, min 4, max 4
Blaze: weight 30, min 4, max 4
```

### Current (from BiomeDefinitions.java):
```
PigZombie: 5, 4, 4
Ghast: 5, 4, 4
MagmaCube: 2, 4, 4
SoulEater: 2, 4, 4
TungMonster: 2, 4, 4
(no Blaze)
```

### Fix
Update DEATH_MONSTERS in BiomeDefinitions.java. Add Blaze entry.

**VERIFY the entity class mapping first**: the obfuscated classes pp/pt/pr/pj need to be confirmed as PigZombie/Ghast/MagmaCube/Blaze. The agent had moderate confidence on individual assignments. Read BiomeGenTungDeath.java and cross-reference entity class obfuscation.

### Verification
- Spawn in Death biome → nether mobs should heavily outnumber custom mobs (30:1)
- Blazes should appear

---

## Execution Order

1. **Plan A** first (data layer foundation — everything depends on this)
2. **Plan B** (huge saplings — needed before Plan C)
3. **Plan C** (multi-tree expansion — uses huge saplings + fixes cross-color mapping)
4. **Plan D** (clouds — independent, hardest, can overlap with E)
5. **Plan E** (plants/moss/vines — independent, straightforward)
6. **Plan F2-F3** (tree generator fixes — simple data corrections)
7. **Plan G** (spawn weight fix — simple data correction, verify entity mapping first)

Plans D and E can run in parallel. Plans F and G are quick fixes that can happen anytime.
All plans work on 1.14.4 first, propagate forward after verified.
