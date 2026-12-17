# Verification for 1.3.0-port.1

The reference was the published Fabric 26.1 Night Lights 1.3.0 JAR. Tests ran on Windows with Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Oracle JDK 25.0.4.1, Loom 1.19.7 and Gradle 9.8.2. The graphical tests used OpenGL on an NVIDIA GeForce RTX 4070 Ti SUPER.

| Feature | Result |
|---|---|
| Distribution and clean build | Gradle built from a fresh clone and an empty Gradle cache. The release JAR declares exactly Minecraft 26.3 and packages the original notice and GNU licenses. |
| Registry and serialization | All 13 compiled classes match the reference bytes, including registration order and the property definitions. The migration test separately checked all 82 block IDs and all 82 item IDs in saved data. |
| Families and variants | All 16 frogs, 16 mushrooms, 16 octopuses, 17 fairy lights and 17 hanging lights appeared in the client test gallery. Both multicolored defaults are present. |
| Placement and physical behavior | The graphical game test placed all 82 via the block item, checked facing, support removal, and the original selection bounds for all four facings. It checked the floor collision and base rotation behavior and the ceiling lights’ non-collision and horizontal rotation. |
| Brightness and sounds | Tested default emission of 8 or 10, floor clicks 8 → 13 → 0 → 8, unchanged ceiling emission on clicks, and propagation to an adjacent client block. Captured the on/off sound events and checked client pitch and volume after vanilla sound-file multipliers. |
| Wearables | All 48 equipped through item use and resolved the original head model. Model transforms match the original resource bytes. The second player saw a red frog on the first player’s head during a live dedicated-server session. |
| Creative tab | The original icon, order and registry ID match the baseline classes. The running client built the tab and enumerated 82 entries. |
| Survival crafting | Loaded and crafted all 132 recipes, including both layouts for each floor variant and both ceiling families’ dyeing recipes. Checked each output ID and quantity. Ingredient order, tags, and recipe definitions match the original bytes. |
| Loot and item tags | Mined all 82 reference drops on 26.1, after the 26.3 upgrade and after another 26.3 restart. Both item tag files match the original bytes. |
| Assets and localization | All 689 asset, data and icon entries match the original bytes. This includes 82 blockstates, 85 client item definitions, 170 models, 82 textures, 38 Blockbench files and 15 translations. The client verified baked block models and face textures across all facings, as well as creative item and head display models, before and after a resource reload. |
| World migration | Seeded a disposable 26.1 world with all 82 placed variants and stored item stacks, copied it, ran Mojang’s normal 26.3 upgrade, and checked all entries again after restart. The fixture samples all four facings, every numeric brightness and both lit values. There is no mod-specific migration step. |
| Client and dedicated server | Graphical client and integrated world passed. Standalone packaged dedicated server passed startup, world loading, save and restart. |
| Multiplayer | Two simultaneous graphical clients joined the packaged server over loopback. Both saw the actor’s head item and the switch from level 8 to 13, including the updated light level on a neighboring block. Both clients disconnected and the server shut down cleanly. |
| Sodium and Iris | Graphical parity suite passed with Sodium 0.9.3+mc26.3 and Iris 1.12.3+mc26.3 both with shaders disabled and with Complementary Reimagined r5.3 enabled. |
| Essential | Essential 1.5.3 passed startup and integrated-world tests in a packaged Fabric client. The tests used local accounts. Authenticated friend invites and remote session hosting remain unverified. |

No mod-related missing assets, recipe errors, registry errors or crashes appeared in the passing runs. Local test profiles produced expected Mojang authentication notices.

## Reproduce the tests

Use Java 25. Follow the [build instructions](../README.md#build), then run the checks below. Use `.\gradlew.bat` in Windows PowerShell. The Python scripts require Python 3.8+. The Fabric test configuration writes an EULA acceptance file into its generated run directory. Review the [Minecraft EULA](https://aka.ms/MinecraftEULA) before running Minecraft server tests.

```sh
python tests/compare_jars.py /path/to/night-lights-fabric-26.1-1.3.0.jar build/libs/night-lights-fabric-26.3-1.3.0-port.1.jar
./gradlew runClientGameTest
```

The client opens a graphical window and saves screenshots of all five families under `build/run/clientGameTest/screenshots/`. Add `-PrendererMods=/path/to/mod-directory` to test with the indicated Sodium and Iris JARs. Keep that directory limited to the mods under test.

For the migration test, use the [Fabric Server Launcher](https://fabricmc.net/use/server/) with Loader 0.20.1 to prepare two fresh, disposable directories. Put the original Night Lights JAR and Fabric API 0.145.1+26.1 in the 26.1 server’s `mods` directory. Put the port and Fabric API 0.169.0+26.3 in the 26.3 server’s `mods` directory. Name each launcher `server.jar` and use the following server settings. Accept the EULA in each directory if you agree to it.

```properties
server-ip=127.0.0.1
server-port=0
level-name=fixture
view-distance=3
simulation-distance=3
```

```sh
python tests/migration.py /path/to/night-lights-fabric-26.1-1.3.0.jar /path/to/26.1-server /path/to/26.3-server
python tests/multiplayer.py /path/to/26.3-server
```

Run `runClientGameTest` before the two-client test to generate the Loom launcher files. The multiplayer driver copies the server JAR and libraries into a new loopback-only run directory under `.work/`. It generates its own world and writes client logs and an observer screenshot there.

## Authenticated Essential sharing

On two Minecraft accounts, install the port, Fabric API and Essential 1.5.3. Open a copy of a world, host it with Essential, and have the second account accept the invite. Place one light from each family. Use the floor switch while the guest watches, equip a wearable light, then remove it through the inventory. Confirm the guest sees both equipment changes and the light transition. Reopen the world and check that the blocks and the final brightness survived.
