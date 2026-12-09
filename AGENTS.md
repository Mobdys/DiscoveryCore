# DiscoveryCore development context

Target Minecraft Java Edition **26.4** (stable), Java 25, Fabric Loader 0.20.1, Fabric API 0.169.3+26.4, Loom 1.19.7 and Gradle 9.8.2. Core, fixture and external adapters currently pin Polymer **0.19.0+26.4-rc-1** because upstream Polymer has not published a stable `+26.4` artifact as of 2026-12-09 (do not declare stable 26.4 readiness until a stable Polymer `+26.4` release is verified). Use official unobfuscated class names on this game line.

## Invariants

- Preserve the authoritative server world, item counts and registered objects. Compute visual representations at the connection boundary.
- Keep viewing independent of active gameplay access. Preserve ordinary vanilla actions. Mod installation and compatible dependencies are sufficient for a declared feature. Keep discovery and quests optional.
- Treat the client's manifest and channels as capability claims. Validate target, reach, world, inventory and every authoritative operation on the server.
- Keep mod-specific behavior in external adapters (`adapters/*`). Unknown semantic packets require a typed adapter or a clear incompatibility. Retain Fabric registry synchronization; audit unadapted synced registries and ModProtocol requirements clearly rather than bypassing checks.
- Distribute original or appropriately licensed visual data. Do not fetch or execute remote mods or Java code. Document bounds on every transfer format.
- Keep client-only classes behind client entrypoints and isolate server/Polymer hooks from adapter entrypoints loaded on Polymer-free cooperating clients. Keep benchmarks and test probes out of production artifacts.
- Record exactly which release, player loadout and action each compatibility claim covers. Separate successful builds, unit tests, integrated tests, dedicated-server tests, rendering and stress tests.

## Current work

`0.2.0-alpha.1` targets Minecraft 26.4 on the host with optional `discovery_wire` negotiation on cooperating clients, optional Fabric Mod Protocol advertisement (`requireOnClient=""`, `requireOnServer=""`), `RegistryAudit` (`CONFIGURATION`-phase diagnostics + `/discoverycore audit`), a bounded LRU `ProfileCache`, and the shared `DiscoveryCoreApi` adaptation helpers (`adaptBlock`, `adaptItem`, `adaptCreativeTab`, `registerModFeature`, `hasMatchedMod`). Standalone external adapters in `adapters/plush-teddy` and `adapters/nether-ores` validate two real 26.4 Fabric content mods. Historical 26.3 alpha.1/alpha.2 evidence remains under `docs/evidence/26.3/`. See [results](docs/RESULTS.md).
