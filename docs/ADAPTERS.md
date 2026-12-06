# Writing a DiscoveryCore adapter

The `fixture` project is an independently packaged Fabric mod. It owns a pulse relay block, an inert token and a private play payload. A player can see the relay change from a dark to an amber lens. A player with the matching fixture and receiver can also activate it and see the confirmation on their action bar.

## Register a feature

In a common Fabric initializer, register a unique feature identifier, its owning mod ID, any additional client dependencies, and the channel a client must be ready to receive.

```java
DiscoveryCoreApi.registerFeature(
        Identifier.fromNamespaceAndPath("discovery_fixture", "activate_relay"),
        "discovery_fixture",
        Set.of("polymer-core"),
        PulsePayload.ID.id());
```

Register the S2C codec through Fabric's `PayloadTypeRegistry.clientboundPlay()`. Install the receiver in a `ClientModInitializer` named in the adapter's `client` entrypoint. Keep client classes out of common initialization. The fixture pulse contains one packed block position and one boolean.

## Keep representations separate from actions

The world's `discovery_fixture:pulse_relay` is a real block with a persisted `lit` property. The inventory contains real `discovery_fixture:relay_token` stacks. The block implements `PolymerBlock`, and the item implements `PolymerItem`. Polymer's packet and registry integration exposes the core palette to recipients. Both player profiles use the same first-party models for this fixture.

| Server content | Client representation | State passed to the client |
| --- | --- | --- |
| `discovery_fixture:pulse_relay` | `discoverycore:indicator` | Current `lit` value |
| `discovery_fixture:relay_token` | `discoverycore:token` | Polymer item representation with server-supplied display name |

The palette is compiled into DiscoveryCore and registered on both sides. The relay and indicator share full-cube geometry, hardness and luminance. Both models and the token sprite are authored for this repository. Another adapter can reuse the indicator for a binary machine state. A different mesh requires its own representation strategy. For more elaborate blockstate and model projection, consult the upstream implementation for this Minecraft version. [Polymer 0.18.8](https://github.com/Patbox/polymer/tree/0.18.8%2B26.3)

In the server handler, call `DiscoveryCoreApi.canUse(player, featureId)` for the acting player. Read the live world, confirm the target and reach, and enforce the normal game rules before changing any state. Send a private payload only to its authorized recipient. These checks belong at every entry point that can invoke the feature, including menus or custom C2S packets when an adapter uses them. Ordinary placement against the relay is possible with a held block. The relay's activation gesture needs an empty main hand.

## Try the fixture

1. Install the core, Fabric API and the fixture with its pinned Polymer runtime dependencies on a 26.3 Fabric server. Install DiscoveryCore and Fabric API on both clients. Add the fixture and matching Polymer runtime to one client. Use a separate profile for each.
2. Connect both players to the same world. In a disposable build area outside spawn protection, an operator can run `/setblock ~ ~ ~2 discovery_fixture:pulse_relay` and `/give @a discovery_fixture:relay_token`.
3. Use an empty main hand on the relay from the core-only client. The player receives the compatibility hint. Check that the state is still `lit=false`. Both players can inspect the token in their inventory.
4. Use an empty main hand on the relay from the player with the fixture. Both clients should see the new lens color. The acting client receives the private pulse message. Check the real state with `/execute if block ~ ~ ~2 discovery_fixture:pulse_relay[lit=true] run say Relay active` from the original placement position.

The fixed palette demonstrates a local, data-driven Minecraft model. It requires zero resource downloads. Arbitrary third-party renderers, custom data components and automatic conversion of existing mods are separate integration tasks. A mod-specific adapter should declare its supported Minecraft and mod versions, mapped states, required channels, server checks, asset provenance and the two-client tests that exercise it.
