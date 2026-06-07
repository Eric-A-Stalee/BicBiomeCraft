# V7.0 Biome Fidelity Cross-Reference

Generated 2026-06-06 from exhaustive comparison of all 54 original V7.0 BiomeGen classes
against BiomeDefinitions.java, verified against BiomeDecoratorBicBiome.java and xz.java.

---

## 1. Block Field Decoding

| Obfuscated | Block       | ID  | How Verified |
|------------|-------------|-----|-------------|
| Block.x    | grass       | 2   | Universal topBlock; BlockBlueGrass.idDropped returns Block.y (grass drops dirt) |
| Block.y    | dirt        | 3   | Universal fillerBlock; spade effective list; ore gen WorldGenMinable targets |
| Block.H    | sand        | 12  | WorldGenSand(7, Block.H.cm); spade list; DMountain surface |
| Block.I    | gravel      | 13  | WorldGenSand(6, Block.I.cm); spade list |
| Block.P    | glass       | 20  | Glass biome top; GlassLog->4x Block.P recipe; "Glass Pillar" recipe |
| Block.T    | sandstone   | 24  | "Sandstone Pillar" recipe (3x Block.T); Wasteland surface |
| Block.aW   | ice         | 79  | Glass biome filler; pickaxe-effective; glass-on-ice = frozen crystal aesthetic |
| Block.be   | netherrack  | 87  | Death/Nether biome top; fire placement checks |
| Block.bf   | soul_sand   | 88  | Death/Nether biome filler; spade list |
| Block.au   | fire        | 51  | Placed on netherrack in Death/Nether generate() methods |

### Vanilla Tree Generator Fields (xz.java)

| Field   | Class | Identity          | Used By |
|---------|-------|-------------------|---------|
| this.O  | abj   | WorldGenTrees     | Default small oak (90% base chance) |
| this.P  | aaf   | WorldGenBigTree   | Big oak (10% base chance) |
| this.Q  | aag   | WorldGenForest    | Birch tree |
| this.R  | abh   | WorldGenSwampTree | Swamp tree (with hanging vines) |

### Other Generators

| Class | Identity | Context |
|-------|----------|---------|
| aax(false, h, 3, 3) | WorldGenHugeTrees | Vanilla huge jungle tree; h=10+rand(50-60) |
| aap(3, 0) | WorldGenShrub | Jungle shrub (log meta=3, leaf meta=0) |
| abi(id, meta) | WorldGenTallGrass | Tall grass; used in SAllTrees |
| abk | WorldGenVines | 50 vine attempts per chunk in jungle decorate() |
| aba() | WorldGenTaiga1 | Small spruce; used in TMountain |
| abg(false) | WorldGenTaiga2 | Tall spruce; used in TMountain |
| aaq | WorldGenFire | Nether fire field on xz.java |

### Entity Classes

| Class | Entity | Context |
|-------|--------|---------|
| pp | ZombiePigman | Death/Nether monsters (weight 30) |
| pt | Ghast | Death/Nether monsters (weight 30) |
| pr | MagmaCube | Death/Nether monsters (weight 5) |
| pj | Blaze | Death/Nether monsters (weight 30) |
| om | Ocelot | TungJungle monsters (weight 2) |
| ot | Wolf | BTForest/SForest/TMountain creatures |
| oi | Chicken | TungJungle/SAllTrees creatures |

---

## 2. Decorator Defaults (BiomeDecoratorBicBiome)

Any value not explicitly set in a BiomeGen class inherits these:

| Field | Default |
|-------|---------|
| treesPerChunk | 0 |
| flowersPerChunk | 2 |
| grassPerChunk | 1 |
| deadBushPerChunk | 0 |
| mushroomsPerChunk | 0 |
| reedsPerChunk | 0 |
| cactiPerChunk | 0 |
| waterlilyPerChunk | 0 |
| clayPerChunk | 1 |

---

## 3. Master Comparison Matrix

### 3A. Decorator Values Matrix

Column headers: **Tr**=treesPerChunk, **Fl**=flowersPerChunk, **Gr**=grassPerChunk, **DB**=deadBushPerChunk, **Mu**=mushroomsPerChunk, **Re**=reedsPerChunk, **Cl**=clayPerChunk, **WL**=waterlilyPerChunk, **Ca**=cactiPerChunk

