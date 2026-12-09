# DiscoveryCore

**Same server. Same world. Different mods.** DiscoveryCore is a Fabric compatibility prototype targeting Minecraft Java Edition **26.4** (historical `v0.1.0-alpha.2` targets **26.3**). A server keeps its real blocks and items. A player with a smaller installation sees content for which an adapter defines a representation. The server decides whether that player may operate each adapted feature.

[**Türkçe**](README.tr.md) · [Compatibility](COMPATIBILITY.md) · [Real-client test results](docs/RESULTS.md) · [Architecture](ARCHITECTURE.md) · [Roadmap](ROADMAP.md)

## Installation for 0.2.0-alpha.1 (Minecraft 26.4 pre-release)

> **Upstream RC notice:** Minecraft `26.4`, Fabric Loader `0.20.1`, Fabric API `0.169.3+26.4`, and Loom `1.19.7` are stable releases. As of `2026-12-09`, Polymer's latest upstream release is **`0.19.0+26.4-rc-1`** (pre-release/RC). Do not treat `0.2.0-alpha.1` as a stable 26.4 release until a stable Polymer `+26.4` artifact is published and verified. For the published 26.3 release, see tag `v0.1.0-alpha.2`.

Install DiscoveryCore on the Minecraft 26.4 Fabric server. Players can join using the official, unmodified 26.4 game whenever every modded synced registry on the server is adapted.

| Role | Installation |
| --- | --- |
| Server | Java 25, Fabric Loader 0.20.1, Fabric API 0.169.3+26.4, Polymer 0.19.0+26.4-rc-1 (or newer stable `+26.4`) and DiscoveryCore `0.2.0-alpha.1` |
| Server offering the relay example | Add `discovery-fixture-0.2.0-alpha.1.jar` |
| Server adapting real 26.4 mods | Add standalone adapter JARs (`discovery-adapter-plush-teddy`, `discovery-adapter-nether-ores`) alongside the separately installed target mods |
| Player viewing adapted content | Unmodified Minecraft Java Edition 26.4 |
| Player operating adapted content | Fabric Loader, Fabric API, the target mod, and its adapter (which bundles `discovery_wire` — neither DiscoveryCore nor Polymer is required on cooperating clients for the external adapters; `discovery_fixture` clients still require Polymer) |

Use the full official Polymer distribution on the server. The first-party `discovery_wire` library is nested in release JARs. Back up existing worlds before upgrading and test 26.4 in a separate server directory/port rather than upgrading a 26.3 server in place.

Operators can inspect compatibility status with `/discoverycore audit` and `/discoverycore catalog`, place the example relay with `/setblock ~ ~ ~2 discovery_fixture:pulse_relay`, and give a token with `/give @s discovery_fixture:relay_token`.

## Build and verify

```sh
./gradlew build :smoke:prepareSmoke
python -m unittest discover -s tools -p "test_*.py"
python scripts/smoke.py --prepared --test-pack
```

Use `gradlew.bat` on Windows with JDK 25 (`JAVA_HOME`). Gradle `9.8.2` and Loom `1.19.7` are pinned. Runtime artifacts are written to `core/build/libs`, `fixture/build/libs`, `adapters/plush-teddy/build/libs`, and `adapters/nether-ores/build/libs`. The smoke harness launches real Minecraft 26.4 clients over IPv4 loopback and requires graphics support. [Test procedure](docs/TESTING.md)

## What is supported

- **Core engine (`core` + `wire`):** Nonce-bound play-phase capability negotiation (`discoverycore:hello` / `manifest` / `ready`), optional Fabric Mod Protocol advertisement, bounded LRU connection profile cache (`ProfileCache`), `RegistryAudit` (`CONFIGURATION`-phase diagnostics + `/discoverycore audit`, preserving Fabric Registry Sync), accurate `ModCatalog` classification, and the shared `DiscoveryCoreApi` adaptation helpers (`adaptBlock`, `adaptItem`, `adaptCreativeTab`, `registerFeature`, `registerModFeature`, `hasMatchedMod`).
- **Reference fixture (`fixture`):** Two-state relay rendered as eight vanilla block displays, prismarine token, private pulse channel, and optional bounded `[104, 0]` texture-pack compiler.
- **Standalone external 26.4 adapters (`adapters/*`):** Verified on a dedicated 26.4 server against two real MIT-licensed 26.4 Fabric content mods — `plush_teddy` (`1.0.0-26.4-Fabric`, 8-part directional 3D display + creative tab + item) and `nether_ores_reborn` (`1.2.1-26.4-Fabric`, 16 Nether/End ore blocks and items) — including Control Trial A (unadapted rejection), Trial B (concurrent unmodified vanilla 26.4 + viewer probe + Polymer-free modded client), action gating, and saved `.mca`/`.dat` NBT preservation.

Original code and artwork are licensed under Apache-2.0. DiscoveryCore is an independent community project. [License](LICENSE) · [Third-party notices](THIRD_PARTY_NOTICES.md) · [Contributing](CONTRIBUTING.md)
