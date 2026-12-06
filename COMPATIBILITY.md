# Compatibility for Minecraft Java Edition 26.3

The unit of support is a versioned feature and a pair of client loadouts. The reference system runs Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, DiscoveryCore 0.1.0-alpha.1 and, for the fixture, Polymer 0.18.8+26.3. The viewer has Fabric API and DiscoveryCore. The participating player also has the fixture and Polymer. Both test clients load the same instrumentation mod, which registers no content or network receivers.

| Capability | Status | Scope |
| --- | --- | --- |
| Fixture relay and token in the Overworld | Fully compatible / Tam uyumlu | Both clients resolve the expected block and item textures and receive the same lit state. The server retains its fixture block and inventory IDs. |
| Fixture relay activation and pulse | Fully compatible / Tam uyumlu | The viewer can operate a vanilla lever. The server denies that player's relay click. A capable player can toggle the relay and receive the typed pulse. |
| Reconnect after installing the fixture | Fully compatible / Tam uyumlu | A fresh client process rejoins as the same player, retains one real token, switches the relay off and receives the private pulse. |
| One optional palette texture pack | Fully compatible / Tam uyumlu | On loopback one viewer accepted the standard offer, loaded the sample and restored the bundled texture after disconnect. The other player declined and kept using the relay. |
| Model and texture representation | Partially compatible / Kısmen uyumlu | The shared palette supports the two-state block and token. The optional compiler emits licensed static textures in three fixed slots. Further model shapes, custom rendering and animation require additional mappings. |
| Automatic classification | Partially compatible / Kısmen uyumlu | Loader metadata and block, item, entity and dimension namespaces provide hints. An administrator can override the catalog. A category confers no feature access. |
| Unadapted private channels, custom menus, procedural models | Requires adapter / Adaptör gerektiriyor | The target implementation must describe the wire representation, render data and authoritative operations. A known channel name on its own is insufficient. |
| Create, Twilight Forest, Ad Astra, Botania, Applied Energistics 2, Origins and The Aether | Not yet tested / Henüz test edilmedi | No compatibility claim for these mods. A suitable 26.3 Fabric build and its dependencies are prerequisites for any future test. |
| Dimension access and recovery, recipe enforcement, dedicated-server multiplayer, 100 mods and 100 players | Not yet tested / Henüz test edilmedi | The current adapter covers the Overworld. Admission to a missing mod's dimension and crafting decisions require additional implementation. Scale is a measurement target. |
| Arbitrary remote Java renderers, exact attestation of a remote mod installation | Unsupported by this architecture / Mevcut mimariyle desteklenemiyor | Clients execute locally installed code. A server observes protocol capabilities and authoritative game actions. |

## Evidence and reproduction

The real game experiment uses two independent TCP clients and an integrated Fabric server hosted by a third JVM. The viewer resolves `discoverycore:indicator` and `discoverycore:token`. The server observes `discovery_fixture:pulse_relay` and `discovery_fixture:relay_token` at the same time. See the recorded run for scenario assertions and process exit codes. [Recorded results](docs/RESULTS.md) · [Reproduction](docs/TESTING.md)

The viewer and member both use the shared palette in this adapter, including identical collision geometry and original artwork. Installing the fixture enables the registered operation. It need not introduce a different visual representation.
