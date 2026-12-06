# Adapting a feature for vanilla viewers

The fixture registers the real relay and token only on a host with DiscoveryCore. Polymer translates them before transmission. The real relay maps to an invisible, full-cube vanilla collision block. Eight virtual block displays form its body and contacts. Polymer tracks those components with the chunk and synchronizes coil state on changes. They add no persisted entities. The adapter uses full-block collision and light level 7 when active. Display elements do not implement custom collision.

The visible token maps to a prismarine crystal. Optional packs can reskin its vanilla material. The server checks its original stack when processing gameplay. Installing the fixture on a remote client registers its private receiver and the bundled wire protocol. DiscoveryCore is a host dependency.

Register the operation in the server initializer using `DiscoveryCoreApi.registerFeature(featureId, ownerModId, dependencies, channel)`. At use time check `DiscoveryCoreApi.canUse(player, featureId)`, the live target, reach, permissions and inventory. Plain clients never advertise the private channel and keep their normal world interactions. For a new content mod, implement and verify its own representations and actions.