Cells show `V7 -> Ours`. Matching values shown as single number. Divergences shown as `V7->Ours` with marker.

#### Active Biomes

| Original | Rebuild | Tr | Fl | Gr | DB | Mu | Re | Cl | WL | Ca |
|----------|---------|----|----|----|----|----|----|----|----|-----|
| BiomeGenTung | TUNG_BASE | 0 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungeadow | TUNG_MEADOW | -1 | 9 | 12 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungSeharra | TUNG_SAVANNA | **-999->2** | 1 | 17 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungSland | TUNG_SLAND | -999 | 3 | -999 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungRainforest | TUNG_RAINFOREST | 7 | 2 | 4 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungFIsland | TUNG_FISLAND | 10 | 2 | 3 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungATWoods | TUNG_ATWOODS | 9 | 2 | 6 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungBTForest | TUNG_BTFOREST | 7 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungFHills | TUNG_FHILLS | 7 | 1 | 5 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungGHills | TUNG_GHILLS | **0->3** | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungGlass | TUNG_GLACIER | 20 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungTMountain | TUNG_TMOUNTAIN | 10 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungDMountain | TUNG_DMOUNTAIN | **20->1** | **2->0** | 1 | **2->5** | 0 | 50 | 1 | 0 | 10 |
| BiomeGenTungGSwamp | TUNG_GSWAMP | 2 | -999 | 1 | 1 | 8 | 10 | 1 | 4 | 0 |
| BiomeGenTungJungle | TUNG_JUNGLE | 80 | 6 | 20 | 0 | 4 | 70 | 4 | 15 | 0 |
| BiomeGenTungSForest | TUNG_SFOREST | 10 | 1 | 4 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTungWland | TUNG_WLAND | **20->1** | **2->0** | 1 | **3->5** | 0 | -999 | 1 | 0 | 0 |
| BiomeGenTungDeath | TUNG_DEATH | **5->1** | **2->0** | **1->0** | 0 | **0** | 0 | **1->0** | 0 | 0 |
| BiomeGenTungPillar | TUNG_PILLAR | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenNetherPillar | NETHER_PILLAR | 10 | **2->4** | **1->4** | 0 | **6->3** | **0->3** | **1->4** | 0 | 0 |
| BiomeGenGlassPillar | GLASS_PILLAR | 10 | **2->4** | **1->4** | 0 | **0->3** | **0->3** | **1->4** | 0 | 0 |
| BiomeGenPurplePillar | PURPLE_PILLAR | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenWhitePillar | WHITE_PILLAR | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenYellowPillar | YELLOW_PILLAR | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenTungTriangle | TUNG_TRIANGLE | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenNetherTriangle | NETHER_TRIANGLE | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenGlassTriangle | GLASS_TRIANGLE | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenPurpleTriangle | PURPLE_TRIANGLE | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenWhiteTriangle | WHITE_TRIANGLE | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenYellowTriangle | YELLOW_TRIANGLE | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenSAllTrees | SALL_TREES | 100 | 10 | 24 | 0 | 10 | 70 | 10 | 20 | 0 |
| BiomeGenSBigJungle | SBIG_JUNGLE | 80 | 10 | 10 | 0 | 10 | 10 | 10 | 0 | 0 |
| BiomeGenSSnowBigJungle | SSNOW_BIG_JUNGLE | 80 | 10 | 10 | 0 | 10 | 10 | 10 | 0 | 0 |
| BiomeGenSWinter | SWINTER | 7 | 1 | 2 | 0 | 1 | 1 | 2 | 0 | 0 |
| BiomeGenSYellowForest | SYELLOW_FOREST | 10 | 4 | 4 | 0 | 3 | 3 | 4 | 0 | 0 |
| BiomeGenTTungJungle | TUNG_MEGA_JUNGLE | 80 | 6 | 20 | 0 | 4 | 70 | 4 | 15 | 0 |
| BiomeGenTNetherJungle | NETHER_MEGA_JUNGLE | 80 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTGlassJungle | GLASS_MEGA_JUNGLE | 80 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenTPurpleJungle | PURPLE_MEGA_JUNGLE | 80 | 10 | 10 | 0 | 10 | 10 | 10 | 0 | 0 |
| BiomeGenTWhiteJungle | WHITE_MEGA_JUNGLE | 80 | 10 | 10 | 0 | 10 | 10 | 10 | 0 | 0 |
| BiomeGenTYellowJungle | YELLOW_MEGA_JUNGLE | 80 | 10 | 10 | 0 | 10 | 10 | 10 | 0 | 0 |

