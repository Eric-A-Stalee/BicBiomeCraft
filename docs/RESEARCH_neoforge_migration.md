# NeoForge Migration Research (2026-06-05)

## Summary

NeoForge is the community continuation/rebranding of Minecraft Forge. It does NOT support 1.20.1 — the earliest NeoForge versions target 1.20.6+, with 1.21.x being the current standard. Since our target is 1.20.1 (MC Eternal 2), NeoForge is a future consideration only.

## Fork Timeline

- NeoForge emerged ~2023-2024 during the 1.20-1.21 era
- Not a traditional fork — more of a community takeover/rebranding
- Original Forge continues in parallel but with declining activity
- NeoForge 1.20.1 support was **dropped** — 1.20.6 is the earliest available

## Version Status (as of 2026)

| Version | Status |
|---------|--------|
| NeoForge for 1.20.1 | NOT AVAILABLE (dropped) |
| NeoForge for 1.20.6 | Available (older) |
| NeoForge for 1.21.x | **Current active** (21.11.x) |
| Original Forge 1.20.1 | Available, stable, our current target |

## Package Changes

```
net.minecraftforge.*  →  net.neoforged.*
net.minecraftforge.fml.*  →  net.neoforged.fml.*
net.minecraftforge.registries.*  →  net.neoforged.neoforge.registries.*
```

All imports need systematic replacement.

## API Differences

### Registration (Minor)
- `DeferredRegister` pattern preserved
- Event bus registration similar
- Mostly import path changes

### Networking (MAJOR — Complete Rewrite)
- `SimpleChannel` **removed entirely**
- Replaced with `IPayloadHandler<T>` + `CustomPayload` interface
- Messages implement `CustomPayload` directly
- ~3-5 lines per message become 20+ lines
- **This is the biggest migration cost**

### Rendering/Models (Moderate)
- `ModelBakeEvent` still exists, parameter objects may differ
- `IBlockColor`/`IItemColor` preserved
- Dynamic model generation approach preserved but implementation details change

### Entities (Minor)
- `EntityType.Builder` preserved
- Attributes system preserved
- Some method name changes

## Scope Estimate

For our 47 impl files:
- **No changes**: 8 files (pure data/config)
- **Minor** (imports/constructors): 12 files
- **Moderate** (property builders, biome builders): 18 files
- **Major rewrite** (networking, rendering, chunk gen): 9 files

**Total: ~2-3 weeks** for a complete working migration.

## Key Decision Point

Since NeoForge doesn't support 1.20.1, a NeoForge port requires:
1. First: complete our 1.20.1 Forge target (done)
2. Then: migrate from Forge 1.20.1 → NeoForge 1.20.6+ or 1.21.x
3. This is effectively ANOTHER version migration on top of any MC version changes

**Recommendation**: Stay on Forge 1.20.1 for the MC Eternal 2 target. Consider NeoForge only if/when we need to support 1.21+ or if the modpack ecosystem moves there.

## If We Do Migrate Later

1. **Package renames** (mechanical, 1-2 days): `net.minecraftforge` → `net.neoforged`
2. **Networking rewrite** (3-5 days): SimpleChannel → CustomPayload system
3. **Registration updates** (2-3 days): Subtle event bus changes
4. **Rendering/model** (3-4 days): ModelBakeEvent parameter changes
5. **Testing** (3-5 days)

No automated migration tool exists. The NeoForge Mod Generator at neoforged.net can be used as a reference template.
