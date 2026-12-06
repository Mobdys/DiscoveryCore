package dev.discoverycore.fixture;

import dev.discoverycore.api.DiscoveryCoreApi;
import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

public final class DiscoveryFixture implements ModInitializer {
    private static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("discovery_fixture", "relay_token"));
    private static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("discovery_fixture", "pulse_relay"));
    static final String MOD_ID = "discovery_fixture";
    static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    static final Identifier ACTIVATE = Identifier.fromNamespaceAndPath(MOD_ID, "activate_relay");

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(PulsePayload.ID, PulsePayload.CODEC);
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("discoverycore")) {
            if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.SERVER)
                throw new IllegalStateException("Install DiscoveryCore on the server to host Discovery Fixture");
            return;
        }
        Registry.register(BuiltInRegistries.BLOCK, BLOCK_KEY,
                new PulseRelayBlock(BlockBehaviour.Properties.of().setId(BLOCK_KEY).strength(2.0F)
                        .lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 7 : 0)));
        Registry.register(BuiltInRegistries.ITEM, ITEM_KEY, new RelayToken());
        DiscoveryCoreApi.registerFeature(ACTIVATE, MOD_ID, Set.of("polymer-core"), PulsePayload.ID.id());
    }

    private static final class RelayToken extends Item implements PolymerItem {
        private RelayToken() {
            super(new Item.Properties().setId(ITEM_KEY));
        }

        @Override
        public Item getPolymerItem(ItemStack stack, PacketContext context) {
            return net.minecraft.world.item.Items.PRISMARINE_CRYSTALS;
        }

        @Override
        public Identifier getPolymerItemModel(ItemStack stack, PacketContext context, HolderLookup.Provider lookup) {
            return BuiltInRegistries.ITEM.getKey(net.minecraft.world.item.Items.PRISMARINE_CRYSTALS);
        }

        @Override
        public Component getName(ItemStack stack) {
            return Component.translatableWithFallback("item.discovery_fixture.relay_token", "Relay Token");
        }
    }
}
