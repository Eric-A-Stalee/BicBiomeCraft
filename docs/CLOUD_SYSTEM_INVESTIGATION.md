# Cloud System Investigation -- Phase 1 Findings

Investigated: 2026-06-06
Sources: V7.0 decompiled, PoisenFox 1.7.10 reference, current rebuild source

---

## 1. Cloud Block Classes (V7.0 Decompiled)

### BlockCL (Cloud) -- `decompiled/v7.0/tungmod2/common/BlockCL.java`

- **Extends:** `BlockSnow`
- **Material:** `Material.v` (obfuscated -- cloth in context; matches PoisenFox `Material.cloth`)
- **Constructor args:** `(int par1=221, int par2=246)` -- block ID 221, texture index 246
- **Hardness:** `0.0f` (set via `.c(0.0f)` in mod_tung.java)
- **Light opacity:** `3` (set via `.h(3)` in mod_tung.java)
- **Light level:** none set (0)
- **Step sound:** `Block.k` (cloth sound)
- **Block bounds:** full cube `(0,0,0 -> 1,1,1)` via `this.a(0.0f, 0.0f, 0.0f, 1.0f, 1.0f, 1.0f)`
- **Tick randomly:** `true` (via `this.b(true)`)
- **isOpaqueCube():** `false` (method `b()` returns false)
- **Light opacity return:** `q_()` returns `0` -- NOTE: contradicts the `.h(3)` registration. The block itself returns 0, but registration sets 3. In 1.7.10, the registration wins.
- **Collision box (`e()`):** Returns null if metadata < 3; otherwise returns a half-height box (0.5f tall). Metadata-dependent collision, identical to snow layer behavior.
- **Bounding box (`a(IBlockAccess)`):** Metadata-based height calculation: `var6 = 2.0 * (12.0 + metadata) / 16.0f`. Bounds set to `(0,0,0 -> 7, var6, 7)` -- NOTE: the 7.0 values are likely obfuscation artifacts (should be 1.0f).
- **Random tick (`b(World)`):** Light-based melting -- if sky light > `11 - Block.r[blockID]`, the block breaks. Same as snow behavior.
- **Item drop (`a(Random)`):** Returns 1 (drops 1 item)
- **Drop type (`a(int, Random, int)`):** Returns `mod_tung.CL.cm` -- drops itself
- **Silk touch drop (`f_(int)`):** Returns null (no silk touch drop)
- **Entity collision (`b(World, x, y, z, Entity)`):** `entity.x += 1.5` -- pushes entity +1.5 on X axis (NOTE: `entity.x` in obfuscated 1.4.7 is `motionY` -- this is the bounce-up effect, same as PCL. Likely decompiler naming issue.)
- **Texture file:** `/TTextures/Blocks.png`
- **Display name:** "Cloud"

### BlockRCL (Red Cloud) -- `decompiled/v7.0/tungmod2/common/BlockRCL.java`

- **Identical to BlockCL** in every way except:
- **Constructor args:** `(int par1=222, int par2=245)` -- block ID 222, texture index 245
- **Drop type:** Returns `mod_tung.RCL.cm` -- drops itself
- **Display name:** "Cloud of the dieing light"

### BlockPCL (Pendulum Cloud) -- `decompiled/v7.0/tungmod2/common/BlockPCL.java`

- **Extends:** `BlockSnow`
- **Material:** `Material.v` (cloth)
- **Constructor args:** `(int par1=224, int par2=244)` -- block ID 224, texture index 244
- **Hardness:** `0.0f`
- **Light opacity:** `3` (registration)
- **Step sound:** `Block.k` (cloth)
- **Tick randomly:** `true`
- **NO block bounds set in constructor** (unlike CL/RCL which set full cube bounds)
- **NO bounding box override** (unlike CL/RCL which have metadata-based bounds)
- **isOpaqueCube():** `false`
- **Collision, random tick, drops, entity collision:** Same as BlockCL
- **Display name:** "Cloud of Pendulum"

