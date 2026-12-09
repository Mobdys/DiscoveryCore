package dev.discoverycore.adapter.netherores;

import dev.discoverycore.api.DiscoveryCoreApi;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Server-only registration hooks loaded only when both discoverycore and nether_ores_reborn are present. */
final class NetherOresServerHooks {
    static final Identifier MINE_FEATURE = Identifier.fromNamespaceAndPath(NetherOresAdapter.TARGET_MOD, "mine_ore");
    private static final Logger LOG = LoggerFactory.getLogger("DiscoveryAdapter/NetherOres");

    private record OreMapping(String path, Block vanillaBlock, Item vanillaItem, String fallbackName) {}

    private static final List<OreMapping> MAPPINGS = List.of(
            new OreMapping("coal_ore", Blocks.DEEPSLATE_COAL_ORE, Items.DEEPSLATE_COAL_ORE, "Nether Coal Ore"),
            new OreMapping("copper_ore", Blocks.DEEPSLATE_COPPER_ORE, Items.DEEPSLATE_COPPER_ORE, "Nether Copper Ore"),
            new OreMapping("diamond_ore", Blocks.DEEPSLATE_DIAMOND_ORE, Items.DEEPSLATE_DIAMOND_ORE, "Nether Diamond Ore"),
            new OreMapping("emerald_ore", Blocks.DEEPSLATE_EMERALD_ORE, Items.DEEPSLATE_EMERALD_ORE, "Nether Emerald Ore"),
            new OreMapping("gold_ore", Blocks.NETHER_GOLD_ORE, Items.NETHER_GOLD_ORE, "Nether Gold Ore"),
            new OreMapping("iron_ore", Blocks.DEEPSLATE_IRON_ORE, Items.DEEPSLATE_IRON_ORE, "Nether Iron Ore"),
            new OreMapping("lapis_ore", Blocks.DEEPSLATE_LAPIS_ORE, Items.DEEPSLATE_LAPIS_ORE, "Nether Lapis Ore"),
            new OreMapping("redstone_ore", Blocks.DEEPSLATE_REDSTONE_ORE, Items.DEEPSLATE_REDSTONE_ORE, "Nether Redstone Ore"),
            new OreMapping("end_coal_ore", Blocks.COAL_ORE, Items.COAL_ORE, "End Coal Ore"),
            new OreMapping("end_copper_ore", Blocks.COPPER_ORE, Items.COPPER_ORE, "End Copper Ore"),
            new OreMapping("end_diamond_ore", Blocks.DIAMOND_ORE, Items.DIAMOND_ORE, "End Diamond Ore"),
            new OreMapping("end_emerald_ore", Blocks.EMERALD_ORE, Items.EMERALD_ORE, "End Emerald Ore"),
            new OreMapping("end_gold_ore", Blocks.GOLD_ORE, Items.GOLD_ORE, "End Gold Ore"),
            new OreMapping("end_iron_ore", Blocks.IRON_ORE, Items.IRON_ORE, "End Iron Ore"),
            new OreMapping("end_lapis_ore", Blocks.LAPIS_ORE, Items.LAPIS_ORE, "End Lapis Ore"),
            new OreMapping("end_redstone_ore", Blocks.REDSTONE_ORE, Items.REDSTONE_ORE, "End Redstone Ore")
    );

    private NetherOresServerHooks() {}

    static void register() {
        for (OreMapping mapping : MAPPINGS) {
            Identifier id = Identifier.fromNamespaceAndPath(NetherOresAdapter.TARGET_MOD, mapping.path);
            BlockState projected = mapping.vanillaBlock.defaultBlockState();
            DiscoveryCoreApi.adaptBlock(NetherOresAdapter.TARGET_MOD, id, state -> projected);
            DiscoveryCoreApi.adaptItem(NetherOresAdapter.TARGET_MOD, id, mapping.vanillaItem,
                    Component.translatableWithFallback("block." + NetherOresAdapter.TARGET_MOD + "." + mapping.path, mapping.fallbackName));
        }
        DiscoveryCoreApi.registerModFeature(MINE_FEATURE, NetherOresAdapter.TARGET_MOD, Set.of());
        registerGuards();
        LOG.info("Registered DiscoveryCore adapter for {} ({} ore blocks and items)", NetherOresAdapter.TARGET_MOD, MAPPINGS.size());
    }

    private static void registerGuards() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
            ItemStack held = sp.getItemInHand(hand);
            if (!isTargetItem(held)) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            if (sp.isSpectator() || !sp.isWithinBlockInteractionRange(pos, 0) || !sp.mayInteract(sp.level(), pos)) {
                return InteractionResult.FAIL;
            }
            if (!DiscoveryCoreApi.canUse(sp, MINE_FEATURE)) {
                sp.sendSystemMessage(Component.literal("Nether & End Ores requires a compatible client mod."), true);
                sp.containerMenu.broadcastChanges();
                LOG.info("DC_ADAPTER_DENIED mod={} action=place player={} position={}",
                        NetherOresAdapter.TARGET_MOD, sp.getGameProfile().name(), pos);
                return InteractionResult.FAIL;
            }
            LOG.info("DC_ADAPTER_ALLOWED mod={} action=place player={} position={}",
                    NetherOresAdapter.TARGET_MOD, sp.getGameProfile().name(), pos);
            return InteractionResult.PASS;
        });

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (world.isClientSide() || !(player instanceof ServerPlayer sp)) return true;
            if (!isTargetBlock(state.getBlock())) return true;
            if (!DiscoveryCoreApi.canUse(sp, MINE_FEATURE)) {
                sp.sendSystemMessage(Component.literal("Nether & End Ores requires a compatible client mod."), true);
                LOG.info("DC_ADAPTER_DENIED mod={} action=break player={} position={}",
                        NetherOresAdapter.TARGET_MOD, sp.getGameProfile().name(), pos);
                return false;
            }
            LOG.info("DC_ADAPTER_ALLOWED mod={} action=break player={} position={}",
                    NetherOresAdapter.TARGET_MOD, sp.getGameProfile().name(), pos);
            return true;
        });
    }

    private static boolean isTargetBlock(Block block) {
        return NetherOresAdapter.TARGET_MOD.equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace());
    }

    private static boolean isTargetItem(ItemStack stack) {
        return !stack.isEmpty() && NetherOresAdapter.TARGET_MOD.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }
}
