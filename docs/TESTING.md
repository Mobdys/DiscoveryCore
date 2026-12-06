# Testing DiscoveryCore

## Unit checks and packaging

Use Java 25 and run `./gradlew build` (Windows `gradlew.bat build`) from the repository root. This builds the Fabric artifacts and runs the ordinary test tasks. The smoke probe is development instrumentation and should stay out of player installations.

## Two-client networking and presentation

With a desktop graphics context supported by Minecraft 26.3 and Python 3.9+ available, run the following from the repository root.

```sh
python scripts/smoke.py
```

On a Linux build host with software OpenGL, use `xvfb-run -a python3 scripts/smoke.py` with Xvfb, Mesa and the usual Minecraft native libraries installed. The Gradle preparation step downloads the version-pinned Minecraft client libraries and assets. Allow space for these files and enough memory to run three game processes (each has a 2 GiB Java heap limit) plus Gradle. Use `--graphics vulkan` or `--graphics opengl` to select a rendering backend explicitly. Use `--java PATH` to select an installed Minecraft-compatible Java 25 executable.

The command creates a new flat test world in an isolated game directory. A third Minecraft process hosts the integrated server and binds a development listener directly to IPv4 loopback. Two independent Fabric clients use TCP to connect to that listener. Offline development usernames apply only to this listener. The harness uses fresh game options and worlds in its own directories.

| Process | Loadout | Test role |
| --- | --- | --- |
| DCHost | Core, fixture and the fixture's dependencies | Owns the world, places an initially unlit relay and gives each remote player one token |
| DCViewer | Core and its dependencies | Receives projected content, uses a vanilla lever and attempts to activate the relay |
| DCMember | Core, fixture and the fixture's dependencies | Activates the relay and receives the fixture-specific pulse |

The harness copies the built core and fixture JARs into each fresh profile's `mods` directory according to this table. The probe checks their origin through Fabric Loader. Loom supplies the game and dependencies. All processes also load the observation mod. It records lifecycle events and, in the optional pack scenario, observes vanilla resource-pack acknowledgements. It invokes the vanilla sequenced block-interaction path on each remote client. Small files in the run directory order the test steps. World and inventory synchronization, interactions, handshake and payload delivery use Minecraft networking.

The harness waits for both server-side profiles and both players in the same world before interacting. It checks block and item identifiers, verifies that the client renderer resolves both baked models and particle sprites, and captures the final game frame from each remote client. It verifies a normal lever interaction, denial of the viewer's relay click, success of the member's click, the member's received pulse, and agreement about the lit block state on both clients. The final server assertions inspect the original fixture block and the two authoritative one-token stacks. A pass requires every observation and both PNG files. The screenshots are available for visual inspection. No pixel comparison with a reference image is performed.

Each invocation prints its evidence directory, normally under `smoke/build/runs/session-*`. It contains a JSON report, separate process logs, local worlds and screenshots. `--output DIRECTORY` selects a different parent. `--timeout SECONDS` changes the wait per stage. To separate dependency resolution from the live run, use `./gradlew :smoke:prepareSmoke`, then `python scripts/smoke.py --prepared` on the same machine.

A failed preparation or a missing display returns an error. A previous run cannot satisfy the checks for a fresh run. The script shuts down only its own processes. Keep evidence from failures alongside the successful report when diagnosing regressions.

## Optional pack acceptance and refusal

Run `python scripts/smoke.py --test-pack` to add a real resource-pack transfer to the same scenario. The harness builds the example ZIP, serves that single file on IPv4 loopback, and sends a vanilla optional pack offer. Only the disposable viewer profile has its test server's pack preference enabled. The member's profile declines. The harness checks the server's responses, the number of completed HTTP downloads and the SHA-256 of the lit texture returned by each client's active resource manager. The source PNG and the compiler-normalized PNG have identical artwork and distinct file digests. The relay and access checks run with those preferences in effect. On disconnect the viewer waits for the bundled texture to become active again before exiting. A successful run also requires zero exit codes from all game processes.

## Interpreting coverage

A successful integrated-server test covers two remote TCP connections in a shared world, Fabric registry negotiation and an explicitly adapted block and item. After both screenshots, the viewer disconnects. The server confirms departure. A fresh JVM loads the fixture under the same player name, reconnects and attempts to turn the relay off. The test checks the original server UUID, the retained one-token inventory, the block state and delivery of the private pulse. Each process exit code is recorded separately in the report. Dedicated-server play, additional game versions, custom dimensions, large packs and concurrency beyond this scenario each require independent testing. The connection-to-presentation timing includes waiting for the other client and world setup.
