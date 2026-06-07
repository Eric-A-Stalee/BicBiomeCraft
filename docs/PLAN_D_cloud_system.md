# Plan D: Cloud System Deep Investigation + Implementation

## Goal
First: deeply understand cloud blocks and worldgen from original source.
Then: implement cloud blocks and worldgen for geometric biomes.

## Depends On
Nothing — independent of other plans.

## PHASE 1: Investigation (DO NOT IMPLEMENT YET)

Read EVERY line of these files. Document exact behavior, not summaries:

### Cloud Block Classes
```
decompiled/v7.0/tungmod2/common/BlockCL.java
decompiled/v7.0/tungmod2/common/BlockRCL.java
decompiled/v7.0/tungmod2/common/BlockPCL.java
```

For each, document:
- What class does it extend? (BlockLeaves? Block? Custom?)
- Material type
- Hardness, light opacity, light level
- isOpaqueCube() return
- Collision behavior (addCollisionBoxesToList override?)
- Entity interaction (onEntityWalking, onEntityCollidedWithBlock)
- Random tick behavior (light-based melting?)
- Render type (cross? solid? custom?)

### Cloud Huge Variants
```
decompiled/v7.0/tungmod2/common/CloudHuge.java (if exists at this path)
decompiled/v7.0/tungmod2/common/CloudRedHuge.java (if exists)
```
Check PoisenFox reference too:
```
reference/PoisenFox-1.7.10/src/main/java/com/tung/bicbiomecraft/CloudHuge.java
reference/PoisenFox-1.7.10/src/main/java/com/tung/bicbiomecraft/CloudRedHuge.java
```

### Cloud WorldGen
```
decompiled/v7.0/tungmod2/common/WorldGenTTPCL.java
decompiled/v7.0/tungmod2/common/WorldGenTRCL.java
```

For each, document:
- Loop count (how many block placements attempted)
- XZ spread (how far from origin)
- Y spread (vertical range)
- Placement validation (what block checks are done before placing)
- Which cloud block type is placed

### WHERE Cloud Gen Is Called
This is the KEY unknown. Search:
```bash
grep -rn "TTPCL\|TRCL\|WorldGenTTPCL\|WorldGenTRCL\|cloudGen\|CL\b" decompiled/v7.0/ --include="*.java"
```
Check ALL geometric biome classes for decoration overrides.
Check BiomeDecoratorBicBiome for any cloud-related code.
Check mod_tung.java for any worldgen registration.
Check the obfuscated files (ln.java, xe.java, etc.) for cloud references.

The previous analysis said cloud gen is NOT in BiomeDecoratorBicBiome. Find where it IS.

## PHASE 2: Implementation (after investigation is reviewed)

### Cloud Blocks
- 3 types: Cloud (CL), Red Cloud (RCL), Pendulum Cloud (PCL)
- Register in ModBlocks
- Properties based on investigation (material, hardness, light, transparency)
- PCL: onEntityWalking → motionY += 1.0 (bounce upward)
- Textures: cloud.png, cloudred.png, cloudpendulum.png (already exist)
- Block models: solid cube, semi-transparent

### Cloud WorldGen Feature
- Custom Feature class for cloud placement
- Shape variants based on WorldGenTTPCL/WorldGenTRCL algorithms
- Wire into geometric biome decoration based on zone type:
  - CL → tung/mountain/winter geometric biomes
  - PCL → glass/tung geometric biomes  
  - RCL → nether/death geometric biomes

### Huge Cloud Variants
- CloudHuge: 5x1x5 bounds
- CloudRedHuge: same but red
- How are these placed? Separate worldgen? Or same gen with size parameter?

## Verification
- Find geometric pillar or triangle biome
- Cloud blocks should generate at various heights
- Walk on cloud → no fall through (or specific collision behavior)
- Walk on PCL → bounce upward
- Clouds render semi-transparent with correct textures
- Correct cloud type per zone color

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
