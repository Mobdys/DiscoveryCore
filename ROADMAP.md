# Roadmap

| Phase | Evidence required to advance |
| --- | --- |
| 1. Protocol and connectivity | Verified on 26.3. Two remote clients shared one integrated server, used separate profiles and observed the same relay. [Game results](docs/RESULTS.md) |
| 2. Basic content | In progress. A two-state block, an item, installing the fixture on reconnect, and optional texture-pack acceptance and refusal passed the real-client test. Alpha.2 adds vanilla admission and a pack-free display model. Next cover recipe visibility and authoritative crafting, inventory transfers, and reconnect after mod removal. |
| 3. Advanced content | Per-entity spawn/tracking adapters, bounded update data, custom menus with slot validation, sound/particle codecs and stable state ordering. |
| 4. Dimensions | Guard login, portals, pending teleport, respawn and logout. Test recovery from an inaccessible saved dimension and record a currently available Fabric build before testing Twilight Forest. |
| 5. Complex mods | Define transform hierarchies and tracking budgets for mechanical assemblies. Test against a pinned real Create installation. Audit AE2 terminal requests, storage mutation, rollback and menu lifecycle separately. |
| 6. Scale | Use matched worlds and fixed workloads at 10, 25, 50 and 100 content mods. Vary concurrent players separately. Publish failures as well as TPS, MSPT, heap/RSS, CPU, traffic and join latency. |
| 7. Public release | Review third-party terms, publish reproducible artifacts and source, enable security reporting, run the full supported matrix and name the maintainer for each adapter. |

The project does not assume every named mod has a Fabric release for 26.3. Check each mod's actual loader and dependencies before assigning an integration target. [Measurement procedure](docs/PERFORMANCE.md) · [Compatibility](COMPATIBILITY.md)