### Key Differences Between CL/RCL and PCL
- CL and RCL set explicit full-cube bounds `(0,0,0 -> 1,1,1)` plus metadata-based bounding box
- PCL does NOT set block bounds or have a custom bounding box method
- All three have the same entity interaction: `entity.x += 1.5` (motionY boost)

### Block Registration in mod_tung.java (lines 272-275)
```java
public static final Block CL = new BlockCL(221, 246).c(0.0f).h(3).a(Block.k).b("Cloud");
public static final Block RCL = new BlockRCL(222, 245).c(0.0f).h(3).a(Block.k).b("Red Cloud");
public static final Block PCL = new BlockPCL(224, 244).c(0.0f).h(3).a(Block.k).b("Parallel Cloud");
```
- `.c(0.0f)` = setHardness(0.0)
- `.h(3)` = setLightOpacity(3)
- `.a(Block.k)` = setStepSound(soundCloth)
- `.b("name")` = setBlockName

GameRegistry registration at lines 673-675.

---

## 2. Cloud WorldGen Classes (V7.0 Decompiled)

There are FOUR worldgen classes, not just two as the plan assumed.

### WorldGenTCL -- `decompiled/v7.0/tungmod2/common/WorldGenTCL.java`
- **Extends:** `WorldGenerator`
- **Block type cast:** `BlockCL` -- for regular Cloud (CL)
- **Loop count:** 64 iterations
- **XZ spread:** `nextInt(10) - nextInt(10)` = range [-9, +9] from origin (20-block spread)
- **Y spread:** `nextInt(3) - nextInt(2)` = range [-1, +2] (slightly upward bias, tight vertical)
- **Placement validation:** `par1World.c(x,y,z)` (isAirBlock) AND `BlockCL.d(world,x,y,z)` (canPlaceBlockAt)
- **Places:** CL (Cloud) blocks

### WorldGenPTCL -- `decompiled/v7.0/tungmod2/common/WorldGenPTCL.java`
- **Extends:** `WorldGenerator`
- **Block type cast:** `BlockPCL` -- for Pendulum Cloud (PCL)
- **Loop count:** 64 iterations
- **XZ spread:** `nextInt(1) - nextInt(1)` = range [-0, +0] -- VERY NARROW, essentially a column
- **Y spread:** `nextInt(6) - nextInt(6)` = range [-5, +5] (tall vertical pillar)
- **Placement validation:** Same air + canPlace check
- **Places:** PCL (Pendulum Cloud) blocks
- **Shape:** Vertical column/pillar of clouds

### WorldGenTTPCL -- `decompiled/v7.0/tungmod2/common/WorldGenTTPCL.java`
- **Extends:** `WorldGenerator`
- **Block type cast:** `BlockPCL` -- for Pendulum Cloud (PCL)
- **Loop count:** 64 iterations
- **XZ spread:** `nextInt(10) - nextInt(10)` = range [-9, +9] (20-block spread)
- **Y spread:** `nextInt(6) - nextInt(2)` = range [-1, +5] (strong upward bias, medium height)
- **Placement validation:** Same air + canPlace check
- **Places:** PCL (Pendulum Cloud) blocks
- **Shape:** Wide cloud formation with upward bias

### WorldGenTRCL -- `decompiled/v7.0/tungmod2/common/WorldGenTRCL.java`
- **Extends:** `WorldGenerator`
- **Block type cast:** `BlockRCL` -- for Red Cloud (RCL)
- **Loop count:** 64 iterations
- **XZ spread:** `nextInt(10) - nextInt(10)` = range [-9, +9] (20-block spread)
- **Y spread:** `nextInt(2) - nextInt(3)` = range [-2, +1] (downward bias, very flat)
- **Placement validation:** Same air + canPlace check
- **Places:** RCL (Red Cloud) blocks
- **Shape:** Wide, flat, slightly sunken cloud formation

### WorldGen Shape Summary

