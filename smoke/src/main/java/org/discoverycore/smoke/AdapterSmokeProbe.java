package org.discoverycore.smoke;

import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Optional client probe for dedicated-server third-party adapter verification.
 * Inactive unless -Ddiscovery.adapterProbe.role is explicitly set.
 */
public final class AdapterSmokeProbe implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("DiscoveryAdapterProbe");
    private static final BlockPos TEDDY_POS = new BlockPos(0, -59, 2);
    private static final BlockPos LEVER_POS = new BlockPos(1, -59, 2);
    private static final BlockPos NETHER_ORE_POS = new BlockPos(2, -59, 2);
    private static final BlockPos END_ORE_POS = new BlockPos(-2, -59, 2);

    private final String role = System.getProperty("discovery.adapterProbe.role", "");
    private Path controlDir;
    private boolean inspected;
    private int actionStage;
    private int nextActionTick;
    private boolean acted;
    private boolean captured;
    private int ticks;

    @Override
    public void onInitializeClient() {
        if (role.isEmpty()) return;
        controlDir = Path.of(System.getProperty("discovery.adapterProbe.control")).toAbsolutePath();
        LOG.info("DC_ADAPTER_PROBE_INIT role={}", role);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        if (exists("stop") || exists("stop-" + role)) {
            client.stop();
            return;
        }
        if (client.level != null && client.gui.screen() instanceof PauseScreen) {
            client.gui.setScreen(null);
        }
        if (client.player == null || client.level == null || client.gameMode == null) return;
        ticks++;

        if (!inspected && exists("inspect") && ticks % 5 == 0) {
            String teddyBlock = BuiltInRegistries.BLOCK.getKey(client.level.getBlockState(TEDDY_POS).getBlock()).toString();
            String netherOre = BuiltInRegistries.BLOCK.getKey(client.level.getBlockState(NETHER_ORE_POS).getBlock()).toString();
            String endOre = BuiltInRegistries.BLOCK.getKey(client.level.getBlockState(END_ORE_POS).getBlock()).toString();
            ItemStack slot0 = client.player.getInventory().getItem(0);
            ItemStack slot1 = client.player.getInventory().getItem(1);
            int displayParts = countDisplayParts(client, TEDDY_POS);
            boolean hasBrownWoolPart = hasDisplayMaterial(client, TEDDY_POS, Blocks.WOOL.brown());
            if (!slot0.isEmpty() && !slot1.isEmpty() && displayParts >= 8) {
                String item0 = BuiltInRegistries.ITEM.getKey(slot0.getItem()).toString();
                String item1 = BuiltInRegistries.ITEM.getKey(slot1.getItem()).toString();
                inspected = true;
                LOG.info("DC_ADAPTER_PROBE_VISUAL role={} teddyBlock={} displayParts={} brownWoolPart={} netherOre={} endOre={} item0={} item1={}",
                        role, teddyBlock, displayParts, hasBrownWoolPart, netherOre, endOre, item0, item1);
            }
        }

        if (inspected && !acted && exists("act-" + role) && ticks >= nextActionTick) {
            if ("viewer".equals(role)) {
                if (actionStage == 0) {
                    // 1) Ordinary vanilla lever must continue working for vanilla viewers
                    client.player.getInventory().setSelectedSlot(8);
                    useOn(client, LEVER_POS, Direction.UP);
                    actionStage = 1;
                    nextActionTick = ticks + 10;
                } else if (actionStage == 1) {
                    // 2) Attempt to place held Plush Teddy item (slot 0) -> must be denied
                    client.player.getInventory().setSelectedSlot(0);
                    useOn(client, new BlockPos(0, -60, 3), Direction.UP);
                    actionStage = 2;
                    nextActionTick = ticks + 10;
                } else {
                    // 3) Attempt to place held Nether Diamond Ore item (slot 1) -> must be denied
                    client.player.getInventory().setSelectedSlot(1);
                    useOn(client, new BlockPos(2, -60, 3), Direction.UP);
                    acted = true;
                    LOG.info("DC_ADAPTER_PROBE_ACTED role=viewer actions=lever,place_teddy,place_ore");
                }
            } else if ("modded".equals(role)) {
                if (actionStage == 0) {
                    // 1) Place Plush Teddy (slot 0) on (-1, -60, 3) -> must be allowed
                    client.player.getInventory().setSelectedSlot(0);
                    useOn(client, new BlockPos(-1, -60, 3), Direction.UP);
                    actionStage = 1;
                    nextActionTick = ticks + 10;
                } else {
                    // 2) Place End Emerald Ore (slot 1) on (-2, -60, 3) -> must be allowed
                    client.player.getInventory().setSelectedSlot(1);
                    useOn(client, new BlockPos(-2, -60, 3), Direction.UP);
                    acted = true;
                    LOG.info("DC_ADAPTER_PROBE_ACTED role=modded actions=place_teddy,place_ore");
                }
            }
        }

        if (acted && !captured && exists("capture") && client.gui.screen() == null && client.gui.overlay() == null) {
            captured = true;
            Screenshot.grab(client.gameDirectory, role + "-realmods.png",
                    client.gameRenderer.mainRenderTarget(), 1,
                    msg -> LOG.info("DC_ADAPTER_PROBE_SCREENSHOT role={} {}", role, msg.getString()));
        }
    }

    private static int countDisplayParts(Minecraft client, BlockPos pos) {
        int count = 0;
        for (var entity : client.level.entitiesForRendering()) {
            if (entity instanceof Display.BlockDisplay display
                    && display.position().distanceToSqr(Vec3.atCenterOf(pos)) < 1.0) {
                count++;
            }
        }
        return count;
    }

    private static boolean hasDisplayMaterial(Minecraft client, BlockPos pos, Block material) {
        for (var entity : client.level.entitiesForRendering()) {
            if (entity instanceof Display.BlockDisplay display
                    && display.position().distanceToSqr(Vec3.atCenterOf(pos)) < 1.0
                    && display.blockRenderState() != null
                    && display.blockRenderState().blockState().is(material)) {
                return true;
            }
        }
        return false;
    }

    private static void useOn(Minecraft client, BlockPos pos, Direction face) {
        Vec3 hit = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, pos, false));
    }

    private boolean exists(String name) {
        return Files.exists(controlDir.resolve(name));
    }
}
