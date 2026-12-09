# Test results

## Minecraft 26.4 port and real third-party mod adapters · December 9, 2026

> **Dependency status:** Tested on stable Minecraft `26.4` (protocol `778`, world version `5136`, resource pack `[104, 0]`), Temurin JDK `25.0.5`, Gradle `9.8.2`, Loom `1.19.7`, Fabric Loader `0.20.1`, and Fabric API `0.169.3+26.4`. Polymer was pinned to **`0.19.0+26.4-rc-1`** (latest upstream release as of December 9, 2026; not yet a stable `+26.4` artifact). On 26.4 stable, Polymer `0.19.0+26.4-rc-1` logs a non-fatal missing-mixin-target warning for `ClientboundCommandsPacket$ArgumentNodeStub` due to 26.4's codec-based command packet refactor.

### 1. Build, unit tests, and integrated 26.4 smoke regression

- `.\gradlew.bat build :smoke:prepareSmoke` succeeded across all 7 modules (`wire`, `core`, `fixture`, `smoke`, `benchmark`, `adapter-plush-teddy`, `adapter-nether-ores`). Fifteen JUnit 5 tests passed (manifest codecs, handshake state machine, bounded LRU `ProfileCache`, and `RegistryAudit`). All 7 Python texture-pack compiler tests passed with pack format `[104, 0]`.
- `python scripts/smoke.py --prepared --test-pack --vanilla-home ... --graphics vulkan --timeout 180` completed all gameplay checks across all five real Minecraft 26.4 processes (`host`, `viewer`, `member`, unmodified `vanilla`, and `upgraded` reconnect), with every process exiting cleanly (`0`). [Integrated 26.4 report](evidence/26.4/integrated-smoke-26.4.json)
  - Note: Minecraft 26.4 replaced GLFW with SDL 3, which drops unfocused `WM_KEYDOWN` events. Because the automated Windows test session had no active desktop foreground (`GetForegroundWindow() == 0`), the stock vanilla F2 key capture was cleanly recorded as skipped (`DC_SMOKE_VANILLA_F2_SKIPPED`) while vanilla join, terrain load, token delivery, and 340 loaded ticks in play all passed; `viewer-relay.png` and `member-relay.png` framebuffer captures succeeded.

### 2. Separate dedicated 26.4 Fabric server verification

- Booted a fresh disposable dedicated 26.4 Fabric server on loopback (`127.0.0.1:25585`) with the packaged `discoverycore-0.2.0-alpha.1.jar`, `discovery-fixture-0.2.0-alpha.1.jar`, `fabric-api-0.169.3+26.4.jar`, and `polymer-bundled-0.19.0+26.4-rc-1.jar`.
- An unmodified Mojang 26.4 client joined play cleanly, received `discovery_fixture:relay_token`, stayed connected past 300 ticks (`VIEWER` profile confirmed), and exited with code `0`. After clean server shutdown (`0`), decoding saved world `.mca` and player `.dat` files confirmed `discovery_fixture:pulse_relay` and `discovery_fixture:relay_token` were preserved intact. [Dedicated 26.4 report](evidence/26.4/dedicated-server-26.4.json)

### 3. Real 26.4 third-party mod adapters (`plush_teddy` & `nether_ores_reborn`)

Tested on a separate disposable dedicated 26.4 Fabric server (`127.0.0.1:25586`) with two real, MIT-licensed 26.4 Fabric content mods: **`plush_teddy`** (`1.0.0-26.4-Fabric`, 1 directional block, 1 item, 1 creative tab) and **`nether_ores_reborn`** (`1.2.1-26.4-Fabric`, 16 Nether/End ore blocks and items). [Real-mod 26.4 report](evidence/26.4/real-mods-adapters-26.4.json)

