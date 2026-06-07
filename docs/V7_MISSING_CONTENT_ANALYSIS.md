# V7.0 Missing Content Analysis

Deep analysis of every missing feature from tung362's original BicBiomeCraft V7.0 mod.
Each system is documented with original behavior, biome/zone mapping, architecture fit,
implementation sketch, dependencies, and priority.

---

## Table of Contents

1. [Cloud System](#1-cloud-system)
2. [Huge Saplings](#2-huge-saplings)
3. [Decorative Plants](#3-decorative-plants)
4. [Moss System](#4-moss-system)
5. [Penium Dimension System](#5-penium-dimension-system)
6. [Tung Converter](#6-tung-converter)
7. [TungPillar Block (Metadata Pillar)](#7-tungpillar-block)
8. [TungMatter Block](#8-tungmatter-block)
9. [Wawokinium Block](#9-wawokinium-block)
10. [HugeTest / HugeTestShrub Saplings](#10-hugetest-saplings)
11. [BiomeDecorator Master Analysis](#11-biomedecorator-master-analysis)
12. [Geometric Biome Cloud/Tree Details](#12-geometric-biome-details)
13. [WorldGenTungMetadata (Ore Gen)](#13-worldgentungmetadata)
14. [Implementation Sketches](#14-implementation-sketches)
15. [Priority Matrix](#15-priority-matrix)

---

## 1. Cloud System

### Three Cloud Block Types

All three cloud blocks (BlockCL, BlockRCL, BlockPCL) are structurally identical. They extend
`ajb` (BlockLeaves -- snow-layer-like stacking behavior) with the following properties:

**Common Properties:**
- Material: `afg.v` (Material.snow) with `false` = non-opaque leaves variant
- Hardness: 0.0 (instant break)
- Light level: 3 (h(3))
- Sound: `alf.k` (Block.soundGrassFootstep)
- Non-opaque (`b()` returns false), non-solid (`c()` implicitly false from parent)
- Render type 1 (cross/X render, from `n()` returning 1) -- NOTE: this appears wrong
  for a "cloud" block; likely should be 0 (standard block). The cross-render plus the
  variable bounding box suggests these render as flat layers, not cubes.
- Has tick randomization enabled (`b(true)`)
- Random tick behavior: melts in bright light (if `lightValue > 11 - lightOpacity[blockID]`)
- Entity collision: pushes entity `x += 1.5` (horizontal displacement on contact)
- Drop item: drops itself (CL drops CL, RCL drops RCL, PCL drops PCL)
- Texture: `/TTextures/Blocks.png` at indices 246 (CL), 245 (RCL), 244 (PCL)

**Variable bounding box (BlockCL and BlockRCL only):**
Uses metadata bits 0-2 (& 7) to compute height: `(2.0 * (12.0 + meta)) / 16.0`
This produces heights from 24/16 (1.5 blocks) at meta=0 to 38/16 (2.375) at meta=7.
The X/Z bounds are 0 to 7 (which is likely in pixel units scaled wrong in decompile).

BlockPCL omits the variable bounding box -- uses default full block bounds.

**Collision (all three):**
Only collides when metadata >= 3 (collision box only appears for "thick" clouds).

**Registration (from mod_tung.java lines 272-275):**
```
CL  = new BlockCL(221, 246)  -- "Cloud"
RCL = new BlockRCL(222, 245) -- "Red Cloud"  
PCL = new BlockPCL(224, 244) -- "Parallel Cloud"
```

### Four Cloud WorldGen Classes

Each places 64 blocks per invocation in a randomized scatter pattern. The key difference
is the spatial distribution -- each has different X/Y/Z randomization ranges:

| Generator     | Uses Block | X range     | Y range     | Z range     | Shape description |
|---------------|-----------|-------------|-------------|-------------|-------------------|
| WorldGenTCL   | BlockCL   | +/-10       | +3/-2       | +/-10       | Wide flat disc    |
| WorldGenPTCL  | BlockPCL  | +/-1        | +/-6        | +/-1        | Tall thin column  |
| WorldGenTTPCL | BlockPCL  | +/-10       | +6/-2       | +/-10       | Wide tall cloud   |
| WorldGenTRCL  | BlockRCL  | +/-10       | +2/-3       | +/-10       | Wide slightly sunken disc |

All check: `world.isAirBlock()` AND `block.canPlaceBlockAt()` before placing.

### Biome/Zone Mapping (from mod_tungGeneration.java)

| Cloud Gen | Block | Biomes | Count/chunk |
|-----------|-------|--------|-------------|
| WorldGenTCL(CL) | Cloud | DMountain, Sland, SWinter | 1 |
| WorldGenTCL(CL) | Cloud | Meadow, plains, TMountain, GSwamp, Wland, TungJungle, taiga | 0 (loop `0 < 0.05` = never runs!) |
| WorldGenPTCL(PCL) | Parallel Cloud | Glass, GlassJungle, GlassPillar, GlassTriangle | 2 |
| WorldGenTTPCL(PCL) | Parallel Cloud | Tung, TungJungle, TungPillar, TungTriangle | 6 |
| WorldGenTRCL(RCL) | Red Cloud | Death, NetherJungle, NetherPillar, NetherTriangle | 2 |

**IMPORTANT BUG NOTE:** The second WorldGenTCL invocation has `while ((double)var5 < 0.05)` where
var5 starts at 0 (int). Since `0 < 0.05` is false (int 0 cast to double = 0.0 which is NOT < 0.05
-- wait, actually 0.0 < 0.05 IS true, so var5=0 enters, increments to 1, then 1.0 < 0.05 is false).
So it runs exactly ONCE for those biomes. This is likely a bug -- the author probably meant
`0.5` or a higher count.

**Corrected mapping:**
- Cloud (white): DMountain, Sland, SWinter = 1/chunk; Meadow/plains/TMountain/GSwamp/Wland/TungJungle/taiga = 1/chunk (buggy loop)
- Parallel Cloud: Glass family = 2/chunk (column shape); Tung family = 6/chunk (wide shape)
- Red Cloud: Nether/Death family = 2/chunk

### Our Architecture Fit

Maps to our zone system:
- **Cloud (CL)** -> TUNG, WHITE, BLUE zones in cold/mountain/winter biomes
- **Parallel Cloud (PCL)** -> GLASS, CRYSTAL zones (column shape); TUNG zone in tung-dominant biomes (wide shape)
- **Red Cloud (RCL)** -> NETHER zone biomes

### Implementation Sketch

See [ParameterizedCloudBlock sketch](#parameterized-cloud-block) below.

### Dependencies
- Block registration system
- WorldGen feature system
- Zone-aware decoration system

### Priority: HIGH
Clouds are the signature visual identity of geometric biomes. Without them, pillar and
triangle biomes lose half their character.

---

## 2. Huge Saplings

### Six Huge Sapling Types

All six huge sapling blocks (BlockHugeTungSapling, BlockHugeYellowSapling, BlockHugeGlassSapling,
BlockHugeNetherSapling, BlockHugePurpleSapling, BlockHugeWhiteSapling) are nearly identical.
They extend `aht` (BlockFlower/BlockBush).

**Common Properties:**
- Hardness: 0.0
- Sound: Block.soundGrassFootstep
- Bounding box: 0.1 to 0.9 X/Z, 0.0 to 0.8 Y (from f=0.4 calculation)
- Has tick randomization enabled
- Texture: `/TTextures/Blocks.png`

**Placement (canPlaceBlockOnThisBlock / d_):**
ALL six types can be placed on:
- Vanilla grass (`alf.x`), dirt (`alf.y`), farmland (`alf.aD`)
- All mod grass colors: BlueGrass, YellowGrass, OrangeGrass, PurpleGrass, RedGrass, GreenGrass, PeniumGrass

EXCEPTION: BlockHugeGlassSapling can be placed on:
- Glass (`alf.P`), ice (`alf.aW`), farmland (`alf.aD`)
- Plus all mod grass types

EXCEPTION: BlockHugeNetherSapling can be placed on:
- Netherrack (`alf.be`), soul sand (`alf.bf`), farmland (`alf.aD`)
- Plus all mod grass types

**Growth Mechanic (identical for all six):**
1. Skip if client side (`world.J`)
2. Call super.updateTick() (parent bush logic)
3. If light level >= 9 above sapling AND random.nextInt(7) == 0 (1-in-7 chance per tick):
   - If metadata bit 3 is NOT set: set bit 3 (mark as "ready to grow")
   - If metadata bit 3 IS set: call growTree()

This is a TWO-STAGE growth: first tick sets the "ready" flag, second tick grows the tree.
This means on average you need ~14 random ticks to grow (two 1-in-7 chances).

**CRITICAL: NO 2x2 requirement.** Unlike vanilla jungle saplings, these huge saplings grow
from a SINGLE block. The `growTree()` method clears just the one sapling position and calls
the huge tree generator at that single position.

**Tree Generators Called:**

| Sapling | Generator | Height | Log/Leaf Metadata |
|---------|-----------|--------|-------------------|
| HugeTungSapling | WorldGenTTungHugeTrees(true, 10+rand(90), 3, 3) | 10-100 blocks | 3, 3 |
| HugeYellowSapling | WorldGenTYellowHugeTrees(true, 10+rand(90), 3, 3) | 10-100 blocks | 3, 3 |
| HugeGlassSapling | WorldGenTGlassHugeTrees(true, 10+rand(90), 3, 3) | 10-100 blocks | 3, 3 |
| HugeNetherSapling | WorldGenTNetherHugeTrees(true, 10+rand(90), 3, 3) | 10-100 blocks | 3, 3 |
| HugePurpleSapling | WorldGenTPurpleHugeTrees(true, 10+rand(90), 3, 3) | 10-100 blocks | 3, 3 |
| HugeWhiteSapling | WorldGenTWhiteHugeTrees(true, 10+rand(90), 3, 3) | 10-100 blocks | 3, 3 |

The enormous height range (10-100 blocks!) is a distinguishing feature. These produce
truly massive trees.

**How Players Obtain Huge Saplings:**

From leaf block drops. Each leaf type has a 1-in-10 chance to drop the huge variant
instead of the normal sapling:
```java
// From BlockTungLeaf.java line 121-125:
if (random.nextInt(10) == 0) {
    return mod_tung.HugeTungSapling.cm;  // 10% chance
}
return mod_tung.TungSapling.cm;           // 90% chance
```

All six leaf types follow this exact same pattern with their corresponding huge saplings.
Leaves also have a 1-in-5 chance to drop anything at all (line 118: `random.nextInt(5) != 0 ? 0 : 1`).
So effective huge sapling rate per leaf decay: 1/5 * 1/10 = 2% per leaf block.

**Texture indices (from a(int,int) method):**

| Sapling | Texture index |
|---------|--------------|
| HugeTungSapling | 2 |
| HugeNetherSapling | 1 |
| HugeGlassSapling | 0 |
| HugePurpleSapling | 3 |
| HugeWhiteSapling | 4 |
| HugeYellowSapling | 5 |

### Our Architecture Fit

These map directly to our six custom tree families (tung/nether/glass/purple/white/yellow).
In our parameterized system, each tree family already defines a log and leaf block.
The huge sapling can be a parameter on the existing sapling definition, or a separate
HugeSapling variant of ParameterizedSaplingBlock.

**Zone mapping:**
- Each tree family is associated with specific zones (tung->TUNG zone, glass->GLASS zone, etc.)
- Huge saplings should be obtainable from ANY leaf of their family regardless of zone
- Placement should work on any grass-type surface

### Implementation Sketch

See [HugeSaplingBlock sketch](#huge-sapling-block) below.

### Dependencies
- Existing ParameterizedSaplingBlock
- Huge tree generators (WorldGenT*HugeTrees -- need to verify these exist in our rebuild)
- Leaf block drop tables

### Priority: MEDIUM-HIGH
Huge trees are a significant gameplay/visual feature. Players actively farm them.
However, the normal trees work fine without them.

---

## 3. Decorative Plants

### Four Plant Types

All four (BlockYamariki, Blockhamuraika, Blocksajamila, Blockreyuki) are structurally
identical. They extend `aht` (BlockFlower/BlockBush).

**Common Properties:**
- Material: `afg.k` (Material.plants)
- Hardness: 0.0
- Sound: Block.soundGrassFootstep
- Bounding box: 0.3 to 0.7 X/Z, 0.0 to 0.6 Y (from var4=0.2)
- Has tick randomization enabled
- Non-opaque, non-solid, no collision box
- Render type 1 (cross/X shaped)
- Texture: `/TTextures/Blocks.png`

**Placement (canThisPlantGrowOnThisBlockID):**
ALL four can be placed on:
- Vanilla grass, dirt, farmland
- ALL mod grass types (BlueGrass, YellowGrass, OrangeGrass, PurpleGrass, RedGrass, GreenGrass, PeniumGrass)

**Growth Requirements (canBlockStay):**
- Light level >= 8 OR has sky access
- AND valid soil block below

**Tick Behavior:**
On neighbor changed AND random tick: calls checkFlowerChange (breaks if can't stay).
Standard flower behavior -- no spreading or growing.

**Texture indices (from constructor par2):**

| Plant | Block ID | Texture | Name |
|-------|----------|---------|------|
| Yamariki | 215 | 160 | "Yamariki Plant" |
| hamuraika | 216 | 161 | "hamuraika Plant" |
| sajamila | 217 | 162 | "sajamila Plant" |
| reyuki | 218 | 163 | "reyuki Plant" |

### WorldGen Placement (from mod_tungGeneration.java)

These use vanilla `aao` (WorldGenFlowers) generator -- standard flower scatter.
ALL FOUR generate in ALL biomes (no biome check):

| Plant | Attempts/chunk | Y range | X/Z offset |
|-------|---------------|---------|------------|
| Yamariki | 3 | 0-150 | +8 to +24 |
| hamuraika | 2 | 0-150 | +8 to +24 |
| sajamila | 3 | 0-150 | +8 to +24 |
| reyuki | 2 | 0-150 | +8 to +24 |

Total: 10 plant scatter attempts per chunk, globally across all biomes.

### Our Architecture Fit

All four are identical mechanically -- only texture differs. Perfect candidate for
a single ParameterizedPlantBlock with a "plantType" parameter.

**Zone mapping:** Universal -- generates in ALL zones.

### Implementation Sketch

See [ParameterizedPlantBlock sketch](#parameterized-plant-block) below.

### Dependencies
- Block registration
- WorldGen scatter feature (vanilla WorldGenFlowers equivalent)
- Textures (4 plant textures)

### Priority: MEDIUM
Decorative only. Adds visual variety but no gameplay impact.

---

## 4. Moss System

### Two Moss Block Types

BlockMoss and BlockMoss2 are nearly identical. They extend `alf` (Block) directly,
NOT BlockFlower/BlockBush. This is notable -- moss is a full block with special behavior.

**Common Properties:**
- Material: `afg.k` (Material.plants)
- Hardness: 0.0
- Sound: Block.soundGrassFootstep
- Has tick randomization enabled
- Non-opaque, non-solid
- Texture: `/TTextures/Blocks.png` at indices 176 (Moss) and 177 (Moss2)

**Initial bounding box:** 0.0 to 0.2 X, 0.0 to 0.125 Y, 0.0 to 1.0 Z -- a thin strip

**Variable bounding box (metadata-driven):**
Uses metadata bits 0-2 to compute height:
- BlockMoss: `(2.0 * (0.2 + meta)) / 16.0` -> heights from 0.4/16 to 14.4/16
  X bounds: 0 to 2.0, Z bounds: 0 to 1.0
- BlockMoss2: Same height formula but `X: 0 to 1.0, Z: 0 to 2.0`
  (Moss is wide in X, Moss2 is wide in Z -- they're rotated variants!)

**Collision:** Only collides when metadata >= 3 (same pattern as clouds).

**Side rendering:** Always renders top face (returns true for side==1), delegates to
parent for other sides.

**Placement:** Can only grow on vanilla grass, dirt, or farmland.
(NOTE: Unlike plants, moss does NOT accept mod grass blocks as valid soil!)

**Growth Requirements:**
- Light level >= 8 OR has sky access
- AND valid soil block below

**Random Tick Behavior:**
If light value > 11: destroys itself (melts/decays in bright light).
This is the OPPOSITE of plant behavior -- moss prefers shade.

### WorldGen Placement (from mod_tungGeneration.java)

Uses custom WorldGenTungMoss / WorldGenTungMoss2 generators.
Both scatter 64 blocks per attempt in a +/-8 X/Z, +/-4 Y area.
GLOBAL (all biomes, no biome check):

| Moss | Attempts/chunk | Generator |
|------|---------------|-----------|
| Moss | 6 | WorldGenTungMoss |
| Moss2 | 4 | WorldGenTungMoss2 |

### Our Architecture Fit

Two variants of a single ParameterizedMossBlock with an orientation parameter.
The shade-seeking behavior is the interesting differentiator from plants.

**Zone mapping:** Universal -- generates in all zones.
NOTE: Only places on vanilla grass/dirt, NOT mod grass. This may be a bug in the
original or intentional to limit moss to transitional areas.

### Implementation Sketch

```
ParameterizedMossBlock:
  - orientation: WIDE_X or WIDE_Z
  - material: plants
  - hardness: 0.0
  - variable bounding box from metadata
  - canPlaceOn: grass, dirt, farmland (+ mod grass if we fix the original's limitation)
  - randomTick: destroy if light > 11 (shade-preferring)
  - collision: only when metadata >= 3
```

### Dependencies
- Block registration
- Custom WorldGen scatter (wider area than standard flowers)

### Priority: MEDIUM
Adds atmospheric detail, especially in shaded areas under trees.

---

## 5. Penium Dimension System

### Three Blocks, No Dimension Provider

The search for dimension provider classes returned NO results beyond the three
BlockPenium* files. The Penium system consists of:

### 5a. BlockPeniumFrame

Simple solid block:
- Material: `afg.e` (Material.iron)
- Hardness: 1.3, blast resistance: 15.0
- Light level: 1.0
- Texture index: 255 (all sides)
- Drops itself
- No special behavior

### 5b. BlockPeniumPortal

Complex portal block extending `ajb` (BlockLeaves):
- Material: `afg.C` (Material.portal)
- Unbreakable (hardness -1.0)
- Sound: Block.soundGlassFootstep
- Light level: 0.75
- No item drop (drops 0)
- Render type: 1

**Portal Formation (tryToCreatePortal):**
Works EXACTLY like vanilla nether portals but with PeniumFrame instead of obsidian:
- 2-wide, 3-tall interior
- PeniumFrame border on all edges
- Creates portal blocks filling the interior
- Supports both X-axis and Z-axis orientations

**Portal Validation (onNeighborBlockChange):**
Standard portal validation -- if the frame structure breaks, portal blocks destroy themselves.

**Entity Collision (onEntityCollidedWithBlock):**
`entity.aa()` -- this calls `Entity.setInPortal()`. The entity enters the portal state,
which in vanilla triggers dimension transfer. BUT since no WorldProvider/DimensionProvider
class exists in the decompile, this portal:
1. Either sends to vanilla Nether (inheriting default portal behavior), OR
2. Was never completed / the dimension code was lost in decompilation, OR
3. Sends nowhere and just triggers the visual portal effect

**Random Display Tick:**
- 1-in-100 chance: plays "portal.portal" sound
- Spawns 4 portal particles per tick with random velocities

### 5c. BlockPeniumGrass

Grass-like block for the Penium dimension:
- Material: `afg.b` (Material.earth/ground)
- Hardness: 1.3, blast resistance: 15.0
- Has tick randomization enabled
- Drops dirt (alf.y)

**Multi-textured:**
- Top face: texture 253
- Bottom face: texture 254
- Side faces: texture 252 (normal) or 68 (if block above is water or lava)

**Spreading behavior (random tick):**
Mimics vanilla grass spreading:
- If light above < 4 AND opacity of block above > 2: reverts to dirt
- If light above >= 9: tries to spread to 4 neighboring dirt blocks (within 3 horizontal, 5 vertical)
  - Only spreads if target has light >= 4 and low opacity above
  - Converts dirt to PeniumGrass

**Random Display Tick:**
- 1-in-4 chance: spawns a portal particle above the block

### Our Architecture Fit

The Penium system is an INCOMPLETE dimension. No WorldProvider, no biome, no chunk
generator were found. It appears to be a portal + frame + grass block with no actual
destination dimension implemented.

**Recommendation:** Defer implementation. The portal is functional (creates the structure,
handles entity collision) but has nowhere to send the player. If we implement it:
- PeniumFrame -> simple decorative block (already fits our solid block system)
- PeniumPortal -> would need a full dimension implementation to be useful
- PeniumGrass -> interesting spreading mechanic with portal particles

### Dependencies
- If building the dimension: dimension registration, WorldProvider, chunk generator, biome
- If building just the blocks: block registration only

### Priority: LOW
Incomplete in the original. The portal frame is decorative only. The dimension
was never finished. Could be a "Phase N+1" feature if we design an actual Penium dimension.

---

## 6. Tung Converter

### A Furnace Stub

The BlockTungConverter is surprisingly simple -- it's a bare block with NO tile entity,
NO container, NO GUI. The decompile shows:

**Properties:**
- Material: `afg.e` (Material.iron)
- Hardness: 2.0
- Two variants: Idle (ID 173) and Active (ID 174) -- follows vanilla furnace pattern
- Texture: index 240 on ALL six faces
- Drops: Always drops TungConverterIdle (the inactive variant)
- Both registered with name "Tung Converter"

**Recipe:**
```
## 
## 
```
(2x2 TungMatter blocks = 1 Tung Converter)

**What's Missing:**
- No TileEntity registration found
- No Container class found
- No GUI class found
- No smelting/conversion recipes found

**Conclusion:** The Tung Converter is either:
1. An unfinished feature (block exists, crafting exists, but functionality never implemented)
2. The GUI/TileEntity code was lost in decompilation (unlikely -- would appear as separate class files)
3. Was intended to be completed in a future version

The `boolean flag` constructor parameter (true for active, false for idle) suggests the
author planned to implement furnace-like behavior with active/inactive states, but never did.

### Our Architecture Fit

This is a crafting block stub. We should either:
- Skip it entirely (it does nothing)
- Design and implement what it SHOULD do (convert tung items)
- Register it as a simple decorative block

### Priority: VERY LOW
Non-functional in original. Include only if we design actual converter recipes.

---

## 7. TungPillar Block

### Multi-Metadata Pillar Block

BlockTungPillar is a single block ID with 12 metadata variants, each showing a different
vanilla material texture. This is NOT a tree component -- it's a decorative building block.

**Properties:**
- Block ID: 223, hardness 1.3, blast resistance 20.0
- Material: `afg.e` (Material.iron)
- Has tick randomization enabled
- Texture: varies by metadata (see table)

**Variable bounding box:**
Height formula: `(2.0 * (50.0 + meta)) / 16.0` -> heights from 100/16 to 114/16
This is ENORMOUS -- over 6 blocks tall! Likely a display bug or intentional oversized pillar.

**Metadata -> Texture mapping:**

| Meta | Texture | Material appearance |
|------|---------|-------------------|
| 0 | 49 | Glass |
| 1 | 7 | Brick |
| 2 | 18 | Sandstone |
| 3 | 37 | Obsidian |
| 4 | 66 | Snow |
| 5 | 1 | Stone |
| 6 | 16 | Cobblestone |
| 7 | 20 | Wood |
| 8 | 36 | Mossy Cobblestone |
| 9 | 103 | Netherrack |
| 10 | 2 | Dirt |
| 11 | 224 | Nether Brick |

**ItemTungPillar:** Has named variants for each metadata. Uses wool color dye system
for metadata->damage mapping (interesting but confusing).

**NOT used by any tree generator or biome worldgen.** Despite the name similarity to
BiomeGenTungPillar, the BlockTungPillar is purely a crafting/building block. The
"pillar trees" use TungLog/TungLeaf blocks.

### Our Architecture Fit

This is a decorative building block with metadata variants. In modern MC (1.13+), this
would be 12 separate block states or even 12 separate blocks. In our parameterized system,
this could be a single block with a BlockState property.

### Priority: LOW
Decorative building block. No worldgen involvement. Purely a player-craft item.

---

## 8. TungMatter Block

### Simple Ore/Material Block

BlockTungMatter (registered as `tungblock`) is the base tung material block:

- Block ID: 225
- Texture: 224 (all sides same texture)
- Material: `afg.e` (Material.iron)
- Hardness: 1.3, blast resistance: 15.0
- Light level: 1.0
- Drops: itself (`mod_tung.tungblock.cm`)

**WorldGen:**
- Generates globally (all biomes), 30 veins/chunk, Y=0-35, vein size 3
- Uses standard ore generator (`aaz` = WorldGenMinable)

### Our Architecture Fit

Already covered by our existing ParameterizedIngot/ore system. This maps to our
"tung" ore type. Verify it's in our ore generation tables.

### Priority: ALREADY IMPLEMENTED (verify generation rates)

---

## 9. Wawokinium Block

### Rare Ore Block

- Block ID: 208
- Texture: 225
- Material: `afg.e` (Material.iron)
- Hardness: 60.0 (extremely hard!), blast resistance: 20.0
- Light level: 1.0
- Drops: WawokiniumCrystal ITEM (not the block itself -- silk touch logic may apply)

**WorldGen:**
- Generates globally, 30 veins/chunk, Y=0-40, vein size 3
- Uses standard ore generator

### Our Architecture Fit

Should be in our ParameterizedIngot system if not already. Very hard ore (60.0 hardness)
that drops a crystal item, not the ore block. This is diamond-tier behavior.

### Priority: VERIFY EXISTS in our system. If not, add to ore tables.

---

## 10. HugeTest Saplings

### Development/Debug Saplings

Two additional sapling types exist that appear to be testing/development variants:

**BlockHugeTestSapling (ID 206):**
- Same placement rules as other huge saplings
- Same two-stage growth mechanic
- Calls `WorldGenHugeTestTrees()` with no arguments (default parameters)
- Uses texture index 35 (same as TungSapling)
- Named "Huge Yellow Sapling" (confusingly same as HugeYellowSapling)

**BlockHugeTestShrubSapling (ID 207):**
- Same as above but calls `WorldGenHugeTestShrub(true)` 
- Uses texture index 35
- Also named "Huge Yellow Sapling"

These are clearly development artifacts -- test versions of huge tree generation with
default parameters and reused textures/names.

### Priority: SKIP -- development artifacts, not shipped content.

---

## 11. BiomeDecorator Master Analysis

### BiomeDecoratorBicBiome

This is a COMPLETE replacement of vanilla's BiomeDecorator. It runs for every BicBiomeCraft
biome and handles all standard worldgen (trees, ores, flowers, etc.).

**Default Values (per-chunk decoration counts):**

| Feature | Default | Notes |
|---------|---------|-------|
| treesPerChunk | 0 | Overridden per biome (usually 2-10) |
| flowersPerChunk | 2 | Yellow + red flowers |
| grassPerChunk | 1 | Tall grass |
| deadBushPerChunk | 0 | |
| mushroomsPerChunk | 0 | Overridden to 3-6 in swamp/nether biomes |
| reedsPerChunk | 0 | Overridden in some biomes |
| cactiPerChunk | 0 | |
| sandPerChunk | 1 | |
| sandPerChunk2 | 3 | |
| clayPerChunk | 1 | |
| bigMushroomsPerChunk | 0 | |
| waterlilyPerChunk | 0 | |
| generateLakes | true | Water (50 attempts) + Lava (20 attempts) |

**Tree generation:** Uses `biome.a(randomGenerator)` to get a weighted random tree generator.
This is the key extensibility point -- each biome class overrides this method to return
its mix of tree types. 1-in-10 chance for an extra tree per chunk.

**Standard ore generation:**

| Ore | Veins/chunk | Y range |
|-----|------------|---------|
| Dirt | 20 | 0-128 |
| Gravel | 10 | 0-128 |
| Coal | 20 | 0-128 |
| Iron | 20 | 0-64 |
| Gold | 2 | 0-32 |
| Redstone | 8 | 0-16 |
| Diamond | 1 | 0-16 |
| Lapis | 1 | center 16, spread 16 |

### Implications for Our System

Our decoration is zone-aware, handled in the impl layer. The BiomeDecoratorBicBiome tells
us exactly which features run at which rates. Our zone system adds the layer of varying
tree types/surface blocks per position, but the decorator rates are the baseline.

---

## 12. Geometric Biome Details

### Pillar Biomes

All six pillar biomes (Tung, Nether, Glass, Purple, White, Yellow) share:
- treesPerChunk: 10
- skyColor: 65535 (0x00FFFF -- cyan)
- Use BiomeDecoratorBicBiome
- 50% chance for pillar tree, 50% chance for normal tree of their color

**Pillar tree stats (from WorldGenTungPillarTrees):**
- Height: 50-53 blocks (random.nextInt(3) + 50)
- Single trunk column, 1-block wide
- Leaf canopy: starts at height-80 to height (so starts UNDERGROUND or below ground)
  - Actually the formula `j - 80 + l` where l is height means canopy starts 30 blocks
    below the top, extending to the top. Leaf radius: `1 - (distFromTop/20)` = expanding
    cone from top to ~20 blocks down
- Places TungLog trunk and TungLeaf canopy
- Below block set to dirt

**Pillar biome terrain:**
From xz.java registration: `a(1.6f, 3.0f).b(0.1f, 1.7f)`
This means baseHeight=0.1, heightVariation=1.7 -- very dramatic terrain!

### Triangle Biomes

All six triangle biomes (same color set) share:
- treesPerChunk: 10
- skyColor: 65535
- Various decorator settings (some have extra grass, flowers, clay)
- 50% chance for triangle tree, 50% chance for normal tree

**Triangle tree stats (from WorldGenTungTriangleTree):**
- Height: 15-19 blocks (random.nextInt(4) + 15)
- Cone-shaped canopy that EXPANDS upward (opposite of spruce!)
  - Starts narrow at top, gets wider toward bottom
  - The expanding algorithm: starts at width 0-1, increments by 1 each layer
  - When width reaches `var13` (starts at 8), resets to `var22` (starts at 0, then 1)
  - This creates a stepped expansion pattern
- Places TungLog trunk and TungLeaf canopy
- Trunk extends from ground to height minus random(0-3)

### Cloud placement in geometric biomes

From mod_tungGeneration.java analysis:
- Tung Pillar/Triangle biomes: 6/chunk of Parallel Cloud (wide tall shape)
- Glass Pillar/Triangle biomes: 2/chunk of Parallel Cloud (column shape)
- Nether Pillar/Triangle biomes: 2/chunk of Red Cloud

### Nether Pillar Special: Fire Generation

BiomeGenNetherPillar has a special `generate()` method that scatters fire (alf.au = fire)
on netherrack surfaces: 64 attempts per invocation, checks for netherrack below.
This adds fire particles to the nether-themed pillars.
Tree selection: 33% nether pillar tree, 33% nether tree, 33% fire generation.

---

## 13. WorldGenTungMetadata

### Metadata-Aware Ore Generator

This is a variant of vanilla's WorldGenMinable that supports placing blocks WITH metadata.
Standard WorldGenMinable only sets block ID; this one also sets metadata via `world.setBlockAndMetadata()`.

**Algorithm:** Standard ellipsoid ore vein shape (same math as vanilla).
Only replaces stone (alf.w).

**Constructor:** `WorldGenTungMetadata(blockId, metadataValue, veinSize)`

**Usage:** Not directly referenced in mod_tungGeneration.java. May be used by biome
decorators or was intended for metadata-variant ores.

### Our Architecture Fit

In 1.13+ this is unnecessary -- blockstates replace metadata. Our ore generation system
should already handle this through blockstate properties.

### Priority: N/A -- superseded by blockstate system.

---

## 14. Implementation Sketches

### Parameterized Cloud Block

```java
// Data layer
public class CloudDefinition {
    String id;              // "bicbiome:cloud", "bicbiome:red_cloud", "bicbiome:parallel_cloud"
    String displayName;     // "Cloud", "Red Cloud", "Parallel Cloud"
    int textureIndex;       // 246, 245, 244
    int lightLevel;         // 3
    float hardness;         // 0.0
    boolean hasVariableBounds; // true for CL/RCL, false for PCL
    float entityPushX;      // 1.5
    int meltLightThreshold; // 11

    // Cloud blocks are pure visual -- no zone-specific behavior
}

// Impl layer (version-specific)
public class ParameterizedCloudBlock extends Block {
    private final CloudDefinition def;

    // Material: plants (replaces snow to avoid snow-layer issues in modern MC)
    // Non-opaque, non-solid, passable except metadata >= 3
    // Random tick: destroy if light > meltLightThreshold
    // onEntityCollision: push entity by entityPushX
    // Variable bounding box from metadata (if hasVariableBounds)
}

// WorldGen feature
public class CloudScatterFeature {
    CloudDefinition cloudBlock;
    int attemptsPerInvocation;  // 64
    int xSpread;                // varies by shape
    int ySpreadUp;              // varies by shape
    int ySpreadDown;            // varies by shape
    int zSpread;                // varies by shape

    // Four shape presets:
    // DISC:       x=10, yUp=3, yDown=2, z=10   (WorldGenTCL)
    // COLUMN:     x=1,  yUp=6, yDown=6, z=1    (WorldGenPTCL)
    // TALL_WIDE:  x=10, yUp=6, yDown=2, z=10   (WorldGenTTPCL)
    // SUNKEN:     x=10, yUp=2, yDown=3, z=10   (WorldGenTRCL)
}

// Decoration config per zone/biome
// Stored in BiomeDefinition or ZoneType:
//   cloudType: NONE | CLOUD | RED_CLOUD | PARALLEL_CLOUD
//   cloudShape: DISC | COLUMN | TALL_WIDE | SUNKEN
//   cloudCount: int (per chunk)
```

### Parameterized Plant Block

```java
// Data layer
public class PlantDefinition {
    String id;           // "bicbiome:yamariki", etc.
    String displayName;
    int textureIndex;
    float boundSize;     // 0.2 for all four
    boolean needsLight;  // true (light >= 8)

    // All four plants are mechanically identical
    // Only texture differs
}

// Impl layer
public class ParameterizedPlantBlock extends BlockBush {
    private final PlantDefinition def;

    // Cross-render (getRenderType = 1)
    // canPlaceBlockOn: any grass (vanilla + mod), dirt, farmland
    // canBlockStay: light >= 8 OR has sky access
    // No collision, no opacity
}

// WorldGen: use vanilla WorldGenBushFeature equivalent
// Config: count per chunk (2-3), Y range 0-150, global (all biomes)
```

### Huge Sapling Block

```java
// Data layer extension
// Add to existing TreeDefinition:
public class TreeDefinition {
    // ... existing fields ...
    String hugeSaplingId;      // null if no huge variant
    String hugeTreeGenId;      // WorldGen class for huge tree
    int hugeMinHeight;         // 10
    int hugeMaxHeight;         // 100
    int hugeSaplingTexture;    // texture index
    double hugeSaplingDropRate; // 0.10 (10% when leaf drops a sapling)
}

// Impl layer option A: extend ParameterizedSaplingBlock
public class ParameterizedSaplingBlock extends BlockBush {
    private final TreeDefinition treeDef;
    private final boolean isHuge;  // flag for huge variant

    // If isHuge:
    //   - Two-stage growth (metadata bit 3)
    //   - 1-in-7 chance per tick (same as normal saplings but... confirmed)
    //   - Single-block placement (NOT 2x2)
    //   - Calls huge tree gen with height 10+rand(90)

    // canPlaceBlockOn: same list as normal saplings
    // (grass/dirt/farmland + all mod grass + surface-specific for glass/nether)
}

// Impl layer option B: separate HugeSaplingBlock class
// Simpler if huge behavior diverges significantly from normal saplings
```

### Cloud WorldGen Feature Sketch

```java
// Single parameterized feature handles all 4 cloud shape variants
public class BicCloudFeature extends Feature<BicCloudConfig> {

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator gen,
                         Random rand, BlockPos origin, BicCloudConfig config) {
        int placed = 0;
        for (int i = 0; i < config.attempts; i++) {
            int x = origin.getX() + rand.nextInt(config.xSpread) - rand.nextInt(config.xSpread);
            int y = origin.getY() + rand.nextInt(config.ySpreadUp) - rand.nextInt(config.ySpreadDown);
            int z = origin.getZ() + rand.nextInt(config.zSpread) - rand.nextInt(config.zSpread);
            BlockPos pos = new BlockPos(x, y, z);
            if (level.isEmptyBlock(pos) && config.cloudBlock.canSurvive(level, pos)) {
                level.setBlock(pos, config.cloudBlock.defaultBlockState(), 2);
                placed++;
            }
        }
        return placed > 0;
    }
}

// Config presets:
// DISC:      attempts=64, xSpread=10, yUp=3, yDown=2, zSpread=10
// COLUMN:    attempts=64, xSpread=1,  yUp=6, yDown=6, zSpread=1
// TALL_WIDE: attempts=64, xSpread=10, yUp=6, yDown=2, zSpread=10
// SUNKEN:    attempts=64, xSpread=10, yUp=2, yDown=3, zSpread=10
```

### Plant Scatter Feature Sketch

```java
// Reuse vanilla FlowerFeature pattern, but with our plant blocks
public class BicPlantScatterFeature extends Feature<BicPlantConfig> {

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator gen,
                         Random rand, BlockPos origin, BicPlantConfig config) {
        // Standard flower scatter: try N positions, check canSurvive
        // config.plant = ParameterizedPlantBlock
        // config.tries = 64 (vanilla default)
        // Y: random 0-150
    }
}

// Configured features (registered per biome):
// yamariki:  3 per chunk
// hamuraika: 2 per chunk
// sajamila:  3 per chunk
// reyuki:    2 per chunk
// moss:      6 per chunk (shade-preferring variant)
// moss2:     4 per chunk (rotated variant)
```

---

## 15. Priority Matrix

### Tier 1: HIGH (Core Visual Identity)
1. **Cloud System** - 3 blocks + 4 worldgen shapes. Defines geometric biome atmosphere.
2. **Huge Saplings** - 6 sapling types + leaf drop integration. Major player-facing feature.

### Tier 2: MEDIUM (Content Completeness)
3. **Decorative Plants** - 4 identical plant blocks + scatter gen. Easy to implement.
4. **Moss System** - 2 blocks + shade-seeking behavior. Atmospheric detail.
5. **Geometric biome cloud/tree rates** - Already have pillar/triangle biome types;
   need to verify cloud generation is wired up correctly.

### Tier 3: LOW (Incomplete/Decorative)
6. **TungPillar (multi-metadata)** - 12-variant decorative block. Player crafting only.
7. **Penium Portal** - Portal mechanic works but dimension never existed. Defer.
8. **PeniumGrass** - Interesting spreading + particle block. Useless without dimension.

### Tier 4: SKIP
9. **Tung Converter** - Non-functional in original. Block stub only.
10. **HugeTest saplings** - Development artifacts.
11. **TungMatter/Wawokinium** - Verify already in our ore system, not "missing" per se.
12. **WorldGenTungMetadata** - Superseded by blockstate system.

---

## Appendix A: Ore Generation Summary (from mod_tungGeneration.java)

All ores generate globally in every biome unless noted. Uses vanilla WorldGenMinable (`aaz`).

| Ore | Veins/chunk | Y max | Vein size | Hardness | Biome restriction |
|-----|------------|-------|-----------|----------|-------------------|
| TungMatter | 30 | 35 | 3 | 1.3 | Global |
| Wawokinium | 30 | 40 | 3 | 60.0 | Global |
| BicBoinium | 30 | 45 | 3 | 20.0 | Global |
| Skinkium | 30 | 50 | 4 | 2.3 | Global |
| Harmura | 30 | 58 | 5 | 1.3 | Global |
| Whlopmore | 15 | 30 | 3 | 60.3 | Death/Nether only |
| Crevbura | 20 | 100 | 4 | 50.3 | Death/Nether only |
| Penoium | 25 | 150 | 4 | 40.3 | Death/Nether only |

**Nether-only ores** map to our NETHER and DEATH zone types.

## Appendix B: Pumpkin Generation

The generation code (line 111-118) adds pumpkin WorldGenFeature (`aav` = WorldGenPumpkin) to
tung-themed biomes: Meadow, plains, TMountain, GSwamp, Wland, TungJungle, Sland, Tung,
TungPillar, TungTriangle. 1 attempt/chunk, Y 0-140.

This is likely already handled by vanilla biome decoration but worth verifying.

## Appendix C: Obfuscated Class Reference

| Obfuscated | Vanilla Class | Used By |
|-----------|---------------|---------|
| alf | Block | Everything |
| ajb | BlockLeaves (snow-layer variant) | Cloud blocks |
| aht | BlockFlower/BlockBush | Plants, saplings |
| afg | Material | Block constructors |
| amr | AxisAlignedBB | Collision boxes |
| xe | World | All worldgen |
| xo | IBlockAccess | Render methods |
| xq | EnumSkyBlock | Light checks |
| lb | Entity | Collision handlers |
| qg | EntityPlayer | Player interaction |
| tv | ItemStack | Item drop methods |
| aan | WorldGenAbstractTree/WorldGenerator | All worldgen classes |
| aao | WorldGenFlowers | Plant scatter |
| aaz | WorldGenMinable | Ore generation |
| aav | WorldGenPumpkin | Pumpkin scatter |
| aak | WorldGenClay | Clay generation |
| abd | WorldGenSand | Sand generation |
| abc | WorldGenReed | Reed generation |
| aai | WorldGenCactus | Cactus generation |
| aau | WorldGenBigMushroom | Big mushroom gen |
| abb | WorldGenWaterlily | Waterlily gen |
| abf | WorldGenLiquids | Water/lava pools |
| aal | WorldGenDeadBush | Dead bush gen |
| yv | WorldGenWaterlily (alternate) | Waterlily gen |
| xz | BiomeGenBase | All biome classes |
| tt | Item | All items |
| tu | EnumToolMaterial | Tool materials |
| sd | EnumArmorMaterial | Armor materials |
| uu | ItemBlock | ItemTungPillar |
| jv | MathHelper | WorldGen math |
| jh | StatList | Leaf harvesting |
| yo | BiomeGenPlains | Biome checks |
| yn | BiomeGenTaiga | Biome checks |
| yj | BiomeGenHell (Nether) | Biome checks |
