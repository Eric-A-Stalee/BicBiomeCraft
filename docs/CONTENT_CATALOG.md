# BicBiomeCraft Content Catalog

Definitive reference for all content extracted from the original BicBiomeCraft mod. Covers materials, blocks, items, entities, biomes, ore generation, and known bugs.

---

## Migration State (as of 2026-06-08, mc/1.18.2)

This section tracks which original content is implemented in the 1.18.2 branch.

### Blocks

| Category | Original Count | 1.18.2 Status | Notes |
|----------|:---:|---|---|
| Tree blocks (logs, leaves, saplings) | 18 | IMPLEMENTED | ParameterizedLogBlock, ParameterizedLeafBlock, ParameterizedSaplingBlock |
| Huge saplings | 8 | IMPLEMENTED | ParameterizedHugeSaplingBlock (6 families) |
| Colored grass | 6 | IMPLEMENTED (variant) | ParameterizedGrassBlock — 10 zone colors (not 6) replacing the original 6-block approach; DH-compatible |
| Ore blocks | 8 | IMPLEMENTED | ParameterizedOreBlock |
| Plants | 4 | IMPLEMENTED | BicPlantBlock (yamariki, hamuraika, sajamila, reyuki) |
| Moss | 2 | IMPLEMENTED | BicMossBlock |
| Clouds | 3 | IMPLEMENTED | CloudBlock (Cloud, RedCloud, PendulumCloud); height y=192–232, density 0.2–0.5 |
| Portal blocks | 2 | NOT YET | PeniumPortal, PeniumFrame pending |
| TungPillar (12 metadata variants) | 1 | NOT YET | Complex metadata block; deferred |
| TungConverter | 2 | NOT YET | TungConverterIdle, TungConverterActive (machine block) |
| PeniumGrass | 1 | NOT YET | |

### Items

| Category | Original Count | 1.18.2 Status |
|----------|:---:|---|
| Tool sets (7 materials × 5 tools) | 35 | IMPLEMENTED |
| Armor sets (7 materials × 4 pieces) | 28 | IMPLEMENTED |
| Ingots/crystals | 7 | IMPLEMENTED (ParameterizedIngot) |
| Tung set (tools + armor + special) | 12 | IMPLEMENTED |
| Staffs | 12 | IMPLEMENTED (ParameterizedStaff) |
| Turret items | 19 | IMPLEMENTED |

### Entities

| Category | 1.18.2 Status | Notes |
|---|---|---|
| TungMonster | IMPLEMENTED | Extends EntityEvilMob |
| TungSoulEater | IMPLEMENTED | Extends EntityEvilMob |
| EntityTung (boss) | IMPLEMENTED | Custom EntityTungFireball |
| EntityWonderer | IMPLEMENTED | |
| EntityNinja | IMPLEMENTED | |
| EntityGiantNinja | NOT YET | |
| Turret entities (12) | IMPLEMENTED | EntityTungTurret |
| Projectiles (14+) | IMPLEMENTED | ParameterizedProjectile |

### Ore Generation (1.18.2 corrections)

