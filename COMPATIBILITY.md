# Compatibility matrix

> **Dependency status (2026-12-09):** Minecraft `26.4`, Fabric Loader `0.20.1`, Fabric API `0.169.3+26.4`, and Loom `1.19.7` are stable releases. Polymer is pinned to **`0.19.0+26.4-rc-1`** (the latest upstream release as of 2026-12-09, which logs one non-fatal missing-mixin-target warning for `ClientboundCommandsPacket$ArgumentNodeStub` on 26.4 stable). Full stable 26.4 release status awaits Polymer's stable `+26.4` artifact.

## Status categories

| Status | Feature and scope |
| --- | --- |
| Fully compatible | Reference `discovery_fixture` on 26.3 (alpha.2, stable Polymer `0.18.8+26.3`). On 26.4 (`0.2.0-alpha.1`, RC Polymer caveat above), reference relay + lever + pack `[104, 0]` + reconnect passed integrated smoke and dedicated server checks. |
| Partially compatible | Static texture overrides share vanilla materials. Adapted third-party mods (`plush_teddy`, `nether_ores_reborn`) admit unmodified vanilla 26.4 viewers, render vanilla projections/displays, guard mod actions per connection, and preserve authoritative world/player NBT, while cooperating modded clients currently also receive safe projected wire IDs rather than raw native block/item wire IDs (pending per-connection registry ID sync). |
| Requires adapter | Any third-party mod registering entries in Fabric-synced registries, custom packets, complex entities, custom UIs, or custom dimensions. Unadapted mods are intentionally rejected by Fabric Registry Sync in `CONFIGURATION` with explicit `RegistryAudit` diagnostics. |
| Not yet tested | Create, AE2, Botania, Ad Astra, The Aether, Origins, Twilight Forest on 26.4, plus 10–100 content-mod and 100-player scale workloads. |
| Unsupported by this architecture | Arbitrary remote Java rendering, executing remote mod code on clients, and cryptographic proof of client-side code execution. |

## Verified mod matrix

| Mod & version | MC / Loader | Adapter | Vanilla admission | Visuals (vanilla) | Gameplay access | Dimensions | Reconnect & save NBT | Category |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `discovery_fixture` `0.1.0-alpha.2` *(historical 26.3)* | 26.3 / 0.20.1 | Built-in (`fixture`) | Pass (integrated & dedicated) | Pass (8-part display + prismarine token) | Pass (denied viewer, allowed member) | Overworld | Pass (preserved) | Fully compatible |
| `discovery_fixture` `0.2.0-alpha.1` | 26.4 / 0.20.1 | Built-in (`fixture`) | Pass (integrated & dedicated; Polymer RC caveat) | Pass (8-part display + `[104, 0]` pack) | Pass (denied viewer, allowed member) | Overworld | Pass (preserved) | Partially compatible *(Polymer RC)* |
| `plush_teddy` `1.0.0-26.4-Fabric` | 26.4 / 0.20.1 | `discovery-adapter-plush-teddy` | Pass (dedicated; rejected without adapter in Control Trial A) | Pass (8-part directional 3D display + brown wool item) | Pass (denied viewer, allowed modded client; lever works) | Overworld | Pass (`plush_teddy:teddy_bear_normal` preserved in `.mca` and `.dat`) | Partially compatible *(projected wire IDs for modded client; Polymer RC)* |
| `nether_ores_reborn` `1.2.1-26.4-Fabric` | 26.4 / 0.20.1 | `discovery-adapter-nether-ores` | Pass (dedicated; rejected without adapter in Control Trial A) | Pass (16 Nether/End ore blocks & items mapped) | Pass (denied viewer, allowed modded client; lever works) | Overworld tested (Nether/End gen intact) | Pass (`diamond_ore`, `end_emerald_ore` preserved in `.mca` and `.dat`) | Partially compatible *(projected wire IDs for modded client; Polymer RC)* |
| `roleplay_and_fun_assets` `1.3.2` *(26.3 diagnosis)* | 26.3 / 0.20.1 | None | **Rejected** (`CONFIGURATION`, Fabric Registry Sync) | N/A | N/A | Overworld | N/A | Requires adapter |
| `create` `6.0.9-3` *(Create Fly, 26.3 diagnosis)* | 26.3 / 0.20.1 | None | **Rejected** (`CONFIGURATION`, Fabric Registry Sync) | N/A | N/A | Overworld | N/A | Requires adapter |
| `twilightforest` `4.8.4219` *(Re26, 26.3 diagnosis)* | 26.3 / 0.20.1 | None | **Rejected** (`CONFIGURATION`, Fabric Registry Sync) | N/A | N/A | `twilightforest:twilight_forest` | N/A | Requires adapter |

See [detailed test results](docs/RESULTS.md) for dates, exact commands, and evidence files.
