# DiscoveryCore development context

Target Minecraft Java Edition **26.3**, Java 25, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Loom 1.19.4 and Gradle 9.8.2. The fixture pins Polymer 0.18.8+26.3. Use official unobfuscated class names on this game line.

## Invariants

- Preserve the authoritative server world, item counts and registered objects. Compute visual representations at the connection boundary.
- Keep viewing independent of active gameplay access. Preserve ordinary vanilla actions. Mod installation and compatible dependencies are sufficient for a declared feature. Keep discovery and quests optional.
- Treat the client's manifest and channels as capability claims. Validate target, reach, world, inventory and every authoritative operation on the server.
- Keep mod-specific behavior in external adapters. Unknown semantic packets require a typed adapter or a clear incompatibility. Retain Fabric registry synchronization.
- Distribute original or appropriately licensed visual data. Do not fetch or execute remote mods or Java code. Document bounds on every transfer format.
- Keep client-only classes behind client entrypoints. Keep benchmarks and test probes out of production artifacts.
- Record exactly which release, player loadout and action each compatibility claim covers. Separate successful builds, unit tests, real networking, rendering and stress tests.

## Current work

Two remote 26.3 clients passed the reference relay test on an integrated server using the packaged JARs. The viewer rejoined after installing the fixture and retained its server-side token. The fixed palette supports one block and one item. The optional static texture-pack compiler has offline tests and a real-client transfer test covering acceptance, refusal and restoration on disconnect. Read [the release evidence](docs/RESULTS.md), [compatibility matrix](COMPATIBILITY.md) and [roadmap](ROADMAP.md) before extending coverage. Update the compatibility matrix, test evidence and changelog after each development phase. English is the main documentation language. Keep the Turkish README aligned for installation changes.