#### Dead-Code Biomes

| Original | Rebuild | Tr | Fl | Gr | DB | Mu | Re | Cl | WL | Ca |
|----------|---------|----|----|----|----|----|----|----|----|-----|
| BiomeGenBlueGrass | BLUE_GRASS | 14 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenYellowGrass | YELLOW_GRASS | 14 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenOrangeGrass | ORANGE_GRASS | 14 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenRedGrass | RED_GRASS | 14 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenGreenGrass | GREEN_GRASS | 14 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenPurpleGrass | PURPLE_GRASS | 14 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenBlueJungle | BLUE_JUNGLE | 80 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenYellowJungle | YELLOW_JUNGLE | 80 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenOrangeJungle | ORANGE_JUNGLE | 80 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenRedJungle | RED_JUNGLE | 80 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenGreenJungle | GREEN_JUNGLE | 80 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenPurpleJungle | PURPLE_JUNGLE | 80 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| BiomeGenSwamp | DEAD_CODE_SWAMP | 2 | -999 | 1 | 1 | 8 | 10 | 1 | 4 | 0 |

---

### 3B. Surface Blocks and Tree Generator Matrix

| Original | Rebuild | surfA V7 | surfB V7 | surfA Ours | surfB Ours | Surf OK? | Tree Gen V7 | Tree Gen Ours | Tree OK? |
|----------|---------|----------|----------|------------|------------|----------|-------------|---------------|----------|
| Tung | TUNG_BASE | grass | dirt | tung_grass | tung_dirt | YES | default oak mix | null | YES |
| Tungeadow | TUNG_MEADOW | grass | dirt | tung_grass | tung_dirt | YES | rare birch/big/small | null | ~OK (trees=-1) |
| TungSeharra | TUNG_SAVANNA | grass | dirt | tung_grass | tung_dirt | YES | none | null | YES |
| TungSland | TUNG_SLAND | grass | dirt | tung_grass | tung_dirt | YES | none | null | YES |
| TungRainforest | TUNG_RAINFOREST | grass | dirt | tung_grass | tung_dirt | YES | rare birch, 25% big, else small | null | ~OK |
| TungFIsland | TUNG_FISLAND | grass | dirt | tung_grass | tung_dirt | YES | default oak mix | null | YES |
| TungATWoods | TUNG_ATWOODS | grass | dirt | tung_grass | tung_dirt | YES | default oak mix | null | YES |
| **TungBTForest** | TUNG_BTFOREST | grass | dirt | tung_grass | tung_dirt | YES | **ALWAYS birch** | **null (oak)** | **NO** |
| TungFHills | TUNG_FHILLS | grass | dirt | tung_grass | tung_dirt | YES | default oak mix | null | YES |
| TungGHills | TUNG_GHILLS | grass | dirt | tung_grass | tung_dirt | YES | default oak mix | null | YES |
| TungGlass | TUNG_GLACIER | glass | ice | glass | ice | YES | ALWAYS glass_tree | glass_tree | YES |
| **TungTMountain** | TUNG_TMOUNTAIN | grass | dirt | tung_grass | tung_dirt | YES | **spruce (taiga1/2)** | **null (oak)** | **NO** |
| TungDMountain | TUNG_DMOUNTAIN | sand | sand | sand | sand | YES | ALWAYS purple (bug) | yellow_tree | INTENTIONAL |
| TungGSwamp | TUNG_GSWAMP | grass | dirt | tung_grass | tung_dirt | YES | **ALWAYS swamp** | **null (oak)** | **NO** |
| TungJungle | TUNG_JUNGLE | grass | dirt | tung_grass | tung_dirt | YES | **swamp/big/small mix** | **null (oak)** | **NO** |
| TungSForest | TUNG_SFOREST | grass | dirt | tung_grass | tung_dirt | YES | ALWAYS white_tree | white_tree | YES |
| TungWland | TUNG_WLAND | sandstone | sandstone | sandstone | sandstone | YES | ALWAYS yellow_tree | yellow_tree | YES |
| TungDeath | TUNG_DEATH | netherrack | soul_sand | netherrack | soul_sand | YES | nether_tree + fire | nether_tree | PARTIAL |
| TungPillar | TUNG_PILLAR | grass | dirt | tung_grass | tung_dirt | YES | pillar + tung mix | tung_pillar_tree | PARTIAL |
| **NetherPillar** | NETHER_PILLAR | netherrack | soul_sand | netherrack | soul_sand | YES | pillar + nether + fire | nether_pillar_tree | PARTIAL |
| GlassPillar | GLASS_PILLAR | glass | ice | glass | ice | YES | pillar + glass mix | glass_pillar_tree | PARTIAL |
| PurplePillar | PURPLE_PILLAR | grass | dirt | tung_grass | tung_dirt | YES | pillar + purple mix | purple_pillar_tree | PARTIAL |
| WhitePillar | WHITE_PILLAR | grass | dirt | tung_grass | tung_dirt | YES | pillar + white mix | white_pillar_tree | PARTIAL |
| YellowPillar | YELLOW_PILLAR | grass | dirt | tung_grass | tung_dirt | YES | pillar + yellow mix | yellow_pillar_tree | PARTIAL |
| TungTriangle | TUNG_TRIANGLE | grass | dirt | tung_grass | tung_dirt | YES | triangle + tung mix | tung_triangle_tree | PARTIAL |
| NetherTriangle | NETHER_TRIANGLE | netherrack | soul_sand | netherrack | soul_sand | YES | triangle + nether + fire | nether_triangle_tree | PARTIAL |
| GlassTriangle | GLASS_TRIANGLE | glass | ice | glass | ice | YES | triangle + glass mix | glass_triangle_tree | PARTIAL |
| PurpleTriangle | PURPLE_TRIANGLE | grass | dirt | tung_grass | tung_dirt | YES | triangle + purple mix | purple_triangle_tree | PARTIAL |
| WhiteTriangle | WHITE_TRIANGLE | grass | dirt | tung_grass | tung_dirt | YES | triangle + white mix | white_triangle_tree | PARTIAL |
| YellowTriangle | YELLOW_TRIANGLE | grass | dirt | tung_grass | tung_dirt | YES | triangle + yellow mix | yellow_triangle_tree | PARTIAL |
| **SAllTrees** | SALL_TREES | grass | dirt | tung_grass | tung_dirt | YES | **8-type mix** | **null (oak)** | **NO** |
| **SBigJungle** | SBIG_JUNGLE | grass | dirt | tung_grass | tung_dirt | YES | **vanilla huge jungle** | **null (oak)** | **NO** |
| **SSnowBigJungle** | SSNOW_BIG_JUNGLE | grass | dirt | tung_grass | tung_dirt | YES | **vanilla huge jungle** | **null (oak)** | **NO** |
| SWinter | SWINTER | grass | dirt | tung_grass | tung_dirt | YES | ALWAYS white_tree | white_tree | YES |
| **SYellowForest** | SYELLOW_FOREST | grass | dirt | tung_grass | tung_dirt | YES | **yellow + vanilla mix** | **null (oak)** | **NO** |
| TTungJungle | TUNG_MEGA_JUNGLE | grass | dirt | tung_grass | tung_dirt | YES | tung + tung_huge mix | tung_huge_tree | PARTIAL |
| TNetherJungle | NETHER_MEGA_JUNGLE | netherrack | soul_sand | netherrack | soul_sand | YES | nether + nether_huge + fire | nether_huge_tree | PARTIAL |
| TGlassJungle | GLASS_MEGA_JUNGLE | glass | ice | glass | ice | YES | glass + glass_huge mix | glass_huge_tree | PARTIAL |
| TPurpleJungle | PURPLE_MEGA_JUNGLE | grass | dirt | tung_grass | tung_dirt | YES | purple + purple_huge mix | purple_huge_tree | PARTIAL |
| TWhiteJungle | WHITE_MEGA_JUNGLE | grass | dirt | tung_grass | tung_dirt | YES | white + white_huge mix | white_huge_tree | PARTIAL |
| TYellowJungle | YELLOW_MEGA_JUNGLE | grass | dirt | tung_grass | tung_dirt | YES | yellow + yellow_huge mix | yellow_huge_tree | PARTIAL |
| BlueGrass | BLUE_GRASS | blue_grass | dirt | tung_grass | tung_dirt | ~OK | white shrub/tree mix | white_tree | PARTIAL |
| YellowGrass | YELLOW_GRASS | yellow_grass | dirt | tung_grass | tung_dirt | ~OK | yellow shrub/tree mix | yellow_tree | PARTIAL |
| OrangeGrass | ORANGE_GRASS | orange_grass | dirt | tung_grass | tung_dirt | ~OK | nether shrub/tree mix | nether_tree | PARTIAL |
| RedGrass | RED_GRASS | red_grass | dirt | tung_grass | tung_dirt | ~OK | nether shrub/tree mix | nether_tree | PARTIAL |
| GreenGrass | GREEN_GRASS | green_grass | dirt | tung_grass | tung_dirt | ~OK | yellow shrub/tree mix | yellow_tree | PARTIAL |
| PurpleGrass | PURPLE_GRASS | purple_grass | dirt | tung_grass | tung_dirt | ~OK | purple shrub/tree mix | purple_tree | PARTIAL |
| BlueJungle | BLUE_JUNGLE | blue_grass | dirt | tung_grass | tung_dirt | ~OK | white shrub/huge/tree | white_huge_tree | PARTIAL |
| YellowJungle | YELLOW_JUNGLE | yellow_grass | dirt | tung_grass | tung_dirt | ~OK | yellow shrub/huge/tree | yellow_huge_tree | PARTIAL |
| OrangeJungle | ORANGE_JUNGLE | orange_grass | dirt | tung_grass | tung_dirt | ~OK | nether shrub/huge/tree | nether_huge_tree | PARTIAL |
| RedJungle | RED_JUNGLE | red_grass | dirt | tung_grass | tung_dirt | ~OK | nether shrub/huge/tree | nether_huge_tree | PARTIAL |
| GreenJungle | GREEN_JUNGLE | green_grass | dirt | tung_grass | tung_dirt | ~OK | yellow shrub/huge/tree | yellow_huge_tree | PARTIAL |
| PurpleJungle | PURPLE_JUNGLE | purple_grass | dirt | tung_grass | tung_dirt | ~OK | purple shrub/huge/tree | purple_huge_tree | PARTIAL |
| Swamp | DEAD_CODE_SWAMP | grass | dirt | tung_grass | tung_dirt | YES | **ALWAYS swamp** | **null (oak)** | **NO** |

