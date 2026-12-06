package dev.discoverycore.client;

import dev.discoverycore.protocol.HandshakePackets.Hello;
import dev.discoverycore.protocol.HandshakePackets.ModList;
import dev.discoverycore.protocol.HandshakePackets.Ready;
import dev.discoverycore.protocol.Manifest;
import java.util.TreeMap;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

public final class DiscoveryCoreClient implements ClientModInitializer {
    private boolean replied;
    private boolean ready;

    @Override
    public void onInitializeClient() {
        ClientPlayConnectionEvents.INIT.register((handler, client) -> {
            replied = false;
            ready = false;
        });
        ClientPlayNetworking.registerGlobalReceiver(Hello.ID, (packet, context) -> {
            if (replied || packet.version() != Manifest.VERSION) {
                context.player().connection.getConnection().disconnect(Component.literal("Unsupported DiscoveryCore handshake"));
                return;
            }
            var installed = new TreeMap<String, String>();
            FabricLoader.getInstance().getAllMods().forEach(mod -> {
                var meta = mod.getMetadata();
                if (meta.getEnvironment() != ModEnvironment.CLIENT) {
                    installed.put(meta.getId(), meta.getVersion().getFriendlyString());
                }
            });
            try {
                var response = new ModList(Manifest.VERSION, packet.nonce(), installed);
                replied = true;
                ClientPlayNetworking.send(response);
            } catch (IllegalArgumentException e) {
                context.player().connection.getConnection().disconnect(Component.literal("DiscoveryCore manifest: " + e.getMessage()));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Ready.ID, (packet, context) -> {
            if (!replied || ready || packet.version() != Manifest.VERSION) {
                context.player().connection.getConnection().disconnect(Component.literal("Invalid DiscoveryCore acknowledgement"));
                return;
            }
            ready = true;
            LoggerFactory.getLogger("DiscoveryCore").info("DiscoveryCore handshake complete");
        });
    }
}
