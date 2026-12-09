package dev.discoverycore.server;

import dev.discoverycore.protocol.Manifest;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.fabricmc.fabric.api.event.registry.RegistryAttributeHolder;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

/** Diagnostic classification. No gameplay privilege follows from a catalog label. */
final class ModCatalog {
    enum Kind { CONTENT, GAMEPLAY, DIMENSION, OPTIMIZATION, LIBRARY, CLIENT_ONLY, SERVER_ONLY, MIXED, UNKNOWN }

    private static final Set<String> CORE_LIBRARIES = Set.of(
            "minecraft", "java", "fabricloader", "fabric-api", "mixinextras",
            "discoverycore", "discovery_wire", "polymer-bundled"
    );

    static Map<String, Kind> inspect(MinecraftServer server) {
        Set<String> content = new HashSet<>();
        for (Identifier regId : BuiltInRegistries.REGISTRY.keySet()) {
            Registry<?> registry = BuiltInRegistries.REGISTRY.getValue(regId);
            if (registry == null) continue;
            if (!RegistryAttributeHolder.get(registry).hasAttribute(RegistryAttribute.SYNCED)) continue;
            registry.keySet().stream().map(Identifier::getNamespace).forEach(content::add);
        }
        Set<String> dimensions = new HashSet<>();
        server.levelKeys().forEach(key -> dimensions.add(key.identifier().getNamespace()));
        var overrides = overrides(FabricLoader.getInstance().getConfigDir().resolve("discoverycore-categories.properties"));
        var result = new HashMap<String, Kind>();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            var meta = mod.getMetadata();
            Kind category = overrides.get(meta.getId());
            if (category == null) category = classify(mod, content, dimensions);
            result.put(meta.getId(), category);
        }
        return Map.copyOf(result);
    }

    private static Kind classify(ModContainer mod, Set<String> content, Set<String> dimensions) {
        var meta = mod.getMetadata();
        String id = meta.getId();
        if (meta.containsCustomValue("discoverycore:category")) {
            var value = meta.getCustomValue("discoverycore:category");
            if (value.getType() == CustomValue.CvType.STRING) return parse(value.getAsString());
        }
        if (meta.getEnvironment() == ModEnvironment.CLIENT) return Kind.CLIENT_ONLY;
        if (meta.getEnvironment() == ModEnvironment.SERVER) return Kind.SERVER_ONLY;
        if (CORE_LIBRARIES.contains(id) || id.startsWith("polymer-") || isBundledLibrary(mod) || hasLibraryBadge(meta)) {
            return Kind.LIBRARY;
        }
        if (dimensions.contains(id)) return content.contains(id) ? Kind.MIXED : Kind.DIMENSION;
        if (content.contains(id)) return Kind.CONTENT;
        return Kind.UNKNOWN;
    }

    private static boolean isBundledLibrary(ModContainer mod) {
        var container = mod.getContainingMod();
        while (container.isPresent()) {
            String parent = container.get().getMetadata().getId();
            if ("fabric-api".equals(parent) || "polymer-bundled".equals(parent)
                    || "polymer-core".equals(parent) || "fabricloader".equals(parent)) {
                return true;
            }
            container = container.get().getContainingMod();
        }
        return false;
    }

    private static boolean hasLibraryBadge(net.fabricmc.loader.api.metadata.ModMetadata meta) {
        if (!meta.containsCustomValue("modmenu")) return false;
        var modmenu = meta.getCustomValue("modmenu");
        if (modmenu.getType() != CustomValue.CvType.OBJECT) return false;
        var badges = modmenu.getAsObject().get("badges");
        if (badges == null || badges.getType() != CustomValue.CvType.ARRAY) return false;
        for (var badge : badges.getAsArray()) {
            if (badge.getType() == CustomValue.CvType.STRING && "library".equalsIgnoreCase(badge.getAsString())) {
                return true;
            }
        }
        return false;
    }

    private static Map<String, Kind> overrides(Path file) {
        if (!Files.exists(file)) return Map.of();
        var result = new HashMap<String, Kind>();
        var entries = new Properties();
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            if (Files.size(file) > 65536) throw new IllegalArgumentException("Classification file exceeds 64 KiB");
            entries.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
        for (String key : entries.stringPropertyNames()) {
            if (!Manifest.validId(key)) throw new IllegalArgumentException("Invalid mod ID in " + file + ": " + key);
            result.put(key, parse(entries.getProperty(key)));
        }
        return result;
    }

    private static Kind parse(String value) {
        return Kind.valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
    }

    private ModCatalog() {}
}
