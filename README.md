# DiscoveryCore

**Same server. Same world. Different mods.** DiscoveryCore is a Fabric compatibility prototype for Minecraft Java Edition **26.3**. A server keeps its real blocks and items. A player with a smaller installation sees content for which an adapter defines a representation. The server decides whether that player may operate each adapted feature.

[**Türkçe**](README.tr.md) · [Compatibility](COMPATIBILITY.md) · [Real-client test results](docs/RESULTS.md) · [Architecture](ARCHITECTURE.md) · [Roadmap](ROADMAP.md)

## Try the reference installation

Use a separate Minecraft 26.3 profile for each client. Install Fabric Loader **0.20.1**, Java **25** and the Minecraft 26.3 build of Fabric API **0.169.0**. Copy the corresponding runtime JARs into each profile's `mods` directory.

| Installation | Additional JARs |
| --- | --- |
| Server hosting the relay | DiscoveryCore, Discovery Fixture and the official Polymer distribution **0.18.8+26.3** |
| Player viewing the relay | DiscoveryCore |
| Player operating the relay | DiscoveryCore, Discovery Fixture and the same Polymer version |

Use the ordinary Fabric server startup procedure. Once connected, `/discoverycore profile` shows the caller's session state. An operator can place `discovery_fixture:pulse_relay` with `/setblock` and give the players `discovery_fixture:relay_token`. Right-click the relay with an empty main hand. The compatible player's action changes its lit state in the world and sends a private pulse. To change loadouts, close the game, install the chosen mod and dependencies, restart and reconnect. There are no quests, levels or activation keys. [Fixture walkthrough](docs/ADAPTERS.md) · [Fabric server](https://fabricmc.net/use/server/) · [Polymer release](https://modrinth.com/mod/polymer/version/frFCXC9H)

## Build and verify

```sh
./gradlew build
python -m unittest discover -s tools -p "test_*.py"
python scripts/smoke.py
```

Use `gradlew.bat` on Windows and point `JAVA_HOME` to a JDK 25. Gradle 9.8.2 and Loom 1.19.4 are pinned. Runtime artifacts go in `core/build/libs` and `fixture/build/libs`. The JARs ending in `-sources.jar` contain source for developers. The smoke harness runs two independent Minecraft clients against a third process hosting a loopback world. It requires graphics support for Minecraft 26.3. [Test procedure](docs/TESTING.md)

## What is supported

The reference adapter covers a two-state block, one item and one private play packet. The core negotiates session capabilities, checks versions and dependencies, exposes a server-side feature API and classifies installed mods. Display assets for the example ship in the core. An optional tool builds a bounded texture pack from explicitly licensed assets. The real-client test covers accepting and declining the same pack while playing together. A new machine, menu, dimension or renderer requires its own compatibility evidence. [Protocol](docs/PROTOCOL.md) · [Asset compiler](docs/RESOURCE_PACKS.md) · [Upstream research](docs/FEASIBILITY.md)

Original code and artwork are licensed under Apache-2.0. DiscoveryCore is an independent community project. [License](LICENSE) · [Third-party notices](THIRD_PARTY_NOTICES.md) · [Contributing](CONTRIBUTING.md)
