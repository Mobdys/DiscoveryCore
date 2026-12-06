package dev.discoverycore.visual;

import net.fabricmc.api.ModInitializer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.resources.Identifier;

/** Fixed display primitives shared by the server and DiscoveryCore clients. */
public final class VisualPalette implements ModInitializer {
    private static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("discoverycore", "token"));
    private static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("discoverycore", "indicator"));
    public static final Block INDICATOR = new IndicatorBlock(BlockBehaviour.Properties.of().setId(BLOCK_KEY)
            .strength(2.0F).lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 7 : 0));
    public static final Item TOKEN = new LegacyToken();

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.BLOCK, BLOCK_KEY, INDICATOR);
        Registry.register(BuiltInRegistries.ITEM, ITEM_KEY, TOKEN);
    }

    private static final class LegacyToken extends Item implements eu.pb4.polymer.core.api.item.PolymerItem {
        LegacyToken() { super(new Item.Properties().setId(ITEM_KEY)); }

        @Override
        public Item getPolymerItem(net.minecraft.world.item.ItemStack stack, net.fabricmc.fabric.api.networking.v1.context.PacketContext context) {
            return net.minecraft.world.item.Items.PRISMARINE_CRYSTALS;
        }
    }

    private static final class IndicatorBlock extends Block implements eu.pb4.polymer.core.api.block.PolymerBlock {
        @Override
        public BlockState getPolymerBlockState(BlockState state, net.fabricmc.fabric.api.networking.v1.context.PacketContext context) {
            return net.minecraft.world.level.block.Blocks.REDSTONE_LAMP.defaultBlockState()
                    .setValue(BlockStateProperties.LIT, state.getValue(BlockStateProperties.LIT));
        }

        private IndicatorBlock(BlockBehaviour.Properties settings) {
            super(settings);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.LIT);
        }
    }
}
