package dev.discoverycore.adapter.netherores;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Entrypoint kept free of Polymer and DiscoveryCore server types so cooperating clients
 * with Nether and End Ores and bundled discovery_wire can load this adapter without Polymer
 * or DiscoveryCore on the client.
 */
public final class NetherOresAdapter implements ModInitializer {
    static final String TARGET_MOD = "nether_ores_reborn";

    @Override
    public void onInitialize() {
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("discoverycore") && loader.isModLoaded(TARGET_MOD)) {
            NetherOresServerHooks.register();
        }
    }
}
