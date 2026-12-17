# Changelog

## 1.3.0-port.1 — Minecraft 26.3, Fabric

- Rebuilt the contributor's Fabric 26.1 source with JDK 25, Loom 1.19.7 and the Gradle 9.8.2 wrapper. Pinned Minecraft 26.3, Fabric Loader 0.20.1 and Fabric API 0.169.0+26.3.
- Restricted the game dependency to exactly 26.3, updated the empty mixin configuration to Java 25 and included the original source notice and GNU license texts in both artifacts.
- Verified that 26.3 accepts the original registration, placement, interaction, equipment, recipe and rendering APIs and resource formats. The compiled 13 classes and all 689 assets, data files and icon bytes match the reference JAR.
- Added client, dedicated-server, multiplayer and migration tests. The test mod is separate from the distributable. See [test results](docs/testing.md).