| Class        | Block | XZ Range  | Y Range   | Shape Description            |
|-------------|-------|-----------|-----------|-------------------------------|
| WorldGenTCL  | CL    | [-9,+9]  | [-1,+2]   | Wide, flat, slight upward     |
| WorldGenPTCL | PCL   | [-0,+0]  | [-5,+5]   | Narrow vertical column        |
| WorldGenTTPCL| PCL   | [-9,+9]  | [-1,+5]   | Wide with upward bias         |
| WorldGenTRCL | RCL   | [-9,+9]  | [-2,+1]   | Wide, flat, slight downward   |

---

## 3. WHERE Cloud Generation Is Called

### ANSWER: `mod_tungGeneration.java` (lines 155-195)

Cloud generation is called from `mod_tungGeneration.generateSurface()`, which is a `BaseMod` subclass. In Forge 1.4.7/1.5.x, `BaseMod.generateSurface()` was automatically called by the ModLoader during chunk population -- it was the standard hook for custom worldgen before `IWorldGenerator` was introduced. No explicit registration call is needed; extending BaseMod and implementing generateSurface() was sufficient.

**Cloud generation is NOT called from:**
- BiomeDecoratorBicBiome (confirmed: no cloud references at all)
- Individual biome classes (V7.0 biomes only call `this.BicBiome.decorate()`)
- Any obfuscated file (xe.java `drawClouds` is vanilla sky rendering, not block placement)

### Exact Cloud Gen Call Sites in mod_tungGeneration.java

#### Group 1: Regular Cloud (CL) in mountain/snow biomes (lines 155-161)
```java
if (biome instanceof BiomeGenTungDMountain ||
    biome instanceof BiomeGenTungSland ||
    biome instanceof BiomeGenSWinter) {
    for (var5 = 0; var5 < 1; ++var5) {  // 1 attempt per chunk
        var6 = baseX + rand.nextInt(16) + 10;
        var7 = rand.nextInt(140);  // Y: 0-139
        var8 = baseZ + rand.nextInt(16) + 10;
        new WorldGenTCL(mod_tung.CL.cm).a(world, rand, var6, var7, var8);
    }
}
```

#### Group 2: Regular Cloud (CL) in meadow/plains/tung biomes (lines 163-172)
```java
if (biome instanceof BiomeGenTungeadow ||
    biome instanceof BiomeGenPlains ||
    biome instanceof BiomeGenTungTMountain ||
    biome instanceof BiomeGenTungGSwamp ||
    biome instanceof BiomeGenTungWland ||
    biome instanceof BiomeGenTTungJungle ||
    biome instanceof BiomeGenTaiga) {
    var5 = 0;
    while ((double)var5 < 0.05) {  // DEAD CODE: 0 < 0.05 but int 0 never increments past... wait, it does: ++var5 makes var5=1, then (double)1 < 0.05 is false. So this runs EXACTLY ONCE.
        var6 = baseX + rand.nextInt(16) + 10;
        var7 = rand.nextInt(140);
        var8 = baseZ + rand.nextInt(16) + 10;
        new WorldGenTCL(mod_tung.CL.cm).a(world, rand, var6, var7, var8);
        ++var5;
    }
}
```
**NOTE:** The `while ((double)var5 < 0.05)` loop is interesting. `var5` starts at 0, `(double)0 < 0.05` is true, so it runs once. After `++var5`, `(double)1 < 0.05` is false. Net effect: exactly 1 attempt per chunk, same as Group 1. This might be a decompiler artifact of what was originally `for(var5=0; var5 < 1; ++var5)` or an intentional attempt to make it run 0 times (failed because int 0 cast to double is 0.0, which IS < 0.05).