---

### 3C. Spawn Lists Matrix

V7 default spawn lists (inherited unless overridden):
- **J (monsters):** Spider(10), Zombie(10), Skeleton(10), Creeper(10), Enderman(10), Slime(1)
- **K (creatures):** Sheep(12), Pig(10), Chicken(10), Cow(8)
- **L (water):** Squid(10)

| Original | Rebuild | Monsters (J) V7 | Monsters Ours | Creatures (K) V7 | Creatures Ours | Water (L) V7 | Water Ours |
|----------|---------|----------------|---------------|-----------------|----------------|-------------|------------|
| Tung | TUNG_BASE | cleared + SE(2)+TM(2) | TUNG_MONS | cleared | **TUNG_CREA** | cleared | NO_SPAWNS |
| Tungeadow | TUNG_MEADOW | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungSeharra | TUNG_SAVANNA | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungSland | TUNG_SLAND | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungRainforest | TUNG_RAINFOREST | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungFIsland | TUNG_FISLAND | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungATWoods | TUNG_ATWOODS | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungBTForest | TUNG_BTFOREST | default | TUNG_MONS | default **+ Wolf(5)** | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungFHills | TUNG_FHILLS | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungGHills | TUNG_GHILLS | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungGlass | TUNG_GLACIER | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungTMountain | TUNG_TMOUNTAIN | default | TUNG_MONS | default **+ Wolf(8)** | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungDMountain | TUNG_DMOUNTAIN | default | TUNG_MONS | **cleared** | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungGSwamp | TUNG_GSWAMP | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungJungle | TUNG_JUNGLE | default **+ Ocelot(2)** | TUNG_MONS | default **+ Chicken(10)** | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungSForest | TUNG_SFOREST | default | TUNG_MONS | default **+ Wolf(5)** | **TUNG_CREA** | default | **NO_SPAWNS** |
| TungWland | TUNG_WLAND | default | TUNG_MONS | **cleared** | **TUNG_CREA** | default | **NO_SPAWNS** |
| **TungDeath** | TUNG_DEATH | cleared + **PZ(30)+Gh(30)+MC(5)+TM(1)+SE(1)+Bl(30)** | **DEATH_MONS** | cleared | **TUNG_CREA** | default | **NO_SPAWNS** |
| SAllTrees | SALL_TREES | default **+ Ocelot(4)** | TUNG_MONS | default **+ Chicken(14)** | **TUNG_CREA** | default | **NO_SPAWNS** |
| SBigJungle | SBIG_JUNGLE | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| SSnowBigJungle | SSNOW_BIG_JUNGLE | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| SWinter | SWINTER | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| SYellowForest | SYELLOW_FOREST | default | TUNG_MONS | default | **TUNG_CREA** | default | **NO_SPAWNS** |
| TTungJungle | TUNG_MEGA_JUNGLE | cleared + SE(2)+TM(2) | TUNG_MONS | cleared | **TUNG_CREA** | cleared | NO_SPAWNS |
| TNetherJungle | NETHER_MEGA_JUNGLE | cleared + **PZ(30)+Gh(30)+MC(5)+TM(1)+SE(1)+Bl(30)** | **DEATH_MONS** | cleared | **TUNG_CREA** | default | **NO_SPAWNS** |

