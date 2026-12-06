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

Alpha.2 requires DiscoveryCore only on the host. Preserve vanilla admission, the eight-part fixture model without a resource pack, feature gating, existing world IDs and the optional adapter protocol. Record separate evidence for the unmodified client and the instrumented clients. See [results](docs/RESULTS.md).