#### Group 3: Pendulum Cloud (PCL) -- narrow column -- in glass biomes (lines 173-180)
```java
if (biome instanceof BiomeGenTungGlass ||
    biome instanceof BiomeGenTGlassJungle ||
    biome instanceof BiomeGenGlassPillar ||
    biome instanceof BiomeGenGlassTriangle) {
    for (var5 = 0; var5 < 2; ++var5) {  // 2 attempts per chunk
        var6 = baseX + rand.nextInt(16) + 10;
        var7 = rand.nextInt(140);
        var8 = baseZ + rand.nextInt(16) + 10;
        new WorldGenPTCL(mod_tung.PCL.cm).a(world, rand, var6, var7, var8);
    }
}
```

#### Group 4: Pendulum Cloud (PCL) -- wide formation -- in tung biomes (lines 181-188)
```java
if (biome instanceof BiomeGenTung ||
    biome instanceof BiomeGenTTungJungle ||
    biome instanceof BiomeGenTungPillar ||
    biome instanceof BiomeGenTungTriangle) {
    for (var5 = 0; var5 < 6; ++var5) {  // 6 attempts per chunk (heaviest)
        var6 = baseX + rand.nextInt(16) + 10;
        var7 = rand.nextInt(140);
        var8 = baseZ + rand.nextInt(16) + 10;
        new WorldGenTTPCL(mod_tung.PCL.cm).a(world, rand, var6, var7, var8);
    }
}
```

#### Group 5: Red Cloud (RCL) in death/nether biomes (lines 189-196)
```java
if (biome instanceof BiomeGenTungDeath ||
    biome instanceof BiomeGenTNetherJungle ||
    biome instanceof BiomeGenNetherPillar ||
    biome instanceof BiomeGenNetherTriangle) {
    for (var5 = 0; var5 < 2; ++var5) {  // 2 attempts per chunk
        var6 = baseX + rand.nextInt(16) + 10;
        var7 = rand.nextInt(140);
        var8 = baseZ + rand.nextInt(16) + 10;
        new WorldGenTRCL(mod_tung.RCL.cm).a(world, rand, var6, var7, var8);
    }
}
```

### Cloud Type to Biome Mapping Summary

| Cloud Type | WorldGen Class | Biomes | Attempts/Chunk |
|-----------|---------------|--------|---------------|
| CL (Cloud) | WorldGenTCL | TungDMountain, TungSland, SWinter | 1 |
| CL (Cloud) | WorldGenTCL | Tungeadow, Plains, TungTMountain, TungGSwamp, TungWland, TTungJungle, Taiga | 1 (see note) |
| PCL (Pendulum) | WorldGenPTCL (column) | TungGlass, TGlassJungle, GlassPillar, GlassTriangle | 2 |
| PCL (Pendulum) | WorldGenTTPCL (wide) | Tung, TTungJungle, TungPillar, TungTriangle | 6 |
| RCL (Red Cloud) | WorldGenTRCL | TungDeath, TNetherJungle, NetherPillar, NetherTriangle | 2 |

### Note on Y coordinate
All cloud gen uses `rand.nextInt(140)` for the origin Y, meaning clouds can spawn anywhere from Y=0 to Y=139. Combined with each generator's Y spread, actual placement range varies but never exceeds ~Y=144.

### Note on XZ offset
All cloud gen uses `baseX + rand.nextInt(16) + 10` -- the +10 offset pushes generation 10 blocks beyond the standard chunk boundary, potentially placing clouds into adjacent chunks.

---

## 4. PoisenFox 1.7.10 Cloud System (Different Approach)

The PoisenFox 1.7.10 version uses a COMPLETELY DIFFERENT cloud generation approach:

### Block Classes
- `Cloud extends Block` (not BlockSnow) -- Material.cloth, lightOpacity=2, isOpaqueCube=false, no entity interaction
- `CloudRed extends Block` -- Material.cloth, isOpaqueCube=false, no entity interaction
- `CloudPendulum extends Block` -- Material.cloth, isOpaqueCube=false, `onEntityWalking: entity.motionY += 1.0F` (bounce!)
- `CloudHuge extends Block` -- Material.cloth, lightOpacity=2, bounds 5x1x5, collision passthrough
- `CloudRedHuge extends Block` -- Material.cloth, lightOpacity=2, bounds 2x2x1 collision

