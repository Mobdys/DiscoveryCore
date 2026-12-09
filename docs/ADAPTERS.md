# Adapting content for vanilla viewers

## Shared third-party adapter API

External adapters live in separate Gradle subprojects (`adapters/*`) and separate runtime JARs so `core` stays mod-agnostic and no third-party mod JARs or assets need to be bundled. Use `DiscoveryCoreApi` to attach connection-boundary representations without mutating authoritative server registries:

```java
DiscoveryCoreApi.adaptBlock("my_mod", Identifier.fromNamespaceAndPath("my_mod", "widget"),
        state -> Blocks.BARRIER.defaultBlockState());
DiscoveryCoreApi.adaptItem("my_mod", Identifier.fromNamespaceAndPath("my_mod", "widget"),
        Items.IRON_INGOT, Component.translatableWithFallback("block.my_mod.widget", "Widget"));
DiscoveryCoreApi.adaptCreativeTab("my_mod", Identifier.fromNamespaceAndPath("my_mod", "tab"));
DiscoveryCoreApi.registerModFeature(USE_WIDGET, "my_mod", Set.of());
```

- **Load-order safety:** `adaptBlock`, `adaptItem`, and `adaptCreativeTab` apply immediately when the target ID is already registered, or attach via `RegistryEntryAddedCallback` the moment the third-party mod registers it.
- **Polymer-free cooperating clients:** Keep `ModInitializer#onInitialize()` free of `DiscoveryCoreApi` and Polymer imports by gating a separate server-hooks helper class behind `FabricLoader.isModLoaded("discoverycore") && FabricLoader.isModLoaded("my_mod")`. That lets cooperating players install the target mod + adapter JAR (with nested `discovery_wire`) without needing `discoverycore` or Polymer on the client.
- **Virtual 3D displays:** For non-cubic or directional blocks, attach a `BlockWithElementHolder` overlay (for example `TeddyDisplay` in `adapters/plush-teddy` or `RelayDisplay` in `fixture`) using vanilla `BlockDisplayElement` primitives. Virtual elements exist only on the wire and persist zero entities to world chunks.
- **Server-side authority:** Guard placement, breaking, and interactions on the server with `DiscoveryCoreApi.canUse(player, featureId)` alongside live target, reach, world, and inventory checks. Preserve ordinary vanilla actions (`InteractionResult.PASS` for non-target blocks/items).

## Reference examples

- **`fixture` (`discovery_fixture`):** First-party two-state relay (`PulseRelayBlock` + 8-part `RelayDisplay`), prismarine token (`RelayToken`), and private S2C `PulsePayload` channel.
- **`adapters/plush-teddy` (`discovery_adapter_plush_teddy`):** External adapter for real 26.4 mod `plush_teddy` (`1.0.0-26.4-Fabric`) — directional 8-part 3D wool/terracotta teddy bear display, brown-wool item representation, creative tab adaptation, and server-side placement/break guards.
- **`adapters/nether-ores` (`discovery_adapter_nether_ores`):** External adapter for real 26.4 mod `nether_ores_reborn` (`1.2.1-26.4-Fabric`) — 16 full-cube Nether and End ore blocks/items mapped to matching vanilla ores with server-side placement/break guards.
