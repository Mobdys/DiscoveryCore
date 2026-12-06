package dev.discoverycore.api;

import dev.discoverycore.server.FeatureRegistry;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.Identifier;

/** The server-side adapter API. Register during Fabric initialization, check on the game thread. */
public final class DiscoveryCoreApi {
    private DiscoveryCoreApi() {}

    /**
     * Declare the owner, all client-side mod dependencies and the typed S2C receiver needed
     * for this action. Each must match its server version. The client may decline the feature.
     */
    public static void registerFeature(Identifier featureId, String ownerModId, Set<String> requiredModIds,
                                       Identifier requiredClientChannel) {
        FeatureRegistry.register(featureId, ownerModId, requiredModIds, requiredClientChannel);
    }

    /**
     * Checks this connection's completed profile and live channel advertisement.
     * An adapter must also validate the target, inventory, reach, and requested state change.
     */
    public static boolean canUse(ServerPlayer player, Identifier featureId) {
        return FeatureRegistry.canUse(player, featureId);
    }
}
