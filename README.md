# Night Lights for Fabric 26.3

An unofficial Minecraft Java Edition 26.3 port of Night Lights 1.3.0 by **samgj15, Joosh and Flechazo**. It includes all 82 decorative lights, the 48 head-wearable variants and the original survival recipes. [Original mod](https://modrinth.com/mod/nightlights) · [Port releases](https://github.com/Armen-Polymath/night-lights-fabric-port/releases)

## Install

1. Set up a Minecraft **26.3** Fabric instance with Java **25** and Fabric Loader **0.20.1**.
2. Place **Fabric API 0.169.0+26.3** and **night-lights-fabric-26.3-1.3.0-port.1.jar** in its `mods` directory. Replace the old Night Lights JAR when upgrading an existing instance.
3. For multiplayer, install the same files on the dedicated server and each client.

## Upgrade a 26.1 world

Close Minecraft or stop the server. Back up the entire save and open a **copy** in the upgraded instance. Minecraft performs its normal world upgrade. Night Lights uses the same block IDs, item IDs, and serialized `facing`, `brightness` and `lit` fields. The migration test covers all 82 variants, stored stacks and mined drops across a server restart. [Migration and test results](docs/testing.md)

## Play

Use an empty hand on a frog, mushroom or octopus to cycle through light levels **8 → 13 → off → 8**. Those lights can also be worn in the head slot. Fairy and hanging lights attach below a support and emit level **10**. Clicking them leaves their brightness unchanged.

## Build

Use a JDK 25 installation. From the repository root run `./gradlew clean build` on macOS/Linux or `.\gradlew.bat clean build` on Windows. The wrapper downloads Gradle 9.8.2. Loom 1.19.7 compiles against the official, unobfuscated 26.3 classes. The installable and sources JARs are written to `build/libs/`.

[Reference inventory](docs/reference.md) · [Verification and manual checks](docs/testing.md) · [Changelog](CHANGELOG.md) · [Attribution and licenses](NOTICE.md)
