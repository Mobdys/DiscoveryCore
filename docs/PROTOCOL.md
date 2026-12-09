# DiscoveryCore protocol v1

DiscoveryCore negotiates on the Minecraft 26.4 **play** connection once the client can decode its initial world and registries (keeping wire revision 1 backward-compatible with alpha.2). Adapters supply vanilla representations for synced registries separately. A play handshake cannot repair a configuration-stage disconnect. Fabric's registry sync and Minecraft's packet codecs continue to run.

DiscoveryCore also registers an **optional** Fabric Mod Protocol (`mod:discoverycore`, empty `requireOnClient` and `requireOnServer` strings) via `fabric-mod-protocol-api-v1`. Because both requirements are empty, unmodified vanilla clients are never blocked in `CONFIGURATION`, while Fabric clients and server pings can observe DiscoveryCore's version cleanly. During `CONFIGURATION`, DiscoveryCore attaches a read-only observer (`ServerConfigurationConnectionEvents.CONFIGURE`) that logs exact unadapted synced registries and required client ModProtocols whenever a client lacking `fabric:registry/sync` is about to be rejected by Fabric Registry Sync.

## Wire format

Each row is a registered Fabric custom payload. Integers marked `VarInt` use Minecraft's variable-length signed integer encoding. Nonces are signed big-endian 64-bit values. Strings use Minecraft's VarInt byte length followed by UTF-8.

| Channel | Direction | Payload fields in wire order |
| --- | --- | --- |
| `discoverycore:hello` | Server to client | VarInt revision = 1, long nonce |
| `discoverycore:manifest` | Client to server | VarInt revision = 1, long nonce, VarInt entry count, repeated (mod ID string, version string) |
| `discoverycore:ready` | Server to client | VarInt revision = 1 |

The server waits for Fabric to advertise both client receivers, then sends a fresh challenge. The client sends one manifest. Its Fabric Loader manifest includes mods loaded on that client whose metadata does not declare a client-only environment. Thus the connected server learns the names and versions of common mods and libraries. The handshake sends no server mod catalog to players. Order of entries carries no meaning.

A manifest carries up to 1,024 distinct IDs and fits a 30 KiB frame. IDs match `[a-z][a-z0-9_-]{1,63}`. Versions contain 1–96 printable ASCII characters. Both peers apply size and syntax limits. Duplicate keys, negative counts, trailing bytes and unsupported revisions fail. The client checks its whole list before transmission and disconnects with an explicit reason if it cannot represent the list.

## Connection lifetime

The server indexes state by play network handler. It starts in `WAIT_CHANNELS`, issues one nonce, enters `WAIT_MANIFEST`, then enters `READY` after a matching reply. A second or out-of-order reply closes the connection. After 300 ticks a connection with no advertised support becomes VIEWER with no special access. A client that accepted the challenge but failed to answer is disconnected. The server polls pending connections only. Disconnect drops all negotiated state, including exact version matches. A reconnect renegotiates from the client's current installation.

The profile retains only the IDs of installed server requirements that matched exactly and resolves a bounded LRU `ProfileCache` (capacity 64) keyed by `(manifestVersion, sortedMatchedModIds)` so connections sharing identical capabilities reuse one immutable catalog snapshot. `/discoverycore profile` reports the caller's phase, profile fingerprint, and snapshot revision. Operators at permission level 2 (`CommandPermissionLevels.LEVEL_GAMEMASTERS`) can inspect mod classification with `/discoverycore catalog` and synced-registry readiness plus cache counters with `/discoverycore audit`.

## Implementing a feature adapter

An ordinary, locally installed Fabric mod may call the public API in its own common initializer. The following example assumes the adapter has registered a typed, clientbound `machine:panel` payload and a receiver on clients capable of opening the panel.

```java
Identifier panel = Identifier.fromNamespaceAndPath("machine", "open_panel");
DiscoveryCoreApi.registerFeature(
    panel, "machine", Set.of("machine_library"), Identifier.fromNamespaceAndPath("machine", "panel")
);
```

Before making any authoritative change, validate the current server player, target, position, reach, held stack, permissions and operation-specific invariants. Also call `DiscoveryCoreApi.canUse(player, panel)` on the logical server thread. Enforcement must cover every entry point that can mutate that feature, including requests for an already-open menu. Each rule checks the owner and all adapter-declared dependencies against their loaded server versions and checks the player's **current** ability to receive the registered channel. Missing server dependencies disable that rule. Loader resolves normal mod dependencies during startup. Adapters declare any additional client dependencies explicitly.

A peer can report arbitrary mod metadata and advertise a channel. The nonce binds the response to a live session. It does not attest to the code running on a player's computer. Only server-side validation of game state can authorize the actual operation.

Generic Minecraft actions continue through the usual handlers. This API wraps the custom operations that an adapter integrates. It neither hooks nor decodes third-party packets generically. Use the owning mod's typed API or supply a semantic translation in the adapter. For example, the server sends the fixture's custom effect only to a capable player.

## Classification

For third-party content mods that have no custom S2C packet channel, register a version-gated feature with `DiscoveryCoreApi.registerModFeature(featureId, ownerModId, requiredModIds)`, or query matched versions directly with `DiscoveryCoreApi.hasMatchedMod(player, modId)`.

At server startup the catalog inspects all Fabric-synced built-in registries (`RegistryAttribute.SYNCED`) alongside Loader environment declarations, nested library containers (`fabric-api`, `polymer-bundled`, `polymer-core`, `fabricloader`), `modmenu` library badges, and active dimension namespaces. Libraries, optimization mods, and adapters marked `discoverycore:category = LIBRARY` receive no automatic gameplay features and are never counted as content mods. Valid values are `CONTENT`, `GAMEPLAY`, `DIMENSION`, `OPTIMIZATION`, `LIBRARY`, `CLIENT_ONLY`, `SERVER_ONLY`, `MIXED` and `UNKNOWN`. Classification is descriptive and grants no feature access.

Fabric documents typed payload registration, game-thread dispatch and channel capability queries. [Fabric networking](https://docs.fabricmc.net/develop/networking) · [ServerPlayNetworking source](https://github.com/FabricMC/fabric-api/blob/26.4/fabric-networking-api-v1/src/main/java/net/fabricmc/fabric/api/networking/v1/ServerPlayNetworking.java)
