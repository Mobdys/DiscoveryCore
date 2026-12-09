package dev.discoverycore.adapter.plushteddy;

import dev.discoverycore.api.DiscoveryCoreApi;
import eu.pb4.polymer.virtualentity.api.BlockWithElementHolder;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Server-only registration hooks loaded only when both discoverycore and plush_teddy are present. */
final class PlushTeddyServerHooks {
    static final Identifier TEDDY_ID = Identifier.fromNamespaceAndPath(PlushTeddyAdapter.TARGET_MOD, "teddy_bear_normal");
    static final Identifier TAB_ID = Identifier.fromNamespaceAndPath(PlushTeddyAdapter.TARGET_MOD, "maple_group_furniture");
    static final Identifier USE_FEATURE = Identifier.fromNamespaceAndPath(PlushTeddyAdapter.TARGET_MOD, "use_plush");
    private static final Logger LOG = LoggerFactory.getLogger("DiscoveryAdapter/PlushTeddy");

    private PlushTeddyServerHooks() {}

    static void register() {
        DiscoveryCoreApi.adaptBlock(PlushTeddyAdapter.TARGET_MOD, TEDDY_ID, state -> Blocks.BARRIER.defaultBlockState());
        DiscoveryCoreApi.adaptItem(PlushTeddyAdapter.TARGET_MOD, TEDDY_ID, Items.WOOL.brown(),
                Component.translatableWithFallback("block.plush_teddy.teddy_bear_normal", "Teddy Bear"));
        DiscoveryCoreApi.adaptCreativeTab(PlushTeddyAdapter.TARGET_MOD, TAB_ID);
        DiscoveryCoreApi.registerModFeature(USE_FEATURE, PlushTeddyAdapter.TARGET_MOD, Set.of());
        attachDisplayOverlay();
        registerGuards();
        LOG.info("Registered DiscoveryCore adapter for {} (block={}, tab={})", PlushTeddyAdapter.TARGET_MOD, TEDDY_ID, TAB_ID);
    }

    private static void attachDisplayOverlay() {
        BlockWithElementHolder holderFactory = new BlockWithElementHolder() {
            @Override
            public ElementHolder createElementHolder(ServerLevel world, BlockPos pos, BlockState state) {
                return new TeddyDisplay(state);
            }
        };
        var existing = BuiltInRegistries.BLOCK.getOptional(TEDDY_ID);
        if (existing.isPresent()) {
            BlockWithElementHolder.registerOverlay(existing.get(), holderFactory);
            return;
        }
        RegistryEntryAddedCallback.event(BuiltInRegistries.BLOCK).register((rawId, id, block) -> {
            if (TEDDY_ID.equals(id)) {
                BlockWithElementHolder.registerOverlay(block, holderFactory);
            }
        });
    }

    private static void registerGuards() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            BlockState target = world.getBlockState(pos);
            ItemStack held = sp.getItemInHand(hand);
            boolean targetIsTeddy = isTeddyBlock(target.getBlock());
            boolean holdingTeddy = isTeddyItem(held);
            if (!targetIsTeddy && !holdingTeddy) return InteractionResult.PASS;

            if (sp.isSpectator() || !sp.isWithinBlockInteractionRange(pos, 0) || !sp.mayInteract(sp.level(), pos)) {
                return InteractionResult.FAIL;
            }
            if (!DiscoveryCoreApi.canUse(sp, USE_FEATURE)) {
                sp.sendSystemMessage(Component.literal("Plush Teddy requires a compatible Plush Teddy client."), true);
                sp.containerMenu.broadcastChanges();
                LOG.info("DC_ADAPTER_DENIED mod={} action={} player={} position={}",
                        PlushTeddyAdapter.TARGET_MOD, holdingTeddy ? "place" : "interact", sp.getGameProfile().name(), pos);
                return InteractionResult.FAIL;
            }
            LOG.info("DC_ADAPTER_ALLOWED mod={} action={} player={} position={}",
                    PlushTeddyAdapter.TARGET_MOD, holdingTeddy ? "place" : "interact", sp.getGameProfile().name(), pos);
            return InteractionResult.PASS;
        });

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (world.isClientSide() || !(player instanceof ServerPlayer sp)) return true;
            if (!isTeddyBlock(state.getBlock())) return true;
            if (!DiscoveryCoreApi.canUse(sp, USE_FEATURE)) {
                sp.sendSystemMessage(Component.literal("Plush Teddy requires a compatible Plush Teddy client."), true);
                LOG.info("DC_ADAPTER_DENIED mod={} action=break player={} position={}",
                        PlushTeddyAdapter.TARGET_MOD, sp.getGameProfile().name(), pos);
                return false;
            }
            LOG.info("DC_ADAPTER_ALLOWED mod={} action=break player={} position={}",
                    PlushTeddyAdapter.TARGET_MOD, sp.getGameProfile().name(), pos);
            return true;
        });
    }

    private static boolean isTeddyBlock(Block block) {
        return TEDDY_ID.equals(BuiltInRegistries.BLOCK.getKey(block));
    }

    private static boolean isTeddyItem(ItemStack stack) {
        return !stack.isEmpty() && TEDDY_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }
}
