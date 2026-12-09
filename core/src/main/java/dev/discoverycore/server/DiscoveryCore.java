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
import net.fabricmc.fabric.api.modprotocol.v1.ModProtocolIds;
import net.fabricmc.fabric.api.modprotocol.v1.ModProtocolRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DiscoveryCore implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("DiscoveryCore");
    private static final SecureRandom NONCES = new SecureRandom();
    private static final int TIMEOUT_TICKS = 300;
    private static final int PROFILE_CACHE_LIMIT = 64;
    private static final Identifier FABRIC_REGISTRY_SYNC_CHANNEL =
            Identifier.fromNamespaceAndPath("fabric", "registry/sync");

    private static final Map<ServerGamePacketListenerImpl, Handshake> SESSIONS = new IdentityHashMap<>();
    private static final Map<ServerGamePacketListenerImpl, Integer> PENDING = new IdentityHashMap<>();
    private static final Map<ServerGamePacketListenerImpl, ProfileCache.Snapshot> PROFILES = new IdentityHashMap<>();
    private static final ProfileCache PROFILE_CACHE = new ProfileCache(PROFILE_CACHE_LIMIT);
    private static Map<String, ModCatalog.Kind> catalog = Map.of();
    private static RegistryAudit.Report registryAudit = new RegistryAudit.Report(Map.of(), Map.of(), java.util.List.of());

    static Handshake session(ServerGamePacketListenerImpl handler) {
        return SESSIONS.get(handler);
    }

    public static ProfileCache.Snapshot profile(ServerGamePacketListenerImpl handler) {
        return PROFILES.get(handler);
    }

    public static RegistryAudit.Report registryAudit() {
        return registryAudit;
    }

    @Override
    public void onInitialize() {
        dev.discoverycore.protocol.HandshakePackets.register();
        registerOptionalModProtocol();

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            FeatureRegistry.freeze();
            catalog = ModCatalog.inspect(server);
            registryAudit = RegistryAudit.inspect();
            var totals = new HashMap<ModCatalog.Kind, Integer>();
            catalog.values().forEach(kind -> totals.merge(kind, 1, Integer::sum));
            LOG.info("DiscoveryCore cataloged {} mods: {}", catalog.size(), totals);
            LOG.info("DiscoveryCore registry audit: {}", registryAudit.summary());
        });

        // Read-only configuration observer: never bypasses Fabric Registry Sync, only logs clear diagnostics.
        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> {
            if (registryAudit.vanillaAdmissionReady()) return;
            if (!ServerConfigurationNetworking.canSend(handler, FABRIC_REGISTRY_SYNC_CHANNEL)) {
                LOG.warn("DiscoveryCore configuration audit for {}: client lacks Fabric Registry Sync ({}); {}",
                        handler.getOwner().name(), FABRIC_REGISTRY_SYNC_CHANNEL, registryAudit.summary());
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            SESSIONS.put(handler, new Handshake(NONCES.nextLong()));
            PENDING.put(handler, server.getTickCount());
            PROFILES.put(handler, PROFILE_CACHE.resolve(
                    ProfileCache.ProfileKey.viewer(Manifest.VERSION), ContentAdapterRegistry.adaptedMods()));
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
            var snapshot = PROFILE_CACHE.resolve(
                    ProfileCache.ProfileKey.of(Manifest.VERSION, session.matches()),
                    ContentAdapterRegistry.adaptedMods());
            PROFILES.put(handler, snapshot);
            ServerPlayNetworking.send(context.player(), new Ready(Manifest.VERSION));
            LOG.info("DiscoveryCore profile ready for {} ({} matched mod entries, profile={} rev={})",
                    context.player().getGameProfile().name(), session.matches().size(),
                    snapshot.key().fingerprint(), snapshot.revision());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            SESSIONS.remove(handler);
            PENDING.remove(handler);
            PROFILES.remove(handler);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            PENDING.clear();
            SESSIONS.clear();
            PROFILES.clear();
            PROFILE_CACHE.clear();
            catalog = Map.of();
            registryAudit = new RegistryAudit.Report(Map.of(), Map.of(), java.util.List.of());
        });
        registerCommands();
    }

    private static void registerOptionalModProtocol() {
        String version = FabricLoader.getInstance().getModContainer("discoverycore")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("0.2.0");
        // Optional protocol (empty client/server requirements): advertises version without blocking vanilla clients.
        ModProtocolRegistry.register(ModProtocolIds.mod("discoverycore"), "DiscoveryCore", version, "", "");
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
                    PROFILES.put(handler, PROFILE_CACHE.resolve(
                            ProfileCache.ProfileKey.viewer(Manifest.VERSION), ContentAdapterRegistry.adaptedMods()));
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
                    var snapshot = PROFILES.get(player.connection);
                    String text = session == null ? "No session"
                            : session.phase().name() + (snapshot == null ? ""
                                    : " profile=" + snapshot.key().fingerprint() + " rev=" + snapshot.revision());
                    ctx.getSource().sendSuccess(() -> Component.literal(text), false);
                    return 1;
                }))
                .then(Commands.literal("catalog").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(ctx -> {
                    catalog.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry ->
                            ctx.getSource().sendSuccess(() -> Component.literal(entry.getKey() + " " + entry.getValue()), false));
                    return catalog.size();
                }))
                .then(Commands.literal("audit").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Audit: " + registryAudit.summary()), false);
                    ctx.getSource().sendSuccess(() -> Component.literal("Adapters: mods=" + ContentAdapterRegistry.adaptedMods().size()
                            + " blocks=" + ContentAdapterRegistry.adaptedBlocks().size()
                            + " items=" + ContentAdapterRegistry.adaptedItems().size()
                            + " tabs=" + ContentAdapterRegistry.adaptedTabs().size()
                            + " cache=" + PROFILE_CACHE.size() + "/" + PROFILE_CACHE.capacity()
                            + " (hits=" + PROFILE_CACHE.hits() + ", misses=" + PROFILE_CACHE.misses()
                            + ", evictions=" + PROFILE_CACHE.evictions() + ")"), false);
                    return registryAudit.vanillaAdmissionReady() ? 1 : 0;
                }))));
    }
}