| Trial | Configuration | Observed result |
| --- | --- | --- |
| Control Trial A | Both real mods **without** adapters | `RegistryAudit` reported 32 unadapted entries in `nether_ores_reborn` and 2 in `plush_teddy`. Unmodified vanilla 26.4 was cleanly rejected in `CONFIGURATION` by Fabric Registry Sync alongside DiscoveryCore's configuration audit log. |
| Adapted Trial B | Both real mods **with** standalone `discovery-adapter-plush-teddy` and `discovery-adapter-nether-ores` | `ModCatalog` classified 60 mods as `{LIBRARY=58, CONTENT=2}` (zero libraries miscounted as content). `RegistryAudit` reported `vanilla admission ready (3 adapted namespaces, 0 unadapted synced namespaces)`. |
| Concurrent clients (Trial B) | Stock vanilla 26.4 (`DCVanillaReal`), Fabric viewer probe (`DCViewerReal`, no mods/Polymer/core), cooperating modded Fabric client (`DCModdedReal`, both real mods + both adapters, **no DiscoveryCore/Polymer**) | All three clients joined concurrently and exited with code `0` (`server` also exited `0`). Both viewers shared cached `v1:viewer` (`rev=1`), while `DCModdedReal` completed handshake (`READY profile=v1:nether_ores_reborn,plush_teddy rev=2`, cache `2/64`, `hits=4, misses=2`). |
| Visuals & actions (Trial B) | `plush_teddy:teddy_bear_normal`, `nether_ores_reborn:diamond_ore`, `nether_ores_reborn:end_emerald_ore`, vanilla `minecraft:lever` | Viewer received 8-part 3D brown-wool/terracotta/oak teddy display + `deepslate_diamond_ore` + `emerald_ore` + adapted items, flipped the ordinary vanilla lever (`powered=true`), and was safely denied placing both modded items (`DC_ADAPTER_DENIED`, target positions stayed `minecraft:air`). `DCModdedReal` was allowed (`DC_ADAPTER_ALLOWED`) and placed authoritative `plush_teddy:teddy_bear_normal` and `nether_ores_reborn:end_emerald_ore`. |
| Saved data (Trial B) | Clean `save-all flush` + `stop` | Decoded `.mca` chunks and `.dat` player files preserved original `plush_teddy:teddy_bear_normal`, `nether_ores_reborn:diamond_ore`, and `nether_ores_reborn:end_emerald_ore`. |

**Wire representation caveat:** Because `RegistrySyncUtils.setServerEntry` omits adapted entries globally from Fabric Registry Sync, Polymer currently serves projected wire IDs to both vanilla viewers and cooperating modded clients (avoiding numeric ID desync while granting gameplay authority only to handshake-verified modded clients). Sending raw native wire IDs exclusively to modded clients requires per-connection registry ID synchronization.

## Historical Minecraft 26.3 dedicated-server diagnosis · December 9, 2026

Reproduced the local 26.3 dedicated-server baseline (`discoverycore 0.1.0-alpha.2`, `discovery_fixture 0.1.0-alpha.2`, `polymer-bundled 0.18.8+26.3`, `fabric-api 0.169.0+26.3`) against an unmodified Mojang 26.3 client in a disposable loopback directory across five profiles. [26.3 dedicated diagnosis](evidence/26.3/dedicated-server-diagnosis.json)

- **Base profile (`discoverycore` + `discovery_fixture`):** Unmodified vanilla 26.3 joined dedicated play cleanly.
- **Individual and combined third-party profiles (`roleplay_and_fun_assets 1.3.2`, `create 6.0.9-3`, `twilightforest 4.8.4219`):** Each profile rejected vanilla 26.3 in `CONFIGURATION` via `fabric-registry-sync-v0` (`RegistrySyncManager#configureClient`). CSV dumps recorded 55 unadapted entries across 5 synced registries + 1 network class for `roleplay_and_fun_assets`, >1,850 entries across 30 registries (including 13 custom `create:*` registries) + 132 network classes for `create`, and >1,880 entries across 41 registries + custom dimension `twilightforest:twilight_forest` + 56 network classes for `twilightforest`. No vanilla compatibility is claimed for these unadapted 26.3 mods.

---

# Historical Minecraft 26.3 test results

## Alpha.2 server-side installation, December 6, 2026

A stock Minecraft Java Edition 26.3 client joined the loopback Overworld hosted by an integrated Fabric server. Its profile had no Fabric Loader, mods or server resource pack. It remained in play for 340 loaded server ticks alongside the host and a fixture user. Its F2 screenshot shows the activated relay with copper layers, a glowing coil and two gold contacts. The server keeps the real fixture block and sends a collision shape plus eight block displays. [Game run report](evidence/26.3/server-only-alpha2.json)

Two instrumented remote clients also shared the world without installing DiscoveryCore. The viewer operated an ordinary lever and received a denial when using the relay. The fixture user activated it and received the private pulse. Both saw the state change. One accepted the optional pack and the other declined. The original viewer rejoined with the fixture, retained the original token and switched the same relay off. All five game processes exited successfully.

