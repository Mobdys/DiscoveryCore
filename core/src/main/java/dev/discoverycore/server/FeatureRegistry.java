package dev.discoverycore.server;

import dev.discoverycore.protocol.Manifest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class FeatureRegistry {
    private record Rule(Set<String> requiredMods, Identifier channel) {}
    private static final Map<Identifier, Rule> RULES = new HashMap<>();
    private static final Set<String> TRACKED_MODS = new HashSet<>();
    private static Map<String, String> requiredVersions = Map.of();
    private static boolean frozen;

    private FeatureRegistry() {}

    public static void register(Identifier featureId, String owner, Set<String> dependencies, Identifier channel) {
        Objects.requireNonNull(channel);
        registerInternal(featureId, owner, dependencies, channel);
    }

    /** Registers a feature gated by exact mod version matching without requiring a custom S2C packet channel. */
    public static void registerModFeature(Identifier featureId, String owner, Set<String> dependencies) {
        registerInternal(featureId, owner, dependencies, null);
    }

    static void trackAdaptedMod(String modId) {
        if (!Manifest.validId(modId)) throw new IllegalArgumentException("Invalid adapted mod ID: " + modId);
        TRACKED_MODS.add(modId);
    }

    private static void registerInternal(Identifier featureId, String owner, Set<String> dependencies, Identifier channel) {
        if (frozen) throw new IllegalStateException("Register DiscoveryCore features during mod initialization");
        Objects.requireNonNull(featureId);
        Objects.requireNonNull(owner);
        Objects.requireNonNull(dependencies);
        var required = new HashSet<>(dependencies);
        required.add(owner);
        if (!required.stream().allMatch(Manifest::validId)) throw new IllegalArgumentException("Invalid required mod ID");
        var rule = new Rule(Set.copyOf(required), channel);
        if (RULES.putIfAbsent(featureId, rule) != null) throw new IllegalArgumentException("Duplicate feature " + featureId);
    }

    static void freeze() {
        var versions = new HashMap<String, String>();
        var allIds = new HashSet<>(TRACKED_MODS);
        for (Rule rule : RULES.values()) {
            allIds.addAll(rule.requiredMods);
        }
        for (String id : allIds) {
            FabricLoader.getInstance().getModContainer(id).ifPresent(mod ->
                    versions.put(id, mod.getMetadata().getVersion().getFriendlyString()));
        }
        requiredVersions = Map.copyOf(versions);
        frozen = true;
    }

    static Map<String, String> requiredVersions() { return requiredVersions; }

    public static boolean hasMatchedMod(ServerPlayer player, String modId) {
        if (player == null || modId == null) return false;
        Handshake session = DiscoveryCore.session(player.connection);
        return session != null && session.phase() == Handshake.Phase.READY
                && session.matches().contains(modId);
    }

    public static boolean canUse(ServerPlayer player, Identifier featureId) {
        Rule rule = RULES.get(featureId);
        Handshake session = DiscoveryCore.session(player.connection);
        if (rule == null || session == null || session.phase() != Handshake.Phase.READY) {
            return false;
        }
        if (!session.matches().containsAll(rule.requiredMods)) {
            return false;
        }
        return rule.channel == null || ServerPlayNetworking.canSend(player, rule.channel);
    }
}