Original had 30 veins/chunk for all overworld ores — grossly overpowered (Bug #8 in Known Bugs).
1.18.2 corrects to: **10 veins/chunk, vein size 5, Y range -64 to 72** for standard ores.
Nether-only ores (Whlopmore, Crevbura, Penoium) remain biome-gated.

---

---

## Table of Contents

1. [Material Stats](#material-stats)
   - [Tool Materials](#tool-materials)
   - [Armor Materials](#armor-materials)
   - [Special Effects](#special-effects)
2. [Blocks](#blocks)
   - [Tree Blocks](#tree-blocks)
   - [Huge Saplings](#huge-saplings)
   - [Colored Grass](#colored-grass)
   - [Ore Blocks](#ore-blocks)
   - [Plants](#plants)
   - [Moss](#moss)
   - [Clouds](#clouds)
   - [Portal](#portal)
   - [Special Blocks](#special-blocks)
3. [Items](#items)
   - [Tung Set](#tung-set)
   - [Staffs](#staffs)
   - [Ingots and Crystals](#ingots-and-crystals)
   - [Armor Sets](#armor-sets)
   - [Tool Sets](#tool-sets)
   - [Turret Items](#turret-items)
4. [Entities](#entities)
   - [Mobs](#mobs)
   - [Projectiles](#projectiles)
   - [World-Spawnable Mobs](#world-spawnable-mobs)
5. [Biomes](#biomes)
   - [Registration System](#registration-system)
   - [Terrain Layer Prefixes](#terrain-layer-prefixes)
   - [Active BiomeGen Classes](#active-biomegen-classes)
   - [Dead Code BiomeGen Classes](#dead-code-biomegen-classes)
   - [The "220+ Biomes" Claim](#the-220-biomes-claim)
6. [Ore Generation](#ore-generation)
7. [Known Bugs in Original](#known-bugs-in-original)

---

## Material Stats

### Tool Materials

Registered via `EnumHelper.addToolMaterial`. Parameters: name, harvestLevel, durability, miningSpeed, attackDamage, enchantability.

| Material | Harvest Level | Durability | Mining Speed | Attack Damage | Enchantability |
|----------|:------------:|:----------:|:------------:|:-------------:|:--------------:|
| Harmura | 2 | 232 | 5.0 | 2.0 | 5 |
| Skinkium | 3 | 500 | 7.0 | 2.0 | 5 |
| Wakadewia (v7.0: Wawokinium) | 2 | 500 | 12.0 | 4.0 | 7 |
| BicBoinium | 2 | 300 | 10.0 | 3.0 | 5 |
| Whlopmore | 2 | 3000 | 19.0 | 4.5 | 5 |
| Crevbura | 2 | 2500 | 18.0 | 4.5 | 5 |
| Penoium | 2 | 2500 | 15.0 | 4.0 | 5 |
| Tung | 20 | 5000 | 20.0 | 5.0 | 5 |

### Armor Materials

Registered via `EnumHelper.addArmorMaterial`. Parameters: name, durability, [head, chest, legs, boots], enchantability.

| Material | Durability | Head | Chest | Legs | Boots | Total Protection | Enchantability |
|----------|:----------:|:----:|:-----:|:----:|:-----:|:----------------:|:--------------:|
| Harmura | 200 | 2 | 3 | 3 | 2 | 10 | 9 |
| Skinkium | 300 | 3 | 5 | 4 | 2 | 14 | 5 |
| BicBoinium | 400 | 3 | 7 | 6 | 2 | 18 | 5 |
| Wakadewia (Wawokinium) | 800 | 6 | 10 | 4 | 4 | 24 | 4 |
| Whlopmore | 700 | 4 | 9 | 9 | 4 | 26 | 8 |
| Crevbura | 750 | 4 | 9 | 8 | 4 | 25 | 6 |
| Penoium | 700 | 6 | 9 | 7 | 4 | 26 | 6 |
| Tung | 1000 | 4 | 7 | 5 | 4 | 20 | 7 |

> **Note:** Tung armor was deliberately nerfed. Original values were {4, 10, 8, 4} = 26 total protection, with the source comment "Make less op."

### Special Effects

| Material | Weapon Effect |
|----------|--------------|
| Wakadewia | Fire effect on hit |
| Crevbura | Wither effect on hit |
| All others | No special effect |

---

## Blocks

Block IDs 172–226, 56 total.

### Tree Blocks

18 blocks total. Six tree types: Tung, Nether, Glass, Purple, White, Yellow.

**Logs**

| Block | ID |
|-------|----|
| TungLog | 226 |
| NetherLog | 176 |
| GlassLog | 178 |
| PurpleLog | 180 |
| WhiteLog | 182 |
| YellowLog | 184 |

**Leaves**

| Block | ID |
|-------|----|
| TungLeaf | 172 |
| NetherLeaf | 177 |
| GlassLeaf | 179 |
| PurpleLeaf | 181 |
| WhiteLeaf | 183 |
| YellowLeaf | 185 |

**Saplings**

| Block | ID |
|-------|----|
| TungSapling | 175 |
| NetherSapling | 186 |
| GlassSapling | 187 |
| PurpleSapling | 188 |
| WhiteSapling | 189 |
| YellowSapling | 190 |

### Huge Saplings

8 blocks total.

| Block | ID | Notes |
|-------|----|-------|
| HugeTungSapling | 191 | |
| HugeNetherSapling | 192 | |
| HugeGlassSapling | 193 | |
| HugePurpleSapling | 194 | |
| HugeWhiteSapling | 195 | |
| HugeYellowSapling | 196 | |
| HugeTestSapling | 206 | Displays as "Huge Yellow Sapling" (bug) |
| HugeTestShrubSapling | 207 | Displays as "Huge Yellow Sapling" (bug) |

### Colored Grass

6 blocks total.

| Block | ID | Notes |
|-------|----|-------|
| BlueGrass | 197 | |
| YellowGrass | 198 | |
| OrangeGrass | 199 | |
| PurpleGrass | 200 | |
| RedGrass | 201 | |
| GreenGrass | 202 | Displays as "Pink Grass" (bug) |

### Ore Blocks

8 blocks total.

| Block | ID |
|-------|----|
| Wawokinium | 208 |
| BicBoinium | 209 |
| Skinkium | 210 |
| Harmura | 211 |
| Whlopmore | 212 |
| Crevbura | 213 |
| Penoium | 214 |
| TungOre | 225 |

### Plants

4 blocks total.

| Block | ID |
|-------|----|
| Yamariki | 215 |
| hamuraika | 216 |
| sajamila | 217 |
| reyuki | 218 |

### Moss

2 blocks total.

| Block | ID |
|-------|----|
| Moss | 219 |
| Moss2 | 220 |

### Clouds

3 blocks total.

| Block | ID |
|-------|----|
| CL / Cloud | 221 |
| RCL / RedCloud | 222 |
| PCL / ParallelCloud | 224 |

### Portal

2 blocks total.

| Block | ID |
|-------|----|
| PeniumPortal | 203 |
| PeniumFrame | 204 |

### Special Blocks

5 blocks total.

| Block | ID | Notes |
|-------|----|-------|
| PeniumGrass | 205 | |
| TungConverterIdle | 173 | |
| TungConverterActive | 174 | |
| TungPillar | 223 | 12 metadata variants (Glass, Brick, Sandstone, Obsidian, Snow, Stone, Cobblestone, Wood, CobblestoneMossy, Netherrack, Dirt, NetherBrick) — the only block in the mod using metadata-as-variant |
| TungLog | 226 | Also listed under Tree Blocks |

---

## Items

Item IDs 700–812, 113 total.

### Tung Set

12 items total.

| Item | Type |
|------|------|
| TungPickaxe | Tool |
| TungAxe | Tool |
| TungSpade | Tool |
| TungHoe | Tool |
| TungSword | Weapon |
| TungChops | Food |
| TungIngot | Material |
| TungHelmet | Armor |
| TungChest | Armor |
| TungLegs | Armor |
| TungBoots | Armor |
| TungCatalyst | Special |

### Staffs

12 items total.

| Item | Notes |
|------|-------|
| BongikaStaff | |
| WarsongBongikaStaff | |
| OmegaBongikaStaff | |
| FirerarStaff | |
| WarsongFirerarStaff | |
| GlassiumStaff | |
| TeleporiumStaff | Displays as "Goodmaki Staff" (bug) |
| WarsongTeleporiumStaff | |
| LegendaryWarsongTeleporiumStaff | |
| ForbiddenStaff | |
| WarsongForbiddenStaff | |
| LegendaryWarsongForbiddenStaff | |

### Ingots and Crystals

7 items total.

| Item |
|------|
| WawokiniumCrystal |
| BicBoiniumIngot |
| SkinkiumCrystal |
| HarmuraIngot |
| WhlopmoreIngot |
| CrevburaCrystal |
| PenoiumIngot |

### Armor Sets

28 items total (7 materials × 4 pieces each).

| Material | Helmet | Chestplate | Leggings | Boots |
|----------|--------|------------|----------|-------|
| Wawokinium | WawokiniumHelmet | WawokiniumChestplate | WawokiniumLeggings | WawokiniumBoots |
| BicBoinium | BicBoiniumHelmet | BicBoiniumChestplate | BicBoiniumLeggings | BicBoiniumBoots |
| Skinkium | SkinkiumHelmet | SkinkiumChestplate | SkinkiumLeggings | SkinkiumBoots |
| Harmura | HarmuraHelmet | HarmuraChestplate | HarmuraLeggings | HarmuraBoots |
| Whlopmore | WhlopmoreHelmet | WhlopmoreChestplate | WhlopmoreLeggings | WhlopmoreBoots |
| Crevbura | CrevburaHelmet | CrevburaChestplate | CrevburaLeggings | CrevburaBoots |
| Penoium | PenoiumHelmet | PenoiumChestplate | PenoiumLeggings | PenoiumBoots |

### Tool Sets

35 items total (7 materials × 5 tools each).

| Material | Pickaxe | Axe | Spade | Hoe | Sword |
|----------|---------|-----|-------|-----|-------|
| Wawokinium | WawokiniumPickaxe | WawokiniumAxe | WawokiniumSpade | WawokiniumHoe | WawokiniumSword |
| BicBoinium | BicBoiniumPickaxe | BicBoiniumAxe | BicBoiniumSpade | BicBoiniumHoe | BicBoiniumSword |
| Skinkium | SkinkiumPickaxe | SkinkiumAxe | SkinkiumSpade | SkinkiumHoe | SkinkiumSword |
| Harmura | HarmuraPickaxe | HarmuraAxe | HarmuraSpade | HarmuraHoe | HarmuraSword |
| Whlopmore | WhlopmorePickaxe | WhlopmoreAxe | WhlopmoreSpade | WhlopmoreHoe | WhlopmoreSword |
| Crevbura | CrevburaPickaxe | CrevburaAxe | CrevburaSpade | CrevburaHoe | CrevburaSword |
| Penoium | PenoiumPickaxe | PenoiumAxe | PenoiumSpade | PenoiumHoe | PenoiumSword |

### Turret Items

19 items total.

**Deployable Turrets (12)**

| Tier | Basic | Explosive | Fire | Glass |
|------|-------|-----------|------|-------|
| 1 | Turret | ExplosiveTurret | FireTurret | GlassTurret |
| 2 | Turret2 | ExplosiveTurret2 | FireTurret2 | GlassTurret2 |
| 3 | Turret3 | ExplosiveTurret3 | FireTurret3 | GlassTurret3 |

> **Note:** GlassTurret3 recipe is duplicated (bug).

**Crafting Components (6)**

| Item |
|------|
| CircuitBoard |
| TurretHead |
| TurretTube |
| TurretBody |
| TurretHeadWithTube |
| TurretHeadWith2Tube |

**Special (1)**

| Item |
|------|
| NinjaEmblem |

---

## Entities

44 total.

### Mob Entities

**Non-Turret Mobs**

| Entity | Health | Attack | Speed | Type | Special | Drops |
|--------|--------|--------|-------|------|---------|-------|
| EntityTungMonster | 50 HP | 6 dmg | 1.0 | Hostile (flies) | Burns in sunlight, opens doors | TungChops, Arrow, TungCatalyst (looting) |
| EntityTungSoulEater | 50 HP | 10 dmg | 0.8 | Hostile (flies) | Ghast-style fireball launcher, immune to own fireballs | TungChops, Arrow, TungCatalyst (looting) |
| EntityTung (BOSS) | 5000 HP | 10 dmg | 0.8 | Boss (flies) | Custom EntityTungFireball, immune to redirected fireballs | TungChops, Arrow, TungSword/TungIngot/Diamond (rare) |
| EntityWonderer | 20 HP | 7-21 dmg | 0.22 | Hostile (disguised as passive) | Targets players AND villagers, knockback, iron golem sounds | Iron Ingot, Poppy |
| EntityNinja | 50 HP | 7-8 dmg | 1.0 | Friendly | Targets hostile mobs (zombies, skeletons, endermen, creepers), tempted by NinjaEmblem | TungChops, Arrow, equipment |
| EntityGiantNinja | 50 HP | 7-8 dmg | 1.0 | Friendly | 6× scale Ninja, identical stats | Same as Ninja |
| EntityGiantBlaze | — | — | — | — | Empty stub class, no implementation | — |

Spawn registration: TungMonster and TungSoulEater as MONSTER weight 1; Wonderer and Ninja as CREATURE weight 1; EntityTung is boss (no natural spawn).

**Turret Entities**

| Entity | Tier |
|--------|------|
| Turret | 1 |
| Turret2 | 2 |
| Turret3 | 3 |
| ExplosiveTurret | 1 |
| ExplosiveTurret2 | 2 |
| ExplosiveTurret3 | 3 |
| FireTurret | 1 |
| FireTurret2 | 2 |
| FireTurret3 | 3 |
| GlassTurret | 1 |
| GlassTurret2 | 2 |
| GlassTurret3 | 3 |

### Turret System

4 turret types × 3 tiers. All turrets: 30-block target range, thrown to place, no despawn.

| Type | Projectile | T1 HP | T2 HP | T3 HP | T1 Rate | T2 Rate | T3 Rate |
|------|-----------|-------|-------|-------|---------|---------|---------|
| Normal | EntityNormalBullet | 6 | 14 | 24 | 10 ticks | 5 ticks | 1 tick |
| Explosive | EntityExplosiveBullet | 6 | 14 | 24 | 10 ticks | 5 ticks | 1 tick |
| Fire | EntityFirerarArrow | 6 | 14 | 24 | 10 ticks | 5 ticks | 1 tick |
| Glass | EntityGlassiumArrow | 6 | 14 | 24 | 10 ticks | 5 ticks | 1 tick |

### Staff System — 3-Tier Progression

All staves use bow mechanics (hold right-click to charge). All consume coal as ammo. Full charge at 20 ticks (1 second).

#### Bongika Line (Explosive)

| Tier | Staff | Projectile | Effect |
|------|-------|-----------|--------|
| Base | BongikaStaff | EntityBongikaArrow | Explosion size 3 |
| Warsong | WarsongBongikaStaff | EntityWarsongBongikaArrow | Explosion size 8 |
| Omega | OmegaBongikaStaff | EntityOmegaBongikaArrow | Custom TungExplosion size 40 (!!) |

#### Firerar Line (Fire)

| Tier | Staff | Projectile | Effect |
|------|-------|-----------|--------|
| Base | FirerarStaff | EntityFirerarArrow | Sets fire 5 ticks, places fire block |
| Warsong | WarsongFirerarStaff | EntityFirerarArrow (BUG: same as base) | Should fire WarsongFirerarArrow (100 tick fire) |

#### Glassium (Utility)

| Staff | Projectile | Effect |
|-------|-----------|--------|
| GlassiumStaff | EntityGlassiumArrow | Places glass blocks at impact |

#### Teleporium Line (Teleportation/Summoning)

| Tier | Staff | Projectile | Effect |
|------|-------|-----------|--------|
| Base | TeleporiumStaff ("Goodmaki Staff") | EntityTeleporiumArrow | Destroys target, spawns teleporter entity |
| Warsong | WarsongTeleporiumStaff | EntityWarsongTeleporiumArrow | Different teleporter variant |
| Legendary | LegendaryWarsongTeleporiumStaff | EntityLegendaryWarsongTeleporiumArrow | Summons EntityWonderer at impact |

#### Forbidden Line (Entity Replacement/Summoning)

| Tier | Staff | Projectile | Effect |
|------|-------|-----------|--------|
| Base | ForbiddenStaff | EntityForbiddenArrow | Destroys target, spawns TNT entity + silverfish on use |
| Warsong | WarsongForbiddenStaff | EntityWarsongForbiddenArrow | Spawns different explosion entity |
| Legendary | LegendaryWarsongForbiddenStaff | EntityLegendaryWarsongForbiddenArrow | Summons EntityTung BOSS at impact |

#### Crafting Progression

- Base → Warsong: 4× TungIngot + Base Staff (cross pattern)
- Warsong → Legendary/Omega: 4× TungIngot + Warsong Staff

### Projectiles

27 total.

**Projectile Summary**

| Projectile | Damage | On-Hit Effect | Particle |
|-----------|--------|--------------|----------|
| EntityNormalBullet | 2.0 | Standard damage | smoke |
| EntityExplosiveBullet | 2.0 | Explosion size 2 (destructive) | largesmoke |
| EntityBongikaArrow | 2.0 | Explosion size 3 (destructive) | largesmoke |
| EntityWarsongBongikaArrow | 2.0 | Explosion size 8 (destructive) | largesmoke |
| EntityOmegaBongikaArrow | 2.0 | TungExplosion size 40 (custom) | largesmoke |
| EntityFirerarArrow | 2.0 | Fire 5 ticks, places fire block | flame |
| EntityWarsongFirerarArrow | 2.0 | Fire 100 ticks (5 sec), persistent | flame |
| EntityGlassiumArrow | 2.0 | Places glass block at impact | reddust |
| EntityTeleporiumArrow | 2.0 | Destroys target, spawns teleporter | enchantmenttable |
| EntityWarsongTeleporiumArrow | 2.0 | Destroys target, spawns teleporter variant | enchantmenttable |
| EntityLegendaryWarsongTeleporiumArrow | 2.0 | Summons EntityWonderer | enchantmenttable |
| EntityForbiddenArrow | 2.0 | Destroys target, spawns TNT entity | reddust |
| EntityWarsongForbiddenArrow | 2.0 | Destroys target, spawns explosion entity | reddust |
| EntityLegendaryWarsongForbiddenArrow | 2.0 | Summons EntityTung BOSS | reddust |

**Special Projectiles (3)**

| Entity |
|--------|
| TungFireball |
| NormalBullet |
| ExplosiveBullet |

**Thrown Turrets (12)**

| Entity | Notes |
|--------|-------|
| ThrowTurret | Has renderer |
| ThrowTurret2 | No renderer — invisible (bug) |
| ThrowTurret3 | No renderer — invisible (bug) |
| ThrowExplosiveTurret | No renderer — invisible (bug) |
| ThrowExplosiveTurret2 | No renderer — invisible (bug) |
| ThrowExplosiveTurret3 | No renderer — invisible (bug) |
| ThrowFireTurret | No renderer — invisible (bug) |
| ThrowFireTurret2 | No renderer — invisible (bug) |
| ThrowFireTurret3 | No renderer — invisible (bug) |
| ThrowGlassTurret | No renderer — invisible (bug) |
| ThrowGlassTurret2 | No renderer — invisible (bug) |
| ThrowGlassTurret3 | No renderer — invisible (bug) |

### World-Spawnable Mobs

4 total (spawn naturally in world).

| Entity | Type |
|--------|------|
| TungMonster | Hostile |
| TungSoulEater | Hostile |
| Wonderer | Passive |
| Ninja | Passive |

### Known Staff/Entity Bugs

| # | Bug |
|---|-----|
| 1 | WarsongFirerarStaff fires EntityFirerarArrow instead of EntityWarsongFirerarArrow |
| 2 | LegendaryWarsongTeleporiumStaff fires EntityFirerarArrow in PoisenFox source (bug) |
| 3 | LegendaryWarsongForbiddenStaff fires EntityFirerarArrow in PoisenFox source (bug) |
| 4 | EntityGiantBlaze is an empty stub class |
| 5 | EntityEvilBlaze, EntityEvilSpider, EntityGoodSpider, EntityGiantCustom textures exist but classes not found in V7.0 decompile |

---

## Biomes

### Registration System

V7.0 registers **165 unique biome IDs (30–171)** using **41 distinct BiomeGen classes**. Registration happens in `xz.java` (obfuscated `BiomeGenBase`) via static field initialization — not in `mod_tung.java` as previously believed. The same BiomeGen class is registered at multiple IDs with different terrain parameters using a prefix system.

### Terrain Layer Prefixes

Each base biome class is instantiated at multiple IDs under different terrain depth/scale configurations:

| Prefix | Terrain Layer | Depth / Scale |
|--------|--------------|--------------|
| (none) | Surface layer | 0.1 / 0.3 |
| M | Extreme height variant | 6.0 / 7.0 |
| MM | Hills variant | 0.2 / 1.7 |
| MS | Shallow variant | 0.1 / 0.8 |
| D, MD, MSD | Additional terrain layers | varies |

### Active BiomeGen Classes

41 classes, 165 registered IDs total.

**Base Tung Variants (IDs 30–51, each repeated across M/MM/MS layers)**

| Class | Base ID | Notes |
|-------|:-------:|-------|
| BiomeGenTung | 30 | Base biome; foliage 0x99FFFF, temp 0.0/0.5 |
| BiomeGenTung as TungDesert | 31 | temp 2.0/0.0 |
| BiomeGenTung as TungForest | 32 | temp 0.7/0.8 |
| BiomeGenTung as TungHot | 33 | temp 2.0/0.0 |
| BiomeGenTung as TungCold | 34 | temp 0.1/0.5 |
| BiomeGenTung as TungDaFuck | 35 | temp 2.0/1.0 |
| BiomeGenTungeadow | 36 | foliage 0x6600; -1 trees, 9 flowers, 12 grass |
| BiomeGenTungRainforest | 37 | foliage 0x660066; 7 trees |
| BiomeGenTungFIsland | 38 | foliage 0x33FF66; 10 trees; depth -0.8/0.8 |
| BiomeGenTungFHills | 39 | foliage 0x993399; 7 trees |
| BiomeGenTungATWoods | 40 | foliage 0xCC00; 9 trees |
| BiomeGenTungGlass | 41 | foliage 0x33FF; 20 trees; glass surface blocks |
| BiomeGenTungTMountain | 42 | foliage 0xFF00FF; 10 trees |
| BiomeGenTungDMountain | 43 | foliage 0xFFFF; 20 trees; purple wood |
| BiomeGenTungBTForest | 44 | foliage 0x9900FF; 7 trees |
| BiomeGenTungGSwamp | 45 | foliage 0xFF00; swamp-like; 2 trees, lilypads |
| BiomeGenTungJungle | 46 | foliage 0x24ADDC; 80 trees; dense |
| BiomeGenTungSland | 47 | foliage 0xFF0000; -999 trees (none) |
| BiomeGenTungSeharra | 48 | foliage 0x990000; -999 trees |
| BiomeGenTungGHills | 49 | foliage 0xFF6600; default trees |
| BiomeGenTungWland | 50 | foliage 0xFF3300; 20 trees; yellow wood |
| BiomeGenTungSForest | 51 | foliage 0x33FF; 10 trees; white wood |

**Death Biomes (IDs 139–142)**

| Class | Base ID | Notes |
|-------|:-------:|-------|
| BiomeGenTungDeath | 139 | foliage 0xFF0000; nether-like spawns; 5 trees |

**Special S-Series (IDs 143–152, each across multiple layers)**

| Class | IDs |
|-------|-----|
| BiomeGenSAllTrees | 143 / 148 |
| BiomeGenSYellowForest | 144 / 149 |
| BiomeGenSWinter | 145 / 150 |
| BiomeGenSBigJungle | 146 / 151 |
| BiomeGenSSnowBigJungle | 147 / 152 |

**Typed Jungles (IDs 153–158)**

| Class | ID |
|-------|----|
| BiomeGenTTungJungle | 153 |
| BiomeGenTNetherJungle | 154 |
| BiomeGenTGlassJungle | 155 |
| BiomeGenTPurpleJungle | 156 |
| BiomeGenTWhiteJungle | 157 |
| BiomeGenTYellowJungle | 158 |

**Geometric Biomes (IDs 160–171)**

| Type | Tung | Nether | Glass | Purple | White | Yellow |
|------|:----:|:------:|:-----:|:------:|:-----:|:------:|
| Pillars | 160 | 161 | 162 | 163 | 164 | 165 |
| Triangles | 166 | 167 | 168 | 169 | 170 | 171 |

### Behavioral Archetypes

| Archetype | Classes | Trees/chunk | Key Traits |
|-----------|---------|-------------|------------|
| Grassland/Open | BiomeGenTung, Tungeadow, TungSland, TungSeharra, TungGHills | -999 to default | Tung surface, TungMonster/SoulEater spawns, varied sky colors |
| Forest | TungSForest, TungBTForest, TungATWoods, TungFHills, TungGlass, SYellowForest, SWinter | 7-20 | Color-matched trees (White, Yellow, Glass, Purple) |
| Jungle | TungJungle, TTungJungle, TNetherJungle, TGlassJungle, TPurpleJungle, TWhiteJungle, TYellowJungle, SBigJungle, SSnowBigJungle, SAllTrees | 80-100 | 50 vines/chunk, HugeTrees, dense vegetation |
| Swamp | BiomeGenSwamp, TungGSwamp | 2 | No flowers, mushrooms 8, waterlily 4, reeds 10, clay 1 |
| Hills/Mountain | TungFHills, TungGHills, TungTMountain, TungDMountain | 7-20 | Varied elevation, some use vanilla tree classes |
| Geometric | Tung/Nether/Glass/Purple/White/Yellow × Pillar/Triangle | 10 | Custom PillarTree/TriangleTree generators, uniform decoration |
| Death/Nether | TungDeath, (Nether surface variants) | 5 | Netherrack surface, fire generation, hostile mob spawns (wither skeleton, blaze, ghast, pigman) |
| Island | TungFIsland | 10 | Negative base height (-0.8), unique terrain |
| Rainbow (All Trees) | SAllTrees | 100 | 8 different tree types, most diverse generator |

### Terrain Layer System

The original mod registers the same biome class at up to 7 different height tiers:

| Tier | Prefix | Base Height | Height Variation | Effect |
|------|--------|------------|-----------------|--------|
| Surface | (none) | 0.0-0.1 | 0.0-0.4 | Flat ground level |
| Hills | (varies) | 0.2-0.4 | 0.8-1.8 | Rolling terrain |
| Mountain | (varies) | 0.3-1.4 | 1.2-2.1 | High elevation |
| Mega-Mountain | M | 6.0 | 7.0 | Extreme height terrain |
| Deep-Dive | D | 0.1 | 4.0 | Dramatic valleys |
| Rolling | MD | 0.1 | 1.7 | Moderate hills |
| Shallow | MSD | 0.1 | 0.5 | Gentle undulation |

> **Note:** IDs 110–164 have collisions — MS, D, MD, MSD prefix groups AND Pillar/Triangle biomes all write to the same array slots. Last initialization wins.

### Custom Surface Blocks

| Biome Group | Surface Block A | Surface Block B | Visual |
|------------|----------------|----------------|--------|
| Default (most biomes) | Tung Grass (alf.x) | Tung Dirt (alf.y) | Cyan/teal ground |
| Glass biomes | Glass (alf.P) | Bookshelf? (alf.aW) | Crystalline terrain |
| Death/Nether biomes | Netherrack (alf.be) | Soul Sand? (alf.bf) | Hellish red terrain |
| TungDMountain | alf.H (unknown) | alf.H | Desert-like |
| TungWland | alf.T (unknown) | alf.T | Wasteland |

### Dead Code BiomeGen Classes

13 classes exist as compiled `.class` files but are **never instantiated** — planned content that was never completed.

| Group | Classes |
|-------|---------|
| Grass variants | BiomeGenBlueGrass, BiomeGenGreenGrass, BiomeGenOrangeGrass, BiomeGenPurpleGrass, BiomeGenRedGrass, BiomeGenYellowGrass |
| Jungle variants | BiomeGenBlueJungle, BiomeGenGreenJungle, BiomeGenOrangeJungle, BiomeGenPurpleJungle, BiomeGenRedJungle, BiomeGenYellowJungle |
| Swamp | BiomeGenSwamp |

Foliage color families: Blue (0x0000FF), Green (0x66CC00), Orange (0xFF6600), Purple (0xCC33FF), Red (0x993300), Yellow (0xFFFF00).

### The "220+ Biomes" Claim

- V7.0 has **165 unique biome IDs** using **41 active classes**
- The "220" marketing number counted all array slots including every M/MM/MS/D/MD/MSD prefix duplicate
- V3.1 had 270 array entries but only 33 unique classes
- The forum itself admitted "1/4 is very unnoticeable"
- Actual unique visual biome types: ~41 active + 13 planned-but-unfinished

---

## Ore Generation

Source: `mod_tungGeneration.java`.

| Ore | Biome Restriction | Veins/Chunk | Notes |
|-----|-------------------|:-----------:|-------|
| TungOre | None (all biomes) | 30 | Massively overpowered for its stats (bug) |
| Wawokinium | None (all biomes) | 30 | |
| BicBoinium | None (all biomes) | 30 | |
| Skinkium | None (all biomes) | 30 | |
| Harmura | None (all biomes) | 30 | |
| Whlopmore | Nether/Death biomes only | — | Biome-gated |
| Crevbura | Nether/Death biomes only | — | Biome-gated |
| Penoium | Nether/Death biomes only | — | Biome-gated |

> **Note:** Y-range and vein size for each ore require further extraction from decompiled WorldGen classes.

---

## Known Bugs in Original

| # | Bug | Impact |
|---|-----|--------|
| 1 | GreenGrass block displays as "Pink Grass" | Cosmetic / misleading name |
| 2 | TeleporiumStaff displays as "Goodmaki Staff" | Cosmetic / misleading name |
| 3 | EntityWarsongForbiddenArrow registered as "ForbiddenArrow" | Naming collision with the actual ForbiddenArrow entity |
| 4 | EntityLegendaryWarsongForbiddenArrow registered as "WarsongForbiddenArrow" | Naming collision with the actual WarsongForbiddenArrow entity |
| 5 | GlassTurret3 recipe is duplicated | Crafting ambiguity |
| 6 | Only EntityThrowTurret has a renderer; all other thrown turret variants are invisible | Visual — thrown turrets appear as nothing in-world |
| 7 | HugeTestSapling and HugeTestShrubSapling display as "Huge Yellow Sapling" | Cosmetic / misleading name |
| 8 | Tung ore generates at 30 veins/chunk in all biomes | Balance — grossly overpowered spawn rate relative to Tung's stats |
| 9 | 13 BiomeGen color variant classes (Blue/Green/Orange/Purple/Red/Yellow Grass and Jungle + Swamp) exist as compiled classes but are never instantiated | Planned content that was never completed — these biomes never appear in-game |
| 10 | `nextInt(1)==0` is always true in several tree generators (should be `nextInt(2)`) | Logic error — condition is never false, defeating the intended 50% branch |
| 11 | "Over 9000" easter egg: BiomeGenTungeadow and BiomeGenTungBTForest have a 1/9001 chance to spawn a large fern tree | Intentional easter egg, but functionally unreachable in normal play |
| 12 | BiomeGenTungDeath sets `treesPerChunk` to -999 then immediately overrides it to 5 | Dead assignment — the -999 value has no effect |