The separate dedicated-server launch reached Minecraft's EULA prompt. The multiplayer gameplay observations above used the integrated server. These tests cover the example adapter and do not establish compatibility with unrelated content mods or capacity at 100 concurrent players.

## Historical alpha.1 release test

On December 5 and 6, 2026, two remote Minecraft Java Edition 26.3 clients played in one Overworld on a loopback Fabric server. One had the fixture and one had only the shared runtime. The player with the smaller installation then exited, added the fixture and rejoined in a fresh process. The same player could now operate the existing relay. The December 6 run used the release JARs in each profile's `mods` directory and added the optional pack experiment. [Installed JARs and pack transfer](evidence/26.3/installed-jar-pack-report.json) · [Earlier run with bundled textures](evidence/26.3/smoke-report.json)

| Check | Observed result |
| --- | --- |
| Independent connections | An integrated server and its host player ran in one JVM. Each remote player ran in a separate JVM. The host observed all three players in the Overworld simultaneously. The viewer matched zero entries required by the fixture, the member matched two. |
| Initial presentation | Each remote client resolved the unlit block as `discoverycore:indicator` and the inventory item as `discoverycore:token`. The client renderer selected the expected block and item sprites. |
| Optional texture pack | The viewer accepted the 12,292-byte sample, the member declined, and the local HTTP server recorded exactly one download. The server received both terminal responses. Each client resolved the expected lit texture with its own SHA-256. After the viewer disconnected, its bundled texture became active again. |
| Ordinary interaction | The viewer switched a vanilla lever on. The server recorded its powered state. |
| Fixture interaction | The server denied the viewer's relay click. The member toggled the same relay on, received its private pulse packet and saw the activation message. Both clients saw the lit state. |
| Frame capture | Both 800 × 480 framebuffer captures show the amber relay and the token. The viewer's frame includes the fixture requirement message. The member's frame includes the activation message. |
| Changing loadouts | The viewer disconnected, the old JVM exited, and a new JVM loaded the fixture and Polymer. After terrain loading completed, the server confirmed the same player UUID and exactly one original token. The returning player turned the relay off and received the private pulse. |
| Saved data | After clean shutdown, decoding the saved Overworld chunk at (0, 0) yielded `discovery_fixture:pulse_relay` at (0, 81, 0). Both remote players' saved inventories contained one `discovery_fixture:relay_token` in hotbar slot 8. |
| Shutdown | All four game processes, including the replacement client, exited with code 0. |

## Test environment

The game used Fabric Loader 0.20.1, Fabric API 0.169.0+26.3 and DiscoveryCore 0.1.0-alpha.1. The host, member and returning viewer loaded Discovery Fixture and Polymer Core 0.18.8+26.3. The original viewer had neither. All processes loaded the test probe described in the [test procedure](TESTING.md).

The build used Gradle 9.8.2, Loom 1.19.4 and Temurin JDK 25.0.5.1. The recorded game runs used the Minecraft launcher's Microsoft OpenJDK 25.0.1 on Windows with Vulkan and a GeForce RTX 3060 Ti. An earlier pack trial completed gameplay but the viewer exited abnormally inside the graphics driver while recompiling pipelines during shutdown. The harness now waits for the resource reload to finish before closing that client. The December 6 release run completed every gameplay check and all four processes exited cleanly.

```powershell
.\gradlew.bat build :smoke:prepareSmoke
python -m unittest discover -s tools -p "test_*.py"
python scripts/smoke.py --prepared --java "<path-to-Minecraft-Java-25>/bin/java.exe" --graphics vulkan --timeout 100 --test-pack
```

Nine Java tests passed. They cover manifest decoding and bounds, duplicate and malformed entries, independent connection state, version and nonce mismatches, and revocation after an out-of-order message. All seven texture compiler tests passed, including one that exercises a Windows directory junction leaving the allowed asset root. The 26.3 pack format is 97.1. The clean local Git checkout built successfully using the Gradle wrapper and previously downloaded dependencies. The distributed core and fixture JARs have the same SHA-256 digests as the files loaded by the December 6 game processes.

## Coverage

This run covers the reference adapter and its registered action in an integrated server. Dedicated-server multiplayer, reverse loadout changes after removing a mod, recipe and dimension access, third-party gameplay mods and the 100-mod/100-player workload remain open. The timing fields in the JSON include scenario synchronization and world setup. Use the [matched workload procedure](PERFORMANCE.md) to measure performance independently. [Compatibility matrix](../COMPATIBILITY.md)
