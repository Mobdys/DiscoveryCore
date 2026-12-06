package org.discoverycore.smoke;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.Screenshot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.InteractionHand;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.LevelSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Instrumentation for the development launch only. No receiver or content registration. */
public final class SmokeClient implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("DiscoverySmoke");
    private static final BlockPos RELAY = new BlockPos(0, 81, 0);
    private static final BlockPos LEVER = RELAY.east();
    private static final String REAL_BLOCK = "discovery_fixture:pulse_relay";
    private static final String REAL_ITEM = "discovery_fixture:relay_token";
    private final String role = System.getProperty("discovery.smoke.role", "");
    private Path directory;
    private int port;
    private boolean launched;
    private boolean listening;
    private boolean setup;
    private boolean presented;
    private boolean usedLever;
    private boolean usedRelay;
    private boolean finalObserved;
    private boolean reportedAuthority;
    private int captureAfter;
    private java.util.UUID originalViewer;
    private boolean checkedUpgrade;
    private boolean upgradedClientLoaded;
    private boolean packOffered;
    private boolean packChecked;
    private int idleMenuTicks;
    private int vanillaTicks;
    private int ticks;
    private long started;

    @Override
    public void onInitializeClient() {
        if (role.isEmpty()) return;
        if (!Set.of("host", "viewer", "member", "upgraded").contains(role)) throw new IllegalArgumentException("Invalid smoke role");
        directory = Path.of(System.getProperty("discovery.smoke.control")).toAbsolutePath();
        port = Integer.getInteger("discovery.smoke.port");
        boolean fixture = FabricLoader.getInstance().isModLoaded("discovery_fixture");
        if (fixture != !role.equals("viewer")) throw new IllegalStateException("Unexpected fixture on " + role);
        if (FabricLoader.getInstance().isModLoaded("discoverycore") != role.equals("host"))
            throw new IllegalStateException("Unexpected DiscoveryCore installation on " + role);
        if (role.equals("host")) checkInstalledJar("discoverycore");
        if (fixture) checkInstalledJar("discovery_fixture");
        LOG.info("DC_SMOKE_LOADOUT role={} fixture={} installedJars=true", role, fixture);
        ClientTickEvents.END_CLIENT_TICK.register(this::tickClient);
        if (role.equals("host")) ServerTickEvents.END_SERVER_TICK.register(this::tickServer);
    }

    private static void checkInstalledJar(String id) {
        var loader = FabricLoader.getInstance();
        var paths = loader.getModContainer(id).orElseThrow().getOrigin().getPaths();
        Path mods = loader.getGameDir().resolve("mods").toAbsolutePath().normalize();
        if (paths.size() != 1 || !paths.getFirst().toAbsolutePath().normalize().getParent().equals(mods)
                || !paths.getFirst().getFileName().toString().endsWith(".jar")) {
            throw new IllegalStateException("Expected an installed JAR in mods for " + id + ", got " + paths);
        }
    }

    private void tickClient(Minecraft client) {
        if (role.equals("viewer") && exists("disconnect-viewer") && client.level != null) {
            client.disconnectFromWorld(Component.translatable("multiplayer.status.quitting"));
            return;
        }
        if (role.equals("viewer") && exists("stop-viewer") && !exists("stop")) {
            // Disconnect can schedule a resource reload. Give the renderer time to release the server pack.
            if (client.level != null || client.gui.overlay() != null) {
                idleMenuTicks = 0;
                return;
            }
            if (++idleMenuTicks < 40) return;
            if (packChecked) {
                var texture = client.getResourceManager().getResource(PackProbe.TEXTURE).orElseThrow();
                if (!texture.sourcePackId().equals("vanilla")) return;
                PackProbe.checkTexture(client, role, false);
                LOG.info("DC_SMOKE_PACK_RESTORED bundled=true");
            }
        }
        if (exists("stop") || exists("stop-" + role)) {
            client.stop();
            return;
        }
        ticks++;
        if (client.level != null && client.gui.screen() instanceof PauseScreen) {
            client.gui.setScreen(null);
        }
        if (!launched && client.gui.screen() instanceof TitleScreen && client.gui.overlay() == null) {
            launched = true;
            started = System.nanoTime();
            if (role.equals("host")) {
                LevelSettings info = new LevelSettings("DiscoveryCore test", GameType.SURVIVAL,
                        new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), false, WorldDataConfiguration.DEFAULT);
                client.createWorldOpenFlows().createFreshLevel("DiscoveryTest", info,
                        new WorldOptions(782, false, false), registry -> registry.lookupOrThrow(Registries.WORLD_PRESET)
                                .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), client.gui.screen());
            } else {
                String address = "127.0.0.1:" + port;
                var entry = new ServerData("DiscoveryCore test", address, ServerData.Type.OTHER);
                if (PackProbe.URL != null) {
                    entry.setResourcePackStatus(role.equals("viewer")
                            ? ServerData.ServerPackStatus.ENABLED : ServerData.ServerPackStatus.DISABLED);
                }
                ConnectScreen.startConnecting(client.gui.screen(), client, ServerAddress.parseString(address),
                        entry, false, null);
            }
            return;
        }
        if (client.player == null || client.level == null || client.gameMode == null || role.equals("host")) return;
        BlockState state = client.level.getBlockState(RELAY);
        ItemStack stack = client.player.getInventory().getItem(8);
        String block = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (role.equals("upgraded")) {
            if (!usedRelay && client.gui.screen() == null && exists("upgraded-use") && hasPart(client, Blocks.SEA_LANTERN) && !stack.isEmpty()) {
                usedRelay = true;
                LOG.info("DC_SMOKE_UPGRADE_USE block={} item={} count={} position={}", block, item, stack.getCount(), client.player.blockPosition());
                use(client, RELAY);
            }
            return;
        }
        if (!presented && exists("inspect") && ticks % 5 == 0 && hasPart(client, Blocks.COPPER_BLOCK.waxed().oxidized()) && hasPart(client, Blocks.GOLD_BLOCK) && !stack.isEmpty() && !state.isAir()) {
            if (role.equals("viewer") && (!block.equals("minecraft:barrier") || !item.equals("minecraft:prismarine_crystals"))) {
                throw new IllegalStateException("Unexpected projected content " + block + " / " + item);
            }
            if (!Set.of("minecraft:barrier", REAL_BLOCK).contains(block)
                    || !Set.of("minecraft:prismarine_crystals", REAL_ITEM).contains(item)) {
                throw new IllegalStateException("Unexpected member content " + block + " / " + item);
            }
            var itemModel = new ItemStackRenderState();
            client.getItemModelResolver().updateForLiving(itemModel, stack, ItemDisplayContext.GUI, client.player);
            var itemMaterial = itemModel.pickParticleMaterial(client.level.getRandom());
            Identifier itemTexture = itemMaterial == null ? null : itemMaterial.sprite().contents().name();
            if (!Identifier.parse("minecraft:item/prismarine_crystals").equals(itemTexture)) {
                throw new IllegalStateException("Missing presentation or unexpected initial state");
            }
            presented = true;
            LOG.info("DC_SMOKE_PRESENT role={} block={} item={} coil=waxed_oxidized_copper contacts=gold_block itemTexture={} initialLit=false connectionMs={}",
                    role, block, item, itemTexture, (System.nanoTime() - started) / 1_000_000);
        }
        if (!presented) return;
        if (PackProbe.URL != null && !packChecked && exists("inspect-pack") && client.gui.overlay() == null) {
            PackProbe.checkTexture(client, role, role.equals("viewer"));
            packChecked = true;
        }
        if (!usedLever && role.equals("viewer") && exists("lever")) {
            usedLever = true;
            use(client, LEVER);
        }
        if (!usedRelay && exists(role + "-use")) {
            usedRelay = true;
            use(client, RELAY);
        }
        if (!finalObserved && hasPart(client, Blocks.SEA_LANTERN)) {
            finalObserved = true;
            captureAfter = ticks + 40;
            LOG.info("DC_SMOKE_SHARED_UPDATE role={} lit=true", role);
        }
        if (captureAfter > 0 && ticks >= captureAfter && client.gui.screen() == null && client.gui.overlay() == null) {
            if (!hasPart(client, Blocks.SEA_LANTERN)) throw new IllegalStateException("Relay reverted before capture");
            captureAfter = 0;
            Screenshot.grab(client.gameDirectory, role + "-relay.png",
                    client.gameRenderer.mainRenderTarget(), 1, message -> LOG.info("DC_SMOKE_SCREENSHOT role={} {}", role, message.getString()));
        }
    }

    private static boolean hasPart(Minecraft client, Block material) {
        for (var entity : client.level.entitiesForRendering()) {
            if (entity instanceof net.minecraft.world.entity.Display.BlockDisplay display
                    && display.position().distanceToSqr(Vec3.atCenterOf(RELAY)) < 1
                    && display.blockRenderState() != null && display.blockRenderState().blockState().is(material))
                return true;
        }
        return false;
    }

    private static void use(Minecraft client, BlockPos pos) {
        // Send precisely the same sequenced interaction as the ordinary mouse control.
        Vec3 hit = Vec3.atCenterOf(pos).add(0, 0, 0.5);
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(hit, Direction.SOUTH, pos, false));
    }

    private void tickServer(MinecraftServer server) {
        if (!listening) {
            try {
                // Bind only loopback. openToLan() would advertise to the local network.
                server.setUsesAuthentication(false);
                server.getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"), port);
                listening = true;
                LOG.info("DC_SMOKE_LISTENING port={}", port);
            } catch (IOException e) {
                throw new IllegalStateException("Loopback bind failed", e);
            }
        }
        ServerPlayer vanilla = server.getPlayerList().getPlayerByName("DCVanilla");
        if (vanilla != null && vanilla.connection.hasClientLoaded()) vanillaTicks++;
        if (vanilla != null && vanillaTicks == 1) preparePlayer(vanilla, server.overworld(), 0.5, 3.3, 180f);
        if (vanilla != null && vanillaTicks == 340) {
            LOG.info("DC_SMOKE_VANILLA_CONNECTED loadedTicks={} players={}", vanillaTicks, server.getPlayerCount());
        }
        ServerPlayer viewer = server.getPlayerList().getPlayerByName("DCViewer");
        ServerPlayer member = server.getPlayerList().getPlayerByName("DCMember");
        if (viewer == null || member == null) return;
        ServerLevel world = server.overworld();
        if (PackProbe.URL != null && !packOffered && exists("offer-pack")) {
            PackProbe.offer(viewer, member);
            packOffered = true;
        }
        if (!setup) {
            originalViewer = viewer.getUUID();
            Block relay = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(REAL_BLOCK)).orElseThrow();
            for (int x = -3; x <= 3; x++) {
                for (int z = -2; z <= 4; z++) {
                    world.setBlockAndUpdate(new BlockPos(x, 79, z), Blocks.SMOOTH_STONE.defaultBlockState());
                }
            }
            world.setBlockAndUpdate(RELAY, relay.defaultBlockState());
            world.setBlockAndUpdate(LEVER.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            world.setBlockAndUpdate(LEVER, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
            preparePlayer(viewer, world, 0.5, 3.3, 180.0f);
            preparePlayer(member, world, -1.3, 2.8, -142.0f);
            setup = true;
            LOG.info("DC_SMOKE_CONCURRENT players={} world={}", server.getPlayerCount(), world.dimension().identifier());
        }
        if (reportedAuthority && !upgradedClientLoaded && exists("await-upgraded") && viewer.connection.hasClientLoaded()) {
            upgradedClientLoaded = true;
            LOG.info("DC_SMOKE_UPGRADED_TERRAIN_READY position={} inventory={}", viewer.blockPosition(), viewer.getInventory().getItem(8));
        }
        if (reportedAuthority && exists("upgraded-use") && !checkedUpgrade
                && !world.getBlockState(RELAY).getValue(BlockStateProperties.LIT)) {
            ItemStack retained = viewer.getInventory().getItem(8);
            if (!originalViewer.equals(viewer.getUUID()) || retained.getCount() != 1
                    || !REAL_ITEM.equals(BuiltInRegistries.ITEM.getKey(retained.getItem()).toString())) {
                throw new IllegalStateException("Reconnect did not preserve player identity and real item");
            }
            checkedUpgrade = true;
            LOG.info("DC_SMOKE_UPGRADED samePlayer=true realTokens=1 lit=false");
        }
        if (!reportedAuthority && world.getBlockState(RELAY).getValue(BlockStateProperties.LIT)) {
            reportedAuthority = true;
            for (ServerPlayer player : new ServerPlayer[]{viewer, member}) {
                ItemStack stack = player.getInventory().getItem(8);
                if (stack.getCount() != 1 || !BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(REAL_ITEM)) {
                    throw new IllegalStateException("Authoritative inventory changed for " + player.getName().getString());
                }
            }
            if (!BuiltInRegistries.BLOCK.getKey(world.getBlockState(RELAY).getBlock()).toString().equals(REAL_BLOCK)) {
                throw new IllegalStateException("Authoritative block replaced");
            }
            LOG.info("DC_SMOKE_AUTHORITATIVE block={} item={} lit=true activePlayers={}", REAL_BLOCK, REAL_ITEM,
                    server.getPlayerCount());
        }
        if (world.getBlockState(LEVER).getValue(BlockStateProperties.POWERED) && !exists("lever-confirmed")) {
            try {
                Files.createFile(directory.resolve("lever-confirmed"));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            LOG.info("DC_SMOKE_VANILLA_LEVER powered=true");
        }
    }

    private static void preparePlayer(ServerPlayer player, ServerLevel world, double x, double z, float yaw) {
        player.teleportTo(world, x, 80.0, z, Set.of(), yaw, 12.0f, true);
        player.getInventory().setItem(8, new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse(REAL_ITEM)).orElseThrow()));
        player.containerMenu.broadcastChanges();
    }

    private boolean exists(String name) {
        return Files.exists(directory.resolve(name));
    }
}
