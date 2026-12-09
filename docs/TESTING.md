# Running tests (Minecraft 26.4)

Use JDK 25 and Python 3.10+. Run `./gradlew build :smoke:prepareSmoke` and `python -m unittest discover -s tools -p "test_*.py"`. On Windows use `gradlew.bat`.

## Integrated multiplayer smoke test

Run `python scripts/smoke.py --prepared --test-pack` on a desktop capable of running Minecraft 26.4. The host and two remote JVMs use disposable profiles and IPv4 loopback. The instrumented viewer has Fabric API and the probe but no DiscoveryCore, wire or fixture. The member has the fixture and its dependencies without DiscoveryCore. The probe checks the actual coil and contacts delivered to each renderer, normal lever use, denied and accepted relay requests, packet delivery, pack preferences (`[104, 0]` format), screenshots and item retention on reconnect.

On Windows x64 add `--vanilla-home PATH` pointing to a launcher installation containing the official 26.4 client (`versions/26.4/26.4.json` and `26.4.jar`), libraries and assets. The launcher verifies SHA-1 digests against `26.4.json`, joins without Fabric or mods, receives a token, stays in play for 340 loaded ticks, and closes the `"Minecraft"`-titled SDL 3 window cleanly. On an interactive desktop with foreground focus it captures an F2 screenshot; on an unattended/unfocused desktop session where SDL 3 discards unfocused `WM_KEYDOWN`, the skip is explicitly logged without failing the gameplay check. Use `--java PATH --graphics vulkan` to select your game runtime and backend. Output includes `report.json` and individual screenshots.

## Dedicated-server and third-party adapter checks

Never upgrade an existing 26.3 server in place. Always test 26.4 dedicated servers in a separate disposable directory, separate port, and fresh or backed-up world:

1. Place `fabric-api-0.169.3+26.4.jar`, `polymer-bundled-0.19.0+26.4-rc-1.jar` (or newer stable `+26.4`), `discoverycore-0.2.0-alpha.1.jar`, and any desired adapter JARs (`discovery-fixture`, `discovery-adapter-plush-teddy`, `discovery-adapter-nether-ores`) alongside separately obtained third-party mod JARs into the disposable server's `mods/` directory.
2. Run `/discoverycore audit` and `/discoverycore catalog` from the server console to confirm zero unadapted synced registries before admitting unmodified vanilla 26.4 clients.
3. Verify unadapted control rejection separately from adapted vanilla admission, cooperating modded client handshake (`READY`), action gating (`DC_ADAPTER_DENIED` vs `DC_ADAPTER_ALLOWED`), ordinary vanilla interactions, and authoritative `.mca`/`.dat` persistence after `save-all flush` and `stop`.

## Build-only checks

GitHub Actions runs `./gradlew build --stacktrace` and the Python pack compiler unit tests on every push and pull request. Its manual `multiplayer` job runs `scripts/smoke.py --test-pack` under Xvfb and software OpenGL on Ubuntu 24.04. The optional benchmark JAR has its own dedicated-server measurement procedure in [docs/PERFORMANCE.md](PERFORMANCE.md).
