# More Ores (Fabric, Minecraft 26.3)

## Build
1. Install JDK 25.
2. In this folder run `gradlew.bat build` (Windows) or `./gradlew build` (Mac/Linux). The first run downloads a lot.
3. The mod is `build/libs/more-ores-1.0.0.jar` (not the `-sources` jar).

No JDK? Upload this folder to a GitHub repository (include the hidden `.github` folder).
The Actions tab builds it; download the "Artifacts" zip.

## Install
Install Fabric Loader 0.20.1+ for 26.3, then put Fabric API and the mod jar in `mods`.
Make a NEW world (or explore new chunks). Existing chunks do not change.

Coal, copper, lapis and redstone generate as normal. Blaze Rod Ore spawns in the Nether.

## Player bases
Randomly designed bases with loot: stash vaults, cabins, starter holes, farms, mines,
libraries, spawner rooms and obsidian bunkers. They only appear in new chunks.
To see one right away (cheats on): `/place feature moreores:base_stash`
(or `base_cabin`, `base_starter`, `base_farm`, `base_mine`, `base_library`, `base_spawner`, `base_bunker`).
