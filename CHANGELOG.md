# Changelog

## 0.2.0-alpha.1 · 2026-12-09 (Minecraft 26.4 pre-release)

- Ported all modules, Loom (`1.19.7`), Fabric API (`0.169.3+26.4`), test harnesses, and resource pack compiler (`[104, 0]`) to Minecraft Java Edition **26.4** (using `CommandPermissionLevels.LEVEL_GAMEMASTERS` for 26.4 codec-serialized commands and SDL 3 window targeting in `scripts/vanilla_client.py`). Polymer is currently pinned to upstream RC `0.19.0+26.4-rc-1` pending a stable `+26.4` Polymer release.
- Added `RegistryAudit`, `/discoverycore audit`, and read-only `CONFIGURATION`-phase diagnostics that report exact unadapted synced registries and required Fabric Mod Protocols without disabling Fabric Registry Sync.
- Registered an optional Fabric Mod Protocol (`discoverycore`, empty client/server requirements) while keeping the `discovery_wire` v1 play handshake backward-compatible.
- Improved `ModCatalog` to inspect all Fabric-synced registries and classify bundled Fabric/Polymer/wire/adapter libraries accurately without counting libraries as content mods.
- Added bounded LRU `ProfileCache` (capacity 64) keyed by manifest revision and canonical matched mod IDs, and extended `DiscoveryCoreApi` with order-independent third-party adaptation helpers (`adaptBlock`, `adaptItem`, `adaptCreativeTab`, `registerModFeature`, `hasMatchedMod`).
- Added two standalone external adapter modules (`adapters/plush-teddy` and `adapters/nether-ores`) and verified both real 26.4 Fabric content mods on a dedicated 26.4 server with concurrent stock vanilla, viewer probe, and Polymer-free cooperating modded clients.

## 0.1.0-alpha.2

- Allow vanilla Minecraft 26.3 viewers. Preserve feature gating through the optional adapter protocol.
- Render the example relay with eight server-managed display elements and retain existing world and inventory IDs.
- Require Polymer on the server for vanilla projections.

## 0.1.0-alpha.1 · 2026-12-06

- Established the Minecraft 26.3 and Java 25 build, separate core and fixture artifacts, Gradle wrapper and GitHub Actions jobs.
- Added versioned, connection-scoped manifests with size limits, exact owner/dependency matching, live channel checks, timeout and disconnect cleanup.
- Added a server-side adapter API, catalog classification, optional category overrides and player profile inspection.
- Implemented a Polymer reference adapter for a real relay block, token and private play packet. The example shares its models through a core-owned palette.
- Began basic content support with a bounded, data-only static texture-pack compiler and an optional performance instrument for matched workloads.
- Added a real two-client graphical test, reproducible loadouts, and a comparison of the server's original objects against each client's representation. [Evidence](docs/RESULTS.md)
- Verified a fresh client process can install the fixture, rejoin with the same identity and inventory, and activate a previously unavailable feature.
- Loaded the packaged JARs in disposable Minecraft profiles. Verified optional pack delivery, refusal, active texture digests, continued gameplay and restoration of the bundled texture on disconnect.
