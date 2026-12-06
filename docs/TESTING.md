# Running alpha.2 checks

Use JDK 25 and Python 3.10+. Run `./gradlew build :smoke:prepareSmoke` and `python -m unittest discover -s tools -p "test_*.py"`. On Windows use `gradlew.bat`.

Run `python scripts/smoke.py --prepared --test-pack` on a desktop capable of running Minecraft 26.3. The host and two remote JVMs use disposable profiles and IPv4 loopback. The instrumented viewer has Fabric API and the probe but no DiscoveryCore, wire or fixture. The member has the fixture and its dependencies without DiscoveryCore. The probe checks the actual coil and contacts delivered to each renderer, normal lever use, denied and accepted relay requests, packet delivery, pack preferences, screenshots and item retention on reconnect.

On Windows x64 add `--vanilla-home PATH` pointing to a launcher installation containing the official 26.3 client, libraries and assets. This adds a third remote profile running Mojang's main class directly. It checks library and client JAR hashes against the installed manifest. The profile joins without Fabric or mods, receives a token, looks at the activated relay and remains in play for 340 loaded ticks. The harness asks that game window for an F2 capture. Offline usernames are scoped to the loopback test. Use `--java PATH --graphics vulkan` to select your game runtime and backend. Output includes report.json and the individual Minecraft screenshots.
