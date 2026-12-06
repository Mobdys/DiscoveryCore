package dev.discoverycore.fixture.client;

import dev.discoverycore.fixture.PulsePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DiscoveryFixtureClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("discovery_fixture/client");

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(PulsePayload.ID, (payload, context) -> {
            context.player().sendOverlayMessage(Component.translatable(payload.lit()
                    ? "message.discovery_fixture.on" : "message.discovery_fixture.off"));
            LOGGER.info("DC_FIXTURE_PULSE position={} lit={}", payload.position(), payload.lit());
        });
    }
}
