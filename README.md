# DiscoveryCore

**Same server. Same world. Different mods.** DiscoveryCore is a Fabric compatibility prototype for Minecraft Java Edition **26.3**. A server keeps its real blocks and items. A player with a smaller installation sees content for which an adapter defines a representation. The server decides whether that player may operate each adapted feature.

[**Türkçe**](README.tr.md) · [Compatibility](COMPATIBILITY.md) · [Real-client test results](docs/RESULTS.md) · [Architecture](ARCHITECTURE.md) · [Roadmap](ROADMAP.md)

## Installation for 0.1.0-alpha.2

Install DiscoveryCore on the Minecraft 26.3 Fabric server. Players can join using the official, unmodified 26.3 game. For a single-player or LAN world, install the server mods in the hosting profile.

| Role | Installation |
| --- | --- |
| Server | Java 25, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Polymer 0.18.8+26.3 and DiscoveryCore alpha.2 |
| Server offering the relay example | Add Discovery Fixture alpha.2 |
| Player viewing adapted content | Minecraft Java Edition 26.3 |
| Player operating the demo relay | Fabric Loader, Fabric API, Polymer and Discovery Fixture alpha.2 on the client |

Use the full official Polymer distribution. The first-party wire library is included in the release JARs. Replace older DiscoveryCore and fixture JARs together while the server is stopped. Back up an existing world before upgrading. The legacy palette IDs remain registered.

Operators can place the real relay using `/setblock ~ ~ ~2 discovery_fixture:pulse_relay` and give a token using `/give @s discovery_fixture:relay_token`. The server sends its copper windings and twin gold terminals as vanilla block-display entities. The coil changes material when a compatible player activates the relay with an empty hand. This model works with the built-in Minecraft textures. The example token uses a prismarine crystal representation. [Polymer for 26.3](https://modrinth.com/mod/polymer/version/frFCXC9H)

## Build and verify

```sh
./gradlew build
python -m unittest discover -s tools -p "test_*.py"
python scripts/smoke.py
```

Use `gradlew.bat` on Windows and point `JAVA_HOME` to a JDK 25. Gradle 9.8.2 and Loom 1.19.4 are pinned. Runtime artifacts go in `core/build/libs` and `fixture/build/libs`. The JARs ending in `-sources.jar` contain source for developers. The smoke harness runs two independent Minecraft clients against a third process hosting a loopback world. It requires graphics support for Minecraft 26.3. [Test procedure](docs/TESTING.md)

## What is supported

The reference adapter covers a two-state block, one item and one private play packet. The core negotiates session capabilities, checks versions and dependencies, exposes a server-side feature API and classifies installed mods. The fixture describes the relay as eight vanilla block displays. A stock client draws the model using its built-in textures. An optional tool builds a bounded texture pack from explicitly licensed assets. The real-client test covers accepting and declining the same pack while playing together. A new machine, menu, dimension or renderer requires its own compatibility evidence. [Protocol](docs/PROTOCOL.md) · [Asset compiler](docs/RESOURCE_PACKS.md) · [Upstream research](docs/FEASIBILITY.md)

Original code and artwork are licensed under Apache-2.0. DiscoveryCore is an independent community project. [License](LICENSE) · [Third-party notices](THIRD_PARTY_NOTICES.md) · [Contributing](CONTRIBUTING.md)
