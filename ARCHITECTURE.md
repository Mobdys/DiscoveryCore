# Architecture

The host runs DiscoveryCore on the logical server in both dedicated and integrated environments. Common initialization preserves authoritative IDs, including legacy palette entries. Polymer supplies a vanilla representation to each connection. The core has no client entrypoint.

The optional wire library is bundled by both core and fixture using Fabric's nested-JAR mechanism. It registers typed codecs. A client running a cooperating content adapter can advertise receivers, complete the challenge and present compatible versions. A stock client skips this exchange. A connection with no receivers becomes a viewer after 300 ticks. Malformed replies and stalled challenges fail closed. Every guarded operation is checked on the server.

The reference fixture maps the real relay to a collision block and a tracked group of eight vanilla display entities. The virtual model exists only at the network boundary. The full token stack stays on the server. Ports for custom dimensions, recipes, entities and procedural machinery need feature-specific adaptation and testing. [Adapter implementation](docs/ADAPTERS.md) · [Wire protocol](docs/PROTOCOL.md)
