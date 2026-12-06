# Changelog

## 0.1.0-alpha.2

- Allow vanilla Minecraft 26.3 viewers. Preserve feature gating through the optional adapter protocol.
- Render the example relay with eight server-managed display elements and retain existing world and inventory IDs.
- Require Polymer on the server for vanilla projections.

## 0.1.0-alpha.1 · 2026-12-06

- Established the Minecraft 26.3 and Java 25 build, separate core and fixture artifacts, Gradle wrapper and GitHub Actions jobs.
- Added versioned, connection-scoped manifests with size limits, exact owner/dependency matching, live channel checks, timeout and disconnect cleanup.
- Added a server-side adapter API, catalog classification, optional category overrides and player profile inspection.
- Implemented a Polymer reference adapter for a real relay block, token and private play packet. The example shares its models through a core-owned palette.
- Began basic content support with a bounded, data-only static texture-pack compiler and an optional performance instrument for matched workloads.
- Added a real two-client graphical test, reproducible loadouts, and a comparison of the server's original objects against each client's representation. [Evidence](docs/RESULTS.md)
- Verified a fresh client process can install the fixture, rejoin with the same identity and inventory, and activate a previously unavailable feature.
- Loaded the packaged JARs in disposable Minecraft profiles. Verified optional pack delivery, refusal, active texture digests, continued gameplay and restoration of the bundled texture on disconnect.
