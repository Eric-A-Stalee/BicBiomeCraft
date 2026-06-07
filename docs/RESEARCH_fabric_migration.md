# Fabric/Sodium Migration Research (2026-06-05)

## Summary

BicBiomeCraft's three-layer architecture (data/api/color with zero MC imports + version-specific impl) makes a Fabric port structurally straightforward. The data layer stays unchanged; only the 47 impl files need rewriting.

## Fabric API Equivalents

| Forge API | Fabric Equivalent |
|-----------|-------------------|
| DeferredRegister | `Registry.register()` directly, or DeferredRegistries library |
| SimpleChannel (networking) | `FabricPacket` + `PacketType` + `ServerPlayNetworking.registerGlobalReceiver()` |
| IBlockColor / IItemColor | `ColorProviderRegistry.BLOCK.register()` / `.ITEM.register()` — 1:1 replacement |
| BiomeLoadingEvent / BiomeModifier | Fabric BiomeModification API — runtime biome modification without datapacks |
| ModelBakeEvent | `ModelModifier.OnLoad` — intercept and replace models without JSON |
| @SubscribeEvent | Fabric event callbacks (different pattern, same concept) |
| RegistryEvent | Direct registry calls in mod initializer |
| WorldSavedData / SavedData | `PersistentState` (Fabric equivalent, similar API) |
| EntityType.Builder | Same vanilla API (Fabric uses vanilla directly more than Forge) |

## Sodium Compatibility

- Sodium respects standard `IBakedModel` / `BakedModel` implementations
- Programmatically generated models work fine with Sodium
- Sodium has built-in FRAPI support (no more Indium needed as of 0.6.0+)
- No special handling needed for our tinted block models
- For advanced custom rendering, FRAPI is available and Sodium-compatible

## Dynamic Model Generation on Fabric

`ModelModifier.OnLoad` can intercept model loading and replace models without JSON files. This is analogous to Forge's `ModelBakeEvent` intercept approach. Our TintedBlockModelLoader's programmatic model generation (cube_column for logs, cube_all for leaves, cross for saplings with tintindex) would work through this API.

## Scope Estimate

| Layer | Files | Changes Needed |
|-------|-------|---------------|
| data/ | 25 | NONE (zero MC imports) |
| api/ | 8 | Minimal (interfaces stay) |
| color/ | 4 | Small (1:1 equivalents exist) |
| impl/ | 47 | ~70-80% rewrite |

Major rewrite areas in impl/:
- Registration system (~10 files)
- Networking (3 files: ZoneSyncMessage, ZoneSyncHandler, ZoneSyncEventHandler)
- Biome system (ModBiomes, ParameterizedBiome)
- Event handlers (SubBiomeOverlay, SubBiomeSpawnHandler, RegistrationHandler)
- Entity registration and rendering (~10 files)
- Model loading (TintedBlockModelLoader, ClientProxy)

## Multiloader Strategy: Architectury

Architectury is the standard framework for cross-loader mods. Our architecture maps to it perfectly:

```
common/  -> data/ + api/ + color/ (already zero MC imports)
forge/   -> impl/ for Forge/NeoForge
fabric/  -> impl/ for Fabric
```

- **Architectury route** (~40% shared code via abstracted events, registries, networking): ~3-4 weeks
- **Dual-impl route** (separate Forge/Fabric impl modules): ~2-3 weeks, more boilerplate
- **Architectury Loom** is the Gradle plugin supporting Fabric/Forge/NeoForge/Quilt

## Key Friction Points

1. **Networking rewrite** (~1 week) — FabricPacket is cleaner but different
2. **Biome modification API** (~3 days) — learning curve, then straightforward
3. **Dynamic model generation** (~1 week) — ModelModifier.OnLoad instead of ModelBakeEvent
4. **Sodium testing** (~2-3 days) — verify custom models render correctly
5. **Event system translation** (~3 days) — Forge events → Fabric callbacks

## Verdict

A Fabric port is very feasible. The data layer being MC-free was the critical architectural decision that makes this possible. If we ever want to support Fabric alongside Forge, Architectury is the right tool — it would let us maintain one codebase with platform-specific impl modules.

The main question is whether it's worth the effort given that the target (MC Eternal 2) is Forge-based. Fabric becomes relevant if we want Sodium performance or if the modpack ecosystem shifts.
