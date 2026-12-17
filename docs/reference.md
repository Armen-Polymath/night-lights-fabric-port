# Reference inventory

Reference binary: night-lights-fabric-26.1-1.3.0.jar, SHA-256 `138569d836e185be5440d88d102994a7ca93078d4f2c11b4eb3ca6ea0e6ea1f2`. Its SHA-512 matches [Modrinth JX4K66qZ](https://modrinth.com/mod/nightlights/version/JX4K66qZ).

The upstream repository exposes main and night-lights-1.19, with no release tags. Its last main commit is 6357c2b. Of nine public forks, iDevMC's 5ea955f ports the older samgj15 implementation. Contributor Flechazo's [26.1-fabric commit a41549c](https://github.com/Flechazo098/night-lights/tree/a41549c2fe2e04ab39c973544a53d66e4fd02a59) declares 1.3.0, matches all 13 class names and has identical assets, data and icon bytes. The client entry point and mixin lists are empty. Translations mentioning commands, keys, configuration and hot reload have no corresponding implementation.

| Family | Variants | Behavior |
|---|---:|---|
| Frog | 16 | Head wearable, floor support, box (3,0,3) to (13,9,13) |
| Mushroom | 16 | Same shape and mechanics as frog |
| Octopus | 16 | Head wearable, floor support, box (3,0,3) to (13,6,13) |
| Fairy | 17 | Ceiling support, no collision, four facing-specific 1 × 11 × 16 selection slabs including rotated equivalents |
| Hanging | 17 | Same mechanics as fairy |

Both ceiling families include default multicolored lights. All lights face opposite the placer. Floor placement requires rigid or center support from below. Floor blocks inherit the base neighbor update and rotation behavior. Ceiling blocks check support on neighbor updates, turn to air when unsupported, and implement horizontal rotation. All inherit flower-pot properties with glass sound and no occlusion. Ceiling lights additionally break instantly.

All 82 blocks store four horizontal facing values, brightness 0–15 and boolean lit. Floor clicks on the server cycle (8,true) → (13,true) → (8,false) → (8,true). Light emission is zero when unlit. Each change uses update flag 3 and a stone-button sound (volume 0.6, on pitch 0.5 + 0.03 × brightness, off pitch 0.5). Ceiling lights start (10,true) and acknowledge empty-hand interaction without changing state or playing a sound. All 48 wearable items use the vanilla head equippable component. One creative tab uses the red frog icon and contains all 82 items.

The binary contains 82 blockstates, 85 client item definitions, 170 models, 82 textures, 38 Blockbench files, 15 translations, 132 recipes, 82 loot tables, two item tags and the mod icon. Extra parent models, client item files and the crab Blockbench source are included in these counts. Registry names use the nightlights namespace. Preserve the upstream source branch's MIT notice alongside the LGPL-3.0-only terms declared for the distributed mod on Modrinth.
