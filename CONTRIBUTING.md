# Contributing

Build with JDK 25 and the checked-in Gradle wrapper. Run the core tests, texture-pack checks and the case affected by your change. A change to packet projection, inventory, feature access or models should include a two-client regression case with separate mod directories. [Build and test instructions](README.md) · [Test evidence](docs/TESTING.md)

Implement a mod-specific integration as a separate Fabric mod using the public feature API and a supported projection backend. In a change proposal, include Minecraft and mod versions, registry types, packet directions, behavior for an absent dependency and the source and license of every asset. Explain how the server preserves stacks and rejects unsupported operations. [Adapter example](docs/ADAPTERS.md)

Submit focused changes against the default branch. Use English identifiers and update the documentation affected by your change. Contributions submitted for inclusion use Apache-2.0 unless a separate license is explicitly agreed. Keep proprietary game files, user profiles, credentials, worlds and third-party mod binaries outside commits.