Key: SE=SoulEater, TM=TungMonster, PZ=PigZombie, Gh=Ghast, MC=MagmaCube, Bl=Blaze

**TUNG_MONSTERS** = SoulEater(2) + TungMonster(2)
**TUNG_CREATURES** = Wonderer(8,1,3) + Ninja(6,1,2) -- rebuild additions, not in V7
**DEATH_MONSTERS** = PigZombie(5) + Ghast(5) + MagmaCube(2) + SoulEater(2) + TungMonster(2) -- **MISSING Blaze, WRONG weights**

---

### 3D. Custom Behavior Matrix

| Original | Rebuild | Vines (50/chunk) | Fire Gen (64/chunk) | Notes |
|----------|---------|-----------------|-------------------|-------|
| TungDeath | TUNG_DEATH | no | **YES -> not modeled** | Fire placed on netherrack in generate() |
| NetherPillar | NETHER_PILLAR | no | **YES -> not modeled** | Fire placed on netherrack in generate() |
| NetherTriangle | NETHER_TRIANGLE | no | **YES -> not modeled** | Fire placed on netherrack in generate() |
| TNetherJungle | NETHER_MEGA_JUNGLE | **YES -> not modeled** | **YES -> not modeled** | Both vines AND fire |
| TGlassJungle | GLASS_MEGA_JUNGLE | **YES -> not modeled** | no | |
| TTungJungle | TUNG_MEGA_JUNGLE | **YES -> not modeled** | no | |
| TPurpleJungle | PURPLE_MEGA_JUNGLE | **YES -> not modeled** | no | |
| TWhiteJungle | WHITE_MEGA_JUNGLE | **YES -> not modeled** | no | |
| TYellowJungle | YELLOW_MEGA_JUNGLE | **YES -> not modeled** | no | |
| SAllTrees | SALL_TREES | **YES -> not modeled** | no | |
| BlueJungle | BLUE_JUNGLE | **YES -> not modeled** | no | dead code |
| YellowJungle | YELLOW_JUNGLE | **YES -> not modeled** | no | dead code |
| OrangeJungle | ORANGE_JUNGLE | **YES -> not modeled** | no | dead code |
| RedJungle | RED_JUNGLE | **YES -> not modeled** | no | dead code |
| GreenJungle | GREEN_JUNGLE | **YES -> not modeled** | no | dead code |
| PurpleJungle | PURPLE_JUNGLE | **YES -> not modeled** | no | dead code |