### PoisenFox Cloud Generation
PoisenFox does NOT use custom WorldGen classes. Instead, it uses **WorldGenFlowers** (vanilla flower generator) to place cloud blocks, called directly from biome `decorate()` methods:

- **BiomeGenTung.decorate():** `new WorldGenFlowers(Bicbiome.cloudpendulum)` -- 2 attempts/chunk
- **BiomeGenTungM.decorate():** `new WorldGenFlowers(Bicbiome.cloudpendulum)` -- 2 attempts/chunk
- **BiomeGenTMeadow.decorate():** `new WorldGenFlowers(Bicbiome.cloudpendulum)` -- 2 attempts/chunk
- **BiomeGenTYellow.decorate():** `new WorldGenFlowers(Bicbiome.cloudpendulum)` -- 2 attempts/chunk
- **BiomeGenTBlueJungle.decorate():** `new WorldGenFlowers(Bicbiome.cloudpendulum)` -- 2 attempts/chunk
- **BiomeGenTPurpleJungle.decorate():** `new WorldGenFlowers(Bicbiome.cloudpendulum)` -- 2 attempts/chunk
- **BiomeGenTNether.decorate():** `new WorldGenFlowers(Bicbiome.cloudred)` -- 2 attempts/chunk
- **BiomeGenTNetherM.decorate():** `new WorldGenFlowers(Bicbiome.cloudred)` -- 2 attempts/chunk
- **BiomeGenTNetherJungle.decorate():** `new WorldGenFlowers(Bicbiome.cloudred)` -- 2 attempts/chunk

**Key difference:** PoisenFox places clouds using flower gen (single block per attempt, needs plantable surface), while V7.0 uses custom generators that place 64 blocks per attempt in a scattered cluster pattern.

### CloudHuge / CloudRedHuge
These are registered in PoisenFox but **never placed by any worldgen**. They appear to be creative-mode-only blocks. They are NOT present in V7.0 decompiled source at all.

---

## 5. V7.0 vs PoisenFox Discrepancies

| Aspect | V7.0 Decompiled | PoisenFox 1.7.10 |
|--------|----------------|------------------|
| Block parent | BlockSnow | Block |
| Cloud gen location | mod_tungGeneration (central) | Biome.decorate() (distributed) |
| Gen algorithm | Custom WorldGenerator subclasses, 64-block scatter | WorldGenFlowers (vanilla), 1 block at a time |
| Entity effect | All 3 types: entity.x += 1.5 | Only PCL: entity.motionY += 1.0 |
| Light-based melting | Yes (BlockSnow inheritance) | No |
| CloudHuge/CloudRedHuge | Do not exist | Exist but unused in worldgen |
| Number of gen shapes | 4 distinct generators | 1 (WorldGenFlowers) |

