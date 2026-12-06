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
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.resources.Identifier;

/** Diagnostic classification. No gameplay privilege follows from a catalog label. */
final class ModCatalog {
    enum Kind { CONTENT, GAMEPLAY, DIMENSION, OPTIMIZATION, LIBRARY, CLIENT_ONLY, SERVER_ONLY, MIXED, UNKNOWN }

    static Map<String, Kind> inspect(MinecraftServer server) {
        Set<String> content = new HashSet<>();
        for (var registry : java.util.List.of(BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM, BuiltInRegistries.ENTITY_TYPE)) {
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
        if (Set.of("minecraft", "java", "fabricloader", "fabric-api", "discoverycore").contains(id)
                || mod.getContainingMod().map(m -> m.getMetadata().getId().equals("fabric-api")).orElse(false)) {
            return Kind.LIBRARY;
        }
        if (dimensions.contains(id)) return content.contains(id) ? Kind.MIXED : Kind.DIMENSION;
        if (content.contains(id)) return Kind.CONTENT;
        return Kind.UNKNOWN;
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