BiomeDefinition has no fields for vine or fire generation. These must be handled in the implementation layer.

---

### 3E. Tree Generator Cross-Color Mapping

The original mod deliberately assigns tree types that differ from the biome's own color family.

| Biome Color/Theme | Tree Color Used | Explanation |
|-------------------|----------------|-------------|
| Blue grass/jungle | **White** trees | Blue biomes get white trees (cross-color) |
| Green grass/jungle | **Yellow** trees | Green biomes get yellow trees (cross-color) |
| Orange grass/jungle | **Nether** trees | Orange biomes get nether trees (cross-color) |
| Red grass/jungle | **Nether** trees | Red biomes get nether trees (cross-color) |
| Yellow grass/jungle | Yellow trees | Same color |
| Purple grass/jungle | Purple trees | Same color |
| SForest | **White** trees | Snow forest = white trees |
| SWinter | **White** trees | Winter = white trees |
| SYellowForest | **Yellow** + vanilla | Mixed |
| BTForest | **Birch** (vanilla) | Only vanilla birch tree biome |
| TMountain | **Spruce** (vanilla) | Only vanilla spruce tree biome |
| DMountain | **Purple** (V7 bug) | Both random branches return same tree; our rebuild uses yellow |
| Wasteland | **Yellow** trees | Sandstone + yellow trees |
| Death/Nether | **Nether** trees + fire | Netherrack + nether trees |
| Glacier/Glass | **Glass** trees | Glass + glass trees |
| SAllTrees | **ALL 8 types** | Huge/big/shrub/swamp/purple/white/yellow/small |

