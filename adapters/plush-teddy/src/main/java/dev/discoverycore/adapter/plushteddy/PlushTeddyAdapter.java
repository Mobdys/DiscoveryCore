package dev.discoverycore.adapter.plushteddy;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Entrypoint kept free of Polymer and DiscoveryCore server types so cooperating clients
 * with Plush Teddy and bundled discovery_wire can load this adapter without installing Polymer
 * or DiscoveryCore on the client.
 */
public final class PlushTeddyAdapter implements ModInitializer {
    static final String TARGET_MOD = "plush_teddy";

    @Override
    public void onInitialize() {
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("discoverycore") && loader.isModLoaded(TARGET_MOD)) {
            PlushTeddyServerHooks.register();
        }
    }
}
