# Architecture

A DiscoveryCore installation has two trust boundaries. Minecraft owns the authoritative world and inventory on the logical server. A locally installed client owns the set of codecs and renderers it can execute. An adapter describes a safe message or representation spanning those boundaries.

| Component | Location and responsibility |
| --- | --- |
| Server, client and protocol | The `core` project packages common and client entrypoints in one Fabric JAR. Dedicated servers load only the common entrypoint. The client enumerates its local Loader environment. The server negotiates and removes state per connection. |
| Registry compatibility | The fixture implements Polymer's block and item APIs. Polymer handles the wire registry and packet representation. Core registers a small visual vocabulary in both peers before registry synchronization. There is no registry-wide replacement pass. |
| Network compatibility | Core owns three typed channels and a bounded handshake. The feature adapter owns the schema and delivery condition of its own pulse channel. The core does not intercept unrelated mods' channels. Third-party mods that require private configuration packets can reject a connection before negotiation. |
| Renderer | A shared indicator block has two block-state models. A shared token has an item model. Both are ordinary baked Minecraft models with locally installed textures. The same assets back the fixture. |
| Feature access | A Fabric adapter registers a feature ID, owner, dependency and channel requirements. Each mutation goes through the logical server. Rules describe a capability, independent of discovery, quests or operator classifications. |
| Adapter API and catalog | Independent JARs use the public API. Loader metadata, registered namespaces and operator overrides inform the catalog. Each registered feature has an explicit owner. |
| Test boundaries | `fixture` is a separate content mod with a Polymer dependency. `smoke` is development instrumentation, kept out of release JARs. |
| Dimension compatibility | Future server component. The current prototype supports the test in the Overworld. The catalog can identify dimension namespaces but does not enforce transitions. |

## Connection sequence

1. Both installations register core's shared visual types. Only a fixture installation registers its real content types and pulse codec.
2. Minecraft and Fabric establish configuration and synchronize registries. Polymer supplies the projection for the adapter's real objects. Missing unrelated mandatory entries can stop the connection here.
3. On entering play, the server waits for the client's DiscoveryCore channel registration and issues a versioned challenge. The server caches only matching capability requirements from the validated response.
4. The server sends block states and stacks through their mapping path. Neither a viewer's join nor a disconnect rewrites a chunk, item, recipe or shared registry.
5. A use request resolves the live server target. The relay verifies the actor, reach, world, interaction rights, negotiated feature and current channel. A successful action updates the real block. Tracking players receive its new visual state. The activating player receives the custom pulse.
6. Disconnect discards the profile. After installing an appropriate mod and its dependencies, the player reconnects and negotiates again.

The shared palette permits a small original model without requiring a server download. The first adapter deliberately has a narrow model vocabulary. Multiple different mod models need a larger versioned model scheme or a per-connection representation plan; reusing the same palette slot for distinct shapes would give the wrong view.

## Planned dimension admission

A future adapter will declare the dimension ID, owner, compatible version set, configuration codecs and safe destination. Check portal entry, command teleport, API travel, respawn and persisted login location before transmitting an incompatible world key. Save a per-player safe anchor in a supported dimension. Verify the destination exists, the chunk is ready and the spawn position is safe. Keep the original custom dimension, entities and inventory intact. Transfers involving passengers and forced cross-dimension moves require separate tests. Joining from a saved unsupported world needs a hook **before** initial join-world packets; a play-stage teleport can be too late.

## Engineering boundaries

Use Fabric events and Loader metadata first. Introduce a version-pinned Mixin or Access Widener only for a missing hook whose call site can be covered by a regression test. Scanning a namespace cannot identify all code that mutates a feature. A partly understood economic or storage packet must not be forwarded as a cosmetic update. Fixed projection geometry also needs the same interaction shape across clients.

[Wire protocol and catalog](docs/PROTOCOL.md) · [Adapter example](docs/ADAPTERS.md) · [Feasibility and upstream sources](docs/FEASIBILITY.md)
