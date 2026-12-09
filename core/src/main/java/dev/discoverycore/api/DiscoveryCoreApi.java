package dev.discoverycore.api;

import dev.discoverycore.server.ContentAdapterRegistry;
import dev.discoverycore.server.FeatureRegistry;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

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
     * Declare a server-checked feature gated by exact owner and dependency mod versions without
     * requiring a custom S2C packet channel (for third-party content mods without custom packets).
     */
    public static void registerModFeature(Identifier featureId, String ownerModId, Set<String> requiredModIds) {
        FeatureRegistry.registerModFeature(featureId, ownerModId, requiredModIds);
    }

    /**
     * Checks this connection's completed profile and live channel advertisement.
     * An adapter must also validate the target, inventory, reach, and requested state change.
     */
    public static boolean canUse(ServerPlayer player, Identifier featureId) {
        return FeatureRegistry.canUse(player, featureId);
    }

    /**
     * Checks whether this player completed the DiscoveryCore handshake with an exact version match
     * for the given server-installed mod ID.
     */
    public static boolean hasMatchedMod(ServerPlayer player, String modId) {
        return FeatureRegistry.hasMatchedMod(player, modId);
    }

    /**
     * Adapts an authoritative third-party block by ID to a vanilla block state at the network boundary
     * without mutating the server registry. Safe regardless of Fabric mod initialization order.
     */
    public static void adaptBlock(String ownerModId, Identifier blockId,
                                  Function<BlockState, BlockState> vanillaState) {
        ContentAdapterRegistry.adaptBlock(ownerModId, blockId, vanillaState);
    }

    /**
     * Adapts an authoritative third-party item by ID to a vanilla item representation and fallback name
     * at the network boundary without mutating the server registry or saved item stacks.
     */
    public static void adaptItem(String ownerModId, Identifier itemId, Item vanillaItem, Component fallbackName) {
        ContentAdapterRegistry.adaptItem(ownerModId, itemId, vanillaItem, fallbackName);
    }

    /**
     * Marks a third-party creative mode tab as a server-only entry so Fabric Registry Sync does not
     * reject vanilla viewers for an otherwise adapted mod.
     */
    public static void adaptCreativeTab(String ownerModId, Identifier tabId) {
        ContentAdapterRegistry.adaptCreativeTab(ownerModId, tabId);
    }
}