### Which Version Is Authoritative?
V7.0 is the authoritative source (it's the actual compiled mod). PoisenFox is a partial rewrite that simplified/changed behavior. For the rebuild, use V7.0 behavior:
- All 3 cloud types have the bounce/push entity effect
- Light-based melting from BlockSnow inheritance
- Custom WorldGenerator classes with 64-block scatter patterns
- Central generation from a single IWorldGenerator class (not per-biome decorate)

---

## 6. Mapping to Rebuild Zone System

The V7.0 cloud-to-biome mapping translates to the rebuild's zone system as follows:

| V7.0 Biome | Rebuild Zone | Cloud Type | Gen Class | Count |
|-----------|-------------|-----------|-----------|-------|
| BiomeGenTungDMountain | PURPLE (mountain) | CL | WorldGenTCL | 1 |
| BiomeGenTungSland | DEATH (wasteland) | CL | WorldGenTCL | 1 |
| BiomeGenSWinter | WHITE (winter) | CL | WorldGenTCL | 1 |
| BiomeGenTungeadow | TUNG (meadow) | CL | WorldGenTCL | 1 |
| BiomeGenPlains | VANILLA (plains) | CL | WorldGenTCL | 1 |
| BiomeGenTungTMountain | TUNG (mountain) | CL | WorldGenTCL | 1 |
| BiomeGenTungGSwamp | GREEN (swamp) | CL | WorldGenTCL | 1 |
| BiomeGenTungWland | YELLOW (wasteland) | CL | WorldGenTCL | 1 |
| BiomeGenTTungJungle | TUNG (jungle) | CL | WorldGenTCL | 1 |
| BiomeGenTaiga | VANILLA (taiga) | CL | WorldGenTCL | 1 |
| BiomeGenTungGlass + variants | GLASS | PCL (column) | WorldGenPTCL | 2 |
| BiomeGenTung + variants | TUNG | PCL (wide) | WorldGenTTPCL | 6 |
| BiomeGenTungDeath + variants | NETHER/DEATH | RCL | WorldGenTRCL | 2 |

### Simplified Zone Mapping for Rebuild

| Zone Type | Cloud Block | Shape | Attempts/Chunk |
|----------|------------|-------|---------------|
| TUNG | PCL (wide) | WorldGenTTPCL | 6 |
| TUNG | CL (regular) | WorldGenTCL | 1 |
| GLASS | PCL (column) | WorldGenPTCL | 2 |
| NETHER | RCL (red) | WorldGenTRCL | 2 |
| DEATH | RCL (red) | WorldGenTRCL | 2 |
| DEATH | CL (regular) | WorldGenTCL | 1 |
| WHITE | CL (regular) | WorldGenTCL | 1 |
| PURPLE | CL (regular) | WorldGenTCL | 1 |
| YELLOW | CL (regular) | WorldGenTCL | 1 |
| GREEN | CL (regular) | WorldGenTCL | 1 |
| BLUE | (none in V7.0) | -- | -- |
| ORANGE | (none in V7.0) | -- | -- |
| RED | (none in V7.0) | -- | -- |

---

## 7. Current Rebuild Status

- **Cloud block classes:** DO NOT EXIST in current rebuild source
- **Cloud worldgen classes:** DO NOT EXIST in current rebuild source
- **Cloud textures:** ALREADY EXIST at:
  - `src/main/resources/assets/bicbiomecraft/textures/block/cloud.png`
  - `src/main/resources/assets/bicbiomecraft/textures/block/cloudred.png`
  - `src/main/resources/assets/bicbiomecraft/textures/block/cloudpendulum.png`

---

## 8. Implementation Notes for Phase 2

### Block Properties to Use
- Material: cloth (CLOTH in modern MC)
- Hardness: 0.0f
- Light opacity: 3
- Sound: cloth
- isOpaqueCube: false
- Entity collision: motionY += 1.5 (all three types in V7.0, but consider PCL-only like PoisenFox)
- Random tick: light-based melting (if sky light > 11)
- Drops: itself (1 item)

### Worldgen Architecture Decision
V7.0 uses a single central `mod_tungGeneration.generateSurface()` to handle all cloud gen with biome instanceof checks. The rebuild should wire this into the existing zone-based decoration system instead, since the rebuild uses zones rather than individual biome classes.

### CloudHuge / CloudRedHuge
Skip these. They were never placed by worldgen in either version. Creative-mode-only curiosities from PoisenFox.

### The `entity.x += 1.5` Question
In V7.0 obfuscated code, `entity.x` maps to `entity.motionY` (confirmed by BlockSnow context). The value 1.5 is the upward velocity boost. All three cloud types have this in V7.0, but PoisenFox only gives it to CloudPendulum. Decision for rebuild: all three types bounce (matching V7.0 as authoritative) or only PCL bounces (matching PoisenFox design intent). Recommend: only PCL bounces, since CL and RCL having bounce seems like V7.0 copy-paste rather than design intent.
