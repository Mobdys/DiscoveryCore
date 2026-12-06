package org.discoverycore.smoke;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.LoggerFactory;

public final class PackProbe {
    public static final UUID ID = UUID.fromString("70431b7c-a597-4b76-b560-f39f42a10201");
    static final String URL = System.getProperty("discovery.smoke.pack.url");

    static void offer(ServerPlayer viewer, ServerPlayer member) {
        var offer = new ClientboundResourcePackPushPacket(ID, URL, System.getProperty("discovery.smoke.pack.sha1"),
                false, Optional.empty());
        viewer.connection.send(offer);
        member.connection.send(offer);
    }

    static final Identifier TEXTURE = Identifier.parse("minecraft:textures/block/sea_lantern.png");

    static void checkTexture(Minecraft client, String role, boolean downloaded) {
        var resource = client.getResourceManager().getResource(TEXTURE).orElseThrow();
        String packed = System.getProperty("discovery.smoke.pack.packed");
        try (var input = resource.open()) {
            String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(input.readAllBytes()));
            if (downloaded != packed.equals(actual) || (!downloaded && !resource.sourcePackId().equals("vanilla"))) throw new IllegalStateException("Unexpected pack texture on " + role);
            LoggerFactory.getLogger("DiscoverySmoke").info("DC_SMOKE_PACK_TEXTURE role={} source={} sha256={}",
                    role, resource.sourcePackId(), actual);
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Could not verify the active texture", e);
        }
    }

    private PackProbe() {}
}
