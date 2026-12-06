# Minecraft 26.3 test results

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
