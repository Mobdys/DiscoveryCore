package dev.discoverycore.server;

import dev.discoverycore.protocol.Manifest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.Identifier;

public final class FeatureRegistry {
    private record Rule(Set<String> requiredMods, Identifier channel) {}
    private static final Map<Identifier, Rule> RULES = new HashMap<>();
    private static Map<String, String> requiredVersions = Map.of();
    private static boolean frozen;

    private FeatureRegistry() {}

    public static void register(Identifier featureId, String owner, Set<String> dependencies, Identifier channel) {
        if (frozen) throw new IllegalStateException("Register DiscoveryCore features during mod initialization");
        Objects.requireNonNull(featureId);
        Objects.requireNonNull(channel);
        var required = new HashSet<>(dependencies);
        required.add(owner);
        if (!required.stream().allMatch(Manifest::validId)) throw new IllegalArgumentException("Invalid required mod ID");
        var rule = new Rule(Set.copyOf(required), channel);
        if (RULES.putIfAbsent(featureId, rule) != null) throw new IllegalArgumentException("Duplicate feature " + featureId);
    }

    static void freeze() {
        var versions = new HashMap<String, String>();
        for (Rule rule : RULES.values()) {
            for (String id : rule.requiredMods) {
                FabricLoader.getInstance().getModContainer(id).ifPresent(mod ->
                        versions.put(id, mod.getMetadata().getVersion().getFriendlyString()));
            }
        }
        requiredVersions = Map.copyOf(versions);
        frozen = true;
    }

    static Map<String, String> requiredVersions() { return requiredVersions; }

    public static boolean canUse(ServerPlayer player, Identifier featureId) {
        Rule rule = RULES.get(featureId);
        Handshake session = DiscoveryCore.session(player.connection);
        return rule != null && session != null && session.phase() == Handshake.Phase.READY
                && session.matches().containsAll(rule.requiredMods)
                && ServerPlayNetworking.canSend(player, rule.channel);
    }
}
