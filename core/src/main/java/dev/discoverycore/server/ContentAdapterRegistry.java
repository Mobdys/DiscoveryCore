package dev.discoverycore.server;

import dev.discoverycore.protocol.Manifest;
import eu.pb4.polymer.core.api.block.PolymerBlock;
import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.rsm.api.RegistrySyncUtils;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared server-side registry for third-party content adapters. Attaches Polymer overlays and
 * server-entry flags without mutating authoritative Minecraft registries, independent of mod load order.
 */
public final class ContentAdapterRegistry {
    private static final Logger LOG = LoggerFactory.getLogger("DiscoveryCore/Adapters");
    private static final Set<String> ADAPTED_MODS = ConcurrentHashMap.newKeySet();
    private static final Map<Identifier, String> ADAPTED_BLOCKS = new ConcurrentHashMap<>();
    private static final Map<Identifier, String> ADAPTED_ITEMS = new ConcurrentHashMap<>();
    private static final Map<Identifier, String> ADAPTED_TABS = new ConcurrentHashMap<>();

    private ContentAdapterRegistry() {}

    public static void adaptBlock(String ownerModId, Identifier blockId,
                                  Function<BlockState, BlockState> vanillaState) {
        validateOwner(ownerModId);
        Objects.requireNonNull(blockId);
        Objects.requireNonNull(vanillaState);
        ADAPTED_MODS.add(ownerModId);
        ADAPTED_BLOCKS.put(blockId, ownerModId);
        FeatureRegistry.trackAdaptedMod(ownerModId);
        whenPresent(BuiltInRegistries.BLOCK, blockId, block -> {
            PolymerBlock.registerOverlay(block, (state, context) -> vanillaState.apply(state));
            LOG.debug("Attached block overlay for {} (owner={})", blockId, ownerModId);
        });
    }

    public static void adaptItem(String ownerModId, Identifier itemId, Item vanillaItem, Component fallbackName) {
        validateOwner(ownerModId);
        Objects.requireNonNull(itemId);
        Objects.requireNonNull(vanillaItem);
        ADAPTED_MODS.add(ownerModId);
        ADAPTED_ITEMS.put(itemId, ownerModId);
        FeatureRegistry.trackAdaptedMod(ownerModId);
        Identifier vanillaModel = BuiltInRegistries.ITEM.getKey(vanillaItem);
        whenPresent(BuiltInRegistries.ITEM, itemId, item -> {
            PolymerItem.registerOverlay(item, new PolymerItem() {
                @Override
                public Item getPolymerItem(ItemStack stack, PacketContext context) {
                    return vanillaItem;
                }

                @Override
                public Identifier getPolymerItemModel(ItemStack stack, PacketContext context, HolderLookup.Provider lookup) {
                    return vanillaModel;
                }

                @Override
                public void modifyBasePolymerItemStack(ItemStack out, ItemStack original,
                                                       PacketContext context, HolderLookup.Provider lookup) {
                    if (fallbackName != null && !original.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) {
                        out.set(net.minecraft.core.component.DataComponents.ITEM_NAME, fallbackName);
                    }
                }
            });
            LOG.debug("Attached item overlay for {} -> {} (owner={})", itemId, vanillaModel, ownerModId);
        });
    }

    public static void adaptCreativeTab(String ownerModId, Identifier tabId) {
        validateOwner(ownerModId);
        Objects.requireNonNull(tabId);
        ADAPTED_MODS.add(ownerModId);
        ADAPTED_TABS.put(tabId, ownerModId);
        FeatureRegistry.trackAdaptedMod(ownerModId);
        whenPresent(BuiltInRegistries.CREATIVE_MODE_TAB, tabId, tab -> {
            RegistrySyncUtils.setServerEntry(BuiltInRegistries.CREATIVE_MODE_TAB, tab);
            LOG.debug("Marked creative tab {} as server entry (owner={})", tabId, ownerModId);
        });
    }

    public static Set<String> adaptedMods() {
        return Collections.unmodifiableSet(ADAPTED_MODS);
    }

    public static Map<Identifier, String> adaptedBlocks() {
        return Collections.unmodifiableMap(ADAPTED_BLOCKS);
    }

    public static Map<Identifier, String> adaptedItems() {
        return Collections.unmodifiableMap(ADAPTED_ITEMS);
    }

    public static Map<Identifier, String> adaptedTabs() {
        return Collections.unmodifiableMap(ADAPTED_TABS);
    }

    private static void validateOwner(String ownerModId) {
        Objects.requireNonNull(ownerModId);
        if (!Manifest.validId(ownerModId)) {
            throw new IllegalArgumentException("Invalid adapter owner mod ID: " + ownerModId);
        }
    }

    private static <T> void whenPresent(Registry<T> registry, Identifier id, java.util.function.Consumer<T> action) {
        var existing = registry.getOptional(id);
        if (existing.isPresent()) {
            action.accept(existing.get());
            return;
        }
        RegistryEntryAddedCallback.event(registry).register((rawId, addedId, entry) -> {
            if (id.equals(addedId)) {
                action.accept(entry);
            }
        });
    }
}