Our rebuild correctly preserves these mappings in the treeGeneratorId field for most biomes. The failures are the biomes that need multiple tree types or vanilla generators (see findings below).

---

## 4. Findings

### Confirmed Bugs in BiomeDefinitions.java

#### F1. DEATH_MONSTERS is wrong (CRITICAL)

Original TungDeath/TNetherJungle spawn list:
```
PigZombie(30,4,4), Ghast(30,4,4), MagmaCube(5,4,4),
TungMonster(1,4,4), SoulEater(1,4,4), Blaze(30,4,4)
```

Our DEATH_MONSTERS:
```
PigZombie(5,4,4), Ghast(5,4,4), MagmaCube(2,4,4),
SoulEater(2,4,4), TungMonster(2,4,4)
```

**Blaze is missing entirely. All weights are wrong.** Nether biome mobs should massively outnumber custom mobs (30:1 ratio), not be roughly equal (5:2).

#### F2. BTForest tree gen is wrong (CRITICAL)

BiomeGenTungBTForest's `a(Random)`:
```java
if (random.nextInt(1) == 0) return this.Q;  // nextInt(1) ALWAYS returns 0
if (random.nextInt(9001) == 0) return this.P; // never reached
return this.O; // never reached
```
This always returns `this.Q` = birch (WorldGenForest). Our TUNG_BTFOREST has `treeGeneratorId=null`, which defaults to oak. The BT Forest should be a **birch forest**.

#### F3. TMountain tree gen is wrong (CRITICAL)

BiomeGenTungTMountain's `a(Random)`:
```java
if (random.nextInt(3) == 0) return new aba(); // 33% small spruce
return new abg(false); // 67% tall spruce
```
This always generates spruce/taiga trees. Our TUNG_TMOUNTAIN has `treeGeneratorId=null`, which defaults to oak. The Tung Mountain should have **spruce trees**.

#### F4. Nether/Glass Pillar decorator values wrong (SIGNIFICANT)

BiomeGenNetherPillar only explicitly sets `treesPerChunk=10` and `mushroomsPerChunk=6`. All other values should be BiomeDecoratorBicBiome defaults. Our NETHER_PILLAR copies the "shared pillar template" (flowers=4, grass=4, reeds=3, clay=4, mushrooms=3), which is wrong.

