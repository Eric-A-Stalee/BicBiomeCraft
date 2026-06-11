package com.bicbiomecraft.impl;

import com.mojang.logging.LogUtils;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlagSet;
import org.slf4j.Logger;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * In-memory data pack that serves the 36 biome JSONs (plus the has_zone_features
 * biome tag) generated at runtime by BiomeJsonGenerator from the pure-Java data
 * layer (BiomeDefinitions).
 *
 * Why: on 1.19.3+ biomes are data-driven (per-world datapack registry; code
 * registration never fires). Shipping committed JSON files would drift whenever
 * data-layer values change. This pack regenerates the JSONs every time a server
 * pack repository is built (game launch, world creation, world load, /reload),
 * so the data layer stays the runtime source of truth — as it was on 1.18.2 via
 * code registration.
 *
 * Auto-enable (no user action in the datapack screen) — verified against
 * Forge 45.4.3 / vanilla 1.19.4:
 *  - Registered via AddPackFindersEvent(PackType.SERVER_DATA), which Forge fires
 *    from its ServerPacksSource.createPackRepository patch — i.e. for EVERY
 *    server-data PackRepository (create world screen, singleplayer load,
 *    dedicated server).
 *  - required=true: vanilla PackRepository.rebuildSelected() force-inserts every
 *    required pack into the selected list on ANY setSelected/reload — this covers
 *    Forge's initMode branch of MinecraftServer.configurePackRepository (create
 *    world screen, which selects only vanilla + mod packs) as well as existing
 *    worlds whose level.dat predates this pack. The pack selection UI cannot
 *    deselect required packs.
 *  - PackSource.BUILT_IN: shouldAddAutomatically()=true, so the pack is also
 *    added to the enabled list in configurePackRepository for existing worlds
 *    and persisted in level.dat.
 */
public final class RuntimeDataPack implements PackResources {

    public static final String PACK_ID = "bicbiomecraft_runtime_data";

    private static final Logger LOGGER = LogUtils.getLogger();

    /** resource-root-relative path ("data/...") -> file bytes */
    private final Map<String, byte[]> files = new LinkedHashMap<>();
    private final Set<String> namespaces;
    private final byte[] packMcmeta;
    private final int biomeCount;
    private final int dataFormat;

    public RuntimeDataPack() {
        Map<String, String> entries = BiomeJsonGenerator.generateEntries();
        Set<String> ns = new LinkedHashSet<>();
        for (Map.Entry<String, String> e : entries.entrySet()) {
            String path = e.getKey();
            files.put(path, e.getValue().getBytes(StandardCharsets.UTF_8));
            // path layout is data/<namespace>/<rest>
            if (path.startsWith("data/")) {
                int slash = path.indexOf('/', 5);
                if (slash > 5) ns.add(path.substring(5, slash));
            }
        }
        this.namespaces = Set.copyOf(ns);
        this.biomeCount = BiomeJsonGenerator.countBiomeEntries(entries);
        // Don't guess the data pack format — ask the running game.
        // 1.19.4: SharedConstants.getCurrentVersion().getPackVersion(SERVER_DATA) == 12.
        this.dataFormat = SharedConstants.getCurrentVersion().getPackVersion(PackType.SERVER_DATA);
        this.packMcmeta = ("{\"pack\":{\"description\":\"BicBiomeCraft biomes generated at runtime from BiomeDefinitions\",\"pack_format\":"
                + dataFormat + "}}").getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Startup log: the SERVER_DATA AddPackFindersEvent only fires when a server
     * pack repository is built (world create/load, dedicated server start), so
     * for visibility this logs the pack finder registration + generated content
     * counts at mod construction. Generation is pure string building (cheap).
     */
    public static void logStartup() {
        Map<String, String> entries = BiomeJsonGenerator.generateEntries();
        LOGGER.info("[BicBiomeCraft] Runtime data pack finder registered: '{}' will serve {} biome JSONs + has_zone_features tag generated from BiomeDefinitions ({} entries total; regenerated per world create/load)",
            PACK_ID, BiomeJsonGenerator.countBiomeEntries(entries), entries.size());
    }

    /**
     * Builds the always-enabled Pack entry served by this pack. Called from the
     * AddPackFindersEvent handler in BicBiomeCraft.
     */
    public static Pack makePack() {
        RuntimeDataPack resources = new RuntimeDataPack();
        Pack pack = Pack.create(
            PACK_ID,
            Component.literal("BicBiomeCraft Runtime Biomes"),
            true,                                   // required: force-inserted by PackRepository.rebuildSelected, not deselectable in UI
            id -> resources,                        // Pack.ResourcesSupplier
            new Pack.Info(
                Component.literal("BicBiomeCraft biomes generated at runtime from BiomeDefinitions"),
                resources.dataFormat,               // Forge-patched Info: dataFormat
                resources.dataFormat,               // resourceFormat (unused; SERVER_DATA only)
                FeatureFlagSet.of(),
                false),                             // hidden: keep visible (required already blocks deselection)
            PackType.SERVER_DATA,
            Pack.Position.TOP,
            false,                                  // fixedPosition
            PackSource.BUILT_IN);                   // shouldAddAutomatically() == true
        LOGGER.info("[BicBiomeCraft] Runtime data pack '{}' registered: {} biome JSONs + has_zone_features tag generated from BiomeDefinitions (data pack_format {})",
            PACK_ID, resources.biomeCount, resources.dataFormat);
        return pack;
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
        String path = String.join("/", elements);
        if (PACK_META.equals(path)) {
            byte[] data = packMcmeta;
            return () -> new ByteArrayInputStream(data);
        }
        return null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.SERVER_DATA) return null;
        byte[] data = files.get("data/" + location.getNamespace() + "/" + location.getPath());
        return data == null ? null : () -> new ByteArrayInputStream(data);
    }

    @Override
    public void listResources(PackType type, String namespace, String pathPrefix, ResourceOutput output) {
        if (type != PackType.SERVER_DATA) return;
        String root = "data/" + namespace + "/";
        String prefix = pathPrefix.isEmpty() || pathPrefix.endsWith("/") ? pathPrefix : pathPrefix + "/";
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().startsWith(root)) continue;
            String relPath = e.getKey().substring(root.length());
            if (!relPath.startsWith(prefix)) continue;
            byte[] data = e.getValue();
            output.accept(new ResourceLocation(namespace, relPath), () -> new ByteArrayInputStream(data));
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.SERVER_DATA ? namespaces : Set.of();
    }

    @Override
    public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) throws IOException {
        try (InputStream in = new ByteArrayInputStream(packMcmeta)) {
            return AbstractPackResources.getMetadataFromStream(serializer, in);
        }
    }

    @Override
    public String packId() {
        return PACK_ID;
    }

    @Override
    public boolean isBuiltin() {
        return true;
    }

    @Override
    public void close() {
        // in-memory; nothing to release
    }
}
