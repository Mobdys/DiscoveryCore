# Minecraft 26.3 compatibility

| Status | Feature and scope |
| --- | --- |
| Fully compatible | See the alpha.2 run in the [results](docs/RESULTS.md) for exact client loadouts, relay geometry, feature checks, reconnect and inventory. |
| Partially compatible | Static texture overrides share vanilla materials. The eight-part relay is a fixture-specific model. |
| Requires adapter | Private packet semantics, complex entities, custom UIs and dimension admission need matching server rules and client representations. |
| Not yet tested | Create, AE2, Botania, Ad Astra, The Aether, Origins, Twilight Forest and 100-mod/100-player capacity. |
| Unsupported by this architecture | Arbitrary remote Java rendering and perfect proof of client-side code execution. |