Same issue for BiomeGenGlassPillar: only sets `treesPerChunk=10`, rest should be defaults.

#### F5. GSwamp/Swamp tree gen wrong (SIGNIFICANT)

Both BiomeGenTungGSwamp and BiomeGenSwamp always return `this.R` = WorldGenSwampTree. Our definitions use `treeGeneratorId=null`, defaulting to oak. Swamps should have **swamp trees** (with hanging vines).

#### F6. TungJungle tree gen wrong (SIGNIFICANT)

BiomeGenTungJungle mixes swamp tree (50%), big oak (50%), and small oak (fallback). Our definition uses null. This jungle should NOT use default oak -- it should have the swamp/big/small mix that gives jungles their distinctive canopy.

#### F7. SAllTrees/SBigJungle/SSnowBigJungle/SYellowForest tree gen wrong (SIGNIFICANT)

These biomes all have specific tree generators that our definitions don't capture:
- **SAllTrees**: 8-way mix of huge/big/shrub/swamp/purple/white/yellow/small oak
- **SBigJungle**: Always vanilla huge jungle trees
- **SSnowBigJungle**: Always vanilla huge jungle trees
- **SYellowForest**: 50% yellow, 50% big oak, else small oak

All four use `treeGeneratorId=null` in our definitions.

### Structural Gaps in BiomeDefinition

#### G1. Single treeGeneratorId cannot express multi-tree biomes

12 of the 54 biomes use pillar/triangle + normal tree alternation (50/50 mix). The single `treeGeneratorId` field only captures one tree type. This affects all 12 geometric biomes.

More critically, SAllTrees needs 8 tree types, and all color grass biomes need shrub+normal mixes.

The implementation layer must handle multi-tree selection; the data layer's single field is insufficient.

#### G2. No vine generation field

13 biomes add 50 vine generation attempts per chunk. BiomeDefinition has no `vinesPerChunk` field.

#### G3. No fire generation field

4 nether biomes have a `generate()` override that places 64 fire blocks on netherrack per chunk. BiomeDefinition has no `firePerChunk` field.

### Systemic Spawn Divergences (Design Decisions, Not Bugs)

The rebuild globally replaces vanilla spawn lists with custom-only spawns:
- All biomes get TUNG_MONSTERS (SoulEater+TungMonster) instead of vanilla mobs
- All biomes get TUNG_CREATURES (Wonderer+Ninja) instead of vanilla animals
- All biomes get NO_SPAWNS for water creatures

This is a design decision, but it means:
- **Wolf** (present in BTForest, SForest, TMountain originals) is entirely absent
- **Ocelot** (present in TungJungle, SAllTrees originals) is entirely absent
- **Chicken boost** (extra chickens in TungJungle, SAllTrees) is absent
- All vanilla hostile mobs (spider/zombie/skeleton/creeper/enderman/slime) are absent from non-Death biomes
- All vanilla passive mobs (sheep/pig/chicken/cow) are absent

### Intentional Design Changes (Documented in Code)

| Change | V7 | Ours | Rationale |
|--------|-----|------|-----------|
| TUNG_SAVANNA trees | -999 | 2 | Tinted vanilla tree system needs some trees |
| TUNG_WLAND trees | 20 | 1 | Wasteland should be barren |
| TUNG_DEATH trees | 5 | 1 | Death should be desolate |
| TUNG_DMOUNTAIN trees | 20 | 1 | Deserts are sparse |
| TUNG_DMOUNTAIN deadBush | 2 | 5 | Deserts have lots of dead bushes |
| TUNG_WLAND deadBush | 3 | 5 | Wastelands have lots of dead bushes |
| TUNG_DMOUNTAIN tree gen | purple | yellow | Original was copy-paste bug; yellow matches desert |
| TUNG_GHILLS trees | 0 | 3 | Scattered trees on hillsides |
| TUNG_DEATH flowers/grass/clay | 2/1/1 | 0/0/0 | Hellscape shouldn't have flowers/grass |
| TUNG_DMOUNTAIN flowers | 2 | 0 | Deserts don't have flowers |
| TUNG_WLAND flowers | 2 | 0 | Wastelands don't have flowers |
