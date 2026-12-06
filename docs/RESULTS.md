# Minecraft 26.3 release test

On 2026-12-05 two remote Minecraft Java Edition 26.3 clients played in one Overworld on a loopback Fabric server. One had the fixture and one had only the shared runtime. The player with the smaller installation then exited, added the fixture and rejoined in a fresh process. The same player could now operate the existing relay. [Recorded game events and process exit codes](evidence/26.3/smoke-report.json)

| Check | Observed result |
| --- | --- |
| Independent connections | An integrated server and its host player ran in one JVM. Each remote player ran in a separate JVM. The host observed all three players in the Overworld simultaneously. The viewer matched zero entries required by the fixture, the member matched two. |
| Initial presentation | Each remote client resolved the unlit block as `discoverycore:indicator` and the inventory item as `discoverycore:token`. The client renderer selected the expected block and item sprites. |
| Ordinary interaction | The viewer switched a vanilla lever on. The server recorded its powered state. |
| Fixture interaction | The server denied the viewer's relay click. The member toggled the same relay on, received its private pulse packet and saw the activation message. Both clients saw the lit state. |
| Frame capture | Both 800 × 480 framebuffer captures show the amber relay and the token. The viewer's frame includes the fixture requirement message. The member's frame includes the activation message. |
| Changing loadouts | The viewer disconnected, the old JVM exited, and a new JVM loaded the fixture and Polymer. After terrain loading completed, the server confirmed the same player UUID and exactly one original token. The returning player turned the relay off and received the private pulse. |
| Saved data | After clean shutdown, decoding the saved Overworld chunk at (0, 0) yielded `discovery_fixture:pulse_relay` at (0, 81, 0). Both remote players' saved inventories contained one `discovery_fixture:relay_token` in hotbar slot 8. |
| Shutdown | All four game processes, including the replacement client, exited with code 0. |

## Test environment

The game used Fabric Loader 0.20.1, Fabric API 0.169.0+26.3 and DiscoveryCore 0.1.0-alpha.1. The host, member and returning viewer loaded Discovery Fixture and Polymer Core 0.18.8+26.3. The original viewer had neither. All processes loaded the test probe described in the [test procedure](TESTING.md).

The build used Gradle 9.8.2, Loom 1.19.4 and Temurin JDK 25.0.5.1. The recorded game run used the Minecraft launcher's Microsoft OpenJDK 25.0.1 on Windows with Vulkan and a GeForce RTX 3060 Ti. Some earlier graphical runs exited during native startup or shutdown. The recorded run completed every gameplay check and exited cleanly on this configuration.

```powershell
.\gradlew.bat build :smoke:prepareSmoke
python -m unittest discover -s tools -p "test_*.py"
python scripts/smoke.py --prepared --java "<path-to-Minecraft-Java-25>/bin/java.exe" --graphics vulkan --timeout 120
```

Nine Java tests passed. They cover manifest decoding and bounds, duplicate and malformed entries, independent connection state, version and nonce mismatches, and revocation after an out-of-order message. Six texture compiler tests passed. Windows skipped one test because the account could not create a symbolic link. The sample manifest produced a 12,292-byte resource pack for format 97.1. Live pack delivery is a separate test.

## Coverage

This run covers the reference adapter and its registered action in an integrated server. Dedicated-server multiplayer, reverse loadout changes after removing a mod, recipe and dimension access, third-party gameplay mods and the 100-mod/100-player workload remain open. The timing fields in the JSON include scenario synchronization and world setup. Use the [matched workload procedure](PERFORMANCE.md) to measure performance independently. [Compatibility matrix](../COMPATIBILITY.md)
