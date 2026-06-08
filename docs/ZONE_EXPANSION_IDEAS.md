# Zone Expansion Ideas

The sub-biome zone system is a multiplication engine — every new zone type or variation axis multiplies all existing combinations without consuming biome IDs. Currently 34 IDs produce 216+ distinct sub-biomes. These ideas could push that to thousands.

## New Zone Types (add to ZoneType enum)

### Crystal Zone
- Surface: diamond/lapis blocks
- Trees: Glass family (crystalline)
- Decoration: ice, packed ice, glowstone scatter
- Mobs: peaceful (no hostile spawns)
- Status: IMPLEMENTED

### Mushroom Zone
- Surface: mycelium
- Trees: Purple family (mystical)
- Decoration: giant mushrooms, mushroom blocks
- Mobs: mooshrooms, no hostile spawns
- Status: IMPLEMENTED

### Obsidian Zone
- Surface: obsidian top, end stone filler
- Trees: Nether family (dark)
- Decoration: ender crystals, purple particles, end portal frame blocks
- Mobs: endermen, endermites
- Feel: end-dimension bleed-through in the overworld

### Coral Zone
- Surface: prismarine/sea lantern
- Trees: Glass family (aquatic)
- Decoration: water pools, lily pads, sponge
- Mobs: squid, guardians (if near water)
- Feel: underwater ruins surfacing

### Ancient Zone
- Surface: mossy cobblestone/mossy stone bricks
- Trees: Tung family (overgrown)
- Decoration: spawners, chests with loot tables, cracked stone bricks, vines
- Mobs: silverfish, cave spiders
- Feel: ancient ruins/dungeon on the surface

### Corrupted Zone
- Surface: soul sand top, gravel filler
- Trees: dead/no trees (or burnt stumps)
- Decoration: cobwebs, dead bushes, occasional wither skeleton skull
- Mobs: wither skeletons, witches
- Feel: dark corruption spreading across the land

### Bioluminescent Zone
- Surface: normal grass
- Trees: White family (ethereal)
- Decoration: glowstone veins, sea lanterns, redstone lamps embedded in ground
- Mobs: normal but with glowing effect
- Feel: bioluminescent forest floor

## Variation Axes (multiply all zones)

### Archetype-Aware Zones
Make zone behavior differ by BiomeType. A Nether zone in a Jungle has dense nether trees + lava pools. A Nether zone in a Mountain has obsidian peaks + blaze spawners on pillars. Same ZoneType, different expression per archetype.

Implementation: `ZoneType.getDecoration(BiomeType archetype)` returns archetype-specific decoration lists.

### Rare Sub-Zones
Secondary noise roll after zone determination. 1-in-100 positions become "Ancient" or "Corrupted" variants of their zone. A "Corrupted Nether Jungle" or "Ancient Crystal Mountain" — ultra-rare, memorable discoveries.

Implementation: after ZoneResolver returns a zone, roll a secondary noise. If > 0.99, apply a rare modifier. Stack with the zone system.

### Time/Season Variation
Sample world time in the noise function. Zones slowly shift over in-game days/seasons. A Crystal zone might become a Mushroom zone after 1000 in-game days. The world is alive and changing.

Implementation: add `(worldTime / SEASON_LENGTH)` as a noise dimension. Requires careful handling of already-generated chunks.

### Depth Variation
Different zone behavior above vs below Y=64. Surface might be Crystal, but caves underneath are Nether. Creates vertical sub-biomes.

Implementation: add Y coordinate to ZoneResolver. Surface zones and underground zones can differ.

### Intensity Gradients
Instead of hard zone boundaries, blend zone properties at edges. 70% Crystal + 30% Nether at a transition = crystal surface with occasional fire. Mix surface blocks, decoration density, and spawn weights proportionally.

Implementation: sample zone at current position AND neighboring positions. If they differ, blend properties.

## Gameplay Hooks (zone content as crafting inputs)

### Dye Extractor
Tinted leaves (the 10 zone-colored leaf variants from ParameterizedLeafBlock) feed a crafting chain:

1. **Harvest tinted leaves** — silk touch on zone-specific leaf blocks
2. **Craft leaf bundles** → 9 leaves → 1 leaf bundle (compressed intermediate)
3. **Extract dye** → leaf bundle + water bucket in TungConverter → zone-specific dye
   - The 10 zone colors (TUNG, NETHER, GLASS, PURPLE, WHITE, YELLOW, BLUE, GREEN, RED, ORANGE)
     map 1:1 to existing Minecraft dyes or new mod dyes
4. **Use** — standard dye recipes (wool, concrete, banners) plus BicBiomeCraft-specific uses
   (tint turret skins, recolor cloud blocks, etc.)

Motivation: makes zone exploration economically meaningful — a Nether zone gives you a unique
red-orange dye unavailable elsewhere. Encourages cross-zone travel.

Implementation notes:
- The TungConverter machine (currently not yet ported) is the natural processor
- As a simpler interim: direct crafting (4 tinted leaves → 1 dye, no machine required)
- Zone colors that overlap vanilla dyes (e.g., GREEN → lime dye) should yield the vanilla item
  for recipe compatibility; novel colors (TUNG cyan, GLASS aqua) get new dye items

---

## Math
- 18 archetypes × 8 zone types × 2 terrain variants = 288 base sub-biomes
- Add archetype-aware zones: 288 × unique-expression-factor ≈ 500+
- Add rare modifiers: 500 × 3 rarity tiers = 1,500+
- Add depth variation: 1,500 × 2 depth layers = 3,000+
- All from 34 biome IDs.
