# Third-party notices

DiscoveryCore's original Java, documentation and example textures use Apache License 2.0. Copyright 2026 DiscoveryCore contributors. The repository includes the upstream Gradle wrapper. Runtime libraries and game files are obtained separately.

| Component | License and use |
| --- | --- |
| Gradle wrapper 9.8.2 | Copyright the Gradle authors, Apache-2.0. The scripts retain their headers and the wrapper JAR contains its license. The wrapper verifies the Gradle distribution's SHA-256. [Gradle source](https://github.com/gradle/gradle/tree/v9.8.2) |
| Fabric Loader, Fabric API, Fabric Loom | Apache-2.0. Loader and API are external runtime dependencies. Loom is a build tool. [Loader license](https://github.com/FabricMC/fabric-loader/blob/master/LICENSE) · [API license](https://github.com/FabricMC/fabric-api/blob/26.3/LICENSE) · [Loom](https://github.com/FabricMC/fabric-loom) |
| Polymer 0.18.8+26.3 | LGPL v3. DiscoveryCore and the fixture use its public interfaces and declare an external runtime dependency. The library is separately obtainable and replaceable. Both runtime JARs carry copies of LGPL-3.0 and GPL-3.0 in META-INF/licenses. Polymer classes and assets are absent from DiscoveryCore's published JARs. Users may modify or replace Polymer under its own terms. Anyone distributing Polymer or a combined distribution must provide the notices, corresponding sources and other materials its license requires. [Tagged library and license](https://github.com/Patbox/polymer/tree/0.18.8%2B26.3) · [GNU LGPL v3, section 4](https://www.gnu.org/licenses/lgpl-3.0.html) |
| JUnit Jupiter and Platform | EPL-2.0, test classpath only. [JUnit license](https://github.com/junit-team/junit5/blob/r5.11.4/LICENSE.md) |
| Minecraft Java Edition | Proprietary. Loom resolves game files for development. Users obtain Minecraft separately. Game JARs, decompiled sources, game artwork and commercial modpacks are excluded from source and release archives. [Minecraft EULA](https://www.minecraft.net/en-us/eula) |

PolyMc and the reviewed forks (LGPL v3), RegSyncFix (MIT), and MCProtocolLib (MIT) informed the design. The project carries no code from them. Third-party mod names identify interoperability targets. Licenses for a mod's code, models, fonts, textures and sounds can differ. Acquire permission for the specific assets before supplying them to clients. [Upstream review](docs/FEASIBILITY.md)
