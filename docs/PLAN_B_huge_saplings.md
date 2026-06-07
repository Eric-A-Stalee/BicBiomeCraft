# Plan B: Implement Huge Saplings

## Goal
Add 6 huge sapling block types that grow into huge trees from single-block placement.

## Depends On
Nothing — can start independently. But Plan C depends on this.

## Ground Truth
Read these THOROUGHLY before implementing:
- `decompiled/v7.0/tungmod2/common/BlockHugeTungSapling.java`
- `decompiled/v7.0/tungmod2/common/BlockHugeYellowSapling.java`
- `decompiled/v7.0/tungmod2/common/BlockHugeGlassSapling.java`
- `decompiled/v7.0/tungmod2/common/BlockHugeNetherSapling.java`
- `decompiled/v7.0/tungmod2/common/BlockHugePurpleSapling.java`
- `decompiled/v7.0/tungmod2/common/BlockHugeWhiteSapling.java`
- `decompiled/v7.0/tungmod2/common/mod_tung.java` lines 242-247 (registration + texture indices)
- `docs/V7_MISSING_CONTENT_ANALYSIS.md` section on huge saplings (verify against source)

## Original Behavior (VERIFY against decompiled source)
- Extend BlockBush (sapling-like)
- Single block placement (NOT 2x2 like vanilla jungle)
- Two-stage growth: metadata bit 3 flag, then grow on second 1-in-7 random tick
- Tree height: 10 + random.nextInt(60) = 10-70 blocks tall
- 6 types matching 6 tree families: tung, nether, glass, purple, white, yellow
- Leaf drops: when a leaf drops a sapling, 10% chance it's the huge variant instead of normal

## Textures (already exist, need renaming)
- image_part_001.png → huge_glass_sapling.png (sprite index 0)
- image_part_002.png → huge_nether_sapling.png (sprite index 1)
- image_part_003.png → huge_tung_sapling.png (sprite index 2)
- image_part_004.png → huge_purple_sapling.png (sprite index 3)
- image_part_005.png → huge_white_sapling.png (sprite index 4)
- hugeyellowsapling.png → already named (sprite index 5)

## Implementation Approach

### Option 1 (preferred): Extend ParameterizedSaplingBlock
Add `isHuge` boolean to existing sapling system. When isHuge=true:
- Growth triggers HUGE shape tree generation
- Different texture

### Option 2: Separate HugeSaplingBlock class
More code but cleaner separation.

### Data Layer Changes
- Add huge sapling definitions to TreeDefinitions.java (or flag on existing TreeDefinition)
- Each tree family gets a `hugeSaplingBlockId` field

### Impl Layer Changes
- ParameterizedSaplingBlock: add huge growth path → HUGE shape via ParameterizedTreeGenerator
- ParameterizedLeafBlock: modify drop logic → 10% of sapling drops are huge variant
- ModBlocks: register 6 huge sapling blocks
- Dynamic model: add huge saplings to TintedBlockModelLoader (cross shape, unique textures)

## Verification
- Place huge sapling, bonemeal → grows into 10-70 block tall tree with correct log/leaf
- Break leaves of each family → occasionally drops huge sapling (verify 10% rate)
- Each family: tung/nether/glass/purple/white/yellow matches correct blocks
- Huge sapling renders with correct texture (not tinted vanilla)

## After Completion
Update `docs/UNCOMMITTED_CHANGES_TRACKER.md`.
Write `AGENT_SUMMARY.md` to workspace.

---

## MANDATORY: Launch Verification
After ALL changes, the agent MUST:
1. Build: `cd /home/eas/BicBiomeCraft-1.14.4-dev && ./build-dev.sh build` — 0 errors
2. Launch: `timeout 120 ./build-dev.sh runClient 2>&1 | tail -30`
3. Verify client reaches main menu (look for sound engine, texture atlas, Realms checker)
4. Kill Minecraft after verification (timeout handles it)
5. If launch fails, fix the issue before reporting completion
