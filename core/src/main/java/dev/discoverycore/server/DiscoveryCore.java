package dev.discoverycore.server;

import dev.discoverycore.protocol.HandshakePackets.Hello;
import dev.discoverycore.protocol.HandshakePackets.ModList;
import dev.discoverycore.protocol.HandshakePackets.Ready;
import dev.discoverycore.protocol.Manifest;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.commands.Commands;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DiscoveryCore implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("DiscoveryCore");
    private static final SecureRandom NONCES = new SecureRandom();
    private static final int TIMEOUT_TICKS = 300;
    private static final Map<ServerGamePacketListenerImpl, Handshake> SESSIONS = new IdentityHashMap<>();
    private static final Map<ServerGamePacketListenerImpl, Integer> PENDING = new IdentityHashMap<>();
    private static Map<String, ModCatalog.Kind> catalog = Map.of();

    static Handshake session(ServerGamePacketListenerImpl handler) {
        return SESSIONS.get(handler);
    }

    @Override
    public void onInitialize() {
        dev.discoverycore.protocol.HandshakePackets.register();
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            FeatureRegistry.freeze();
            catalog = ModCatalog.inspect(server);
            var totals = new HashMap<ModCatalog.Kind, Integer>();
            catalog.values().forEach(kind -> totals.merge(kind, 1, Integer::sum));
            LOG.info("DiscoveryCore cataloged {} mods: {}", catalog.size(), totals);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            SESSIONS.put(handler, new Handshake(NONCES.nextLong()));
            PENDING.put(handler, server.getTickCount());
        });
        ServerTickEvents.END_SERVER_TICK.register(DiscoveryCore::advance);
        ServerPlayNetworking.registerGlobalReceiver(ModList.ID, (packet, context) -> {
            var handler = context.player().connection;
            var session = session(handler);
            if (session == null || !session.accept(packet.version(), packet.nonce(), packet.mods(), FeatureRegistry.requiredVersions())) {
                handler.disconnect(Component.literal("Invalid DiscoveryCore manifest or handshake state"));
                return;
            }
            PENDING.remove(handler);
            if (!ServerPlayNetworking.canSend(handler, Ready.ID)) {
                session.close();
                handler.disconnect(Component.literal("DiscoveryCore acknowledgement channel unavailable"));
                return;
            }
            ServerPlayNetworking.send(context.player(), new Ready(Manifest.VERSION));
            LOG.info("DiscoveryCore profile ready for {} ({} matched mod entries)", context.player().getGameProfile().name(),
                    session.matches().size());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            SESSIONS.remove(handler);
            PENDING.remove(handler);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            PENDING.clear();
            SESSIONS.clear();
            catalog = Map.of();
        });
        registerCommands();
    }

    private static void advance(MinecraftServer server) {
        var iterator = PENDING.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var handler = entry.getKey();
            var session = session(handler);
            if (server.getTickCount() - entry.getValue() >= TIMEOUT_TICKS) {
                iterator.remove();
                if (session.phase() == Handshake.Phase.WAIT_CHANNELS) {
                    session.viewer();
                } else {
                    session.close();
                    handler.disconnect(Component.literal("DiscoveryCore adapter handshake timed out"));
                }
            } else if (session.phase() == Handshake.Phase.WAIT_CHANNELS
                    && ServerPlayNetworking.canSend(handler, Hello.ID) && ServerPlayNetworking.canSend(handler, Ready.ID)) {
                session.challenge();
                ServerPlayNetworking.send(handler.player, new Hello(Manifest.VERSION, session.nonce()));
            }
        }
    }

    private static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("discoverycore")
                .then(Commands.literal("profile").executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    var session = session(player.connection);
                    ctx.getSource().sendSuccess(() -> Component.literal(session == null ? "No session" : session.phase().name()), false);
                    return 1;
                }))
                .then(Commands.literal("catalog").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(ctx -> {
                    catalog.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry ->
                            ctx.getSource().sendSuccess(() -> Component.literal(entry.getKey() + " " + entry.getValue()), false));
                    return catalog.size();
                }))));
    }
}
