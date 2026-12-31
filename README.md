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
100 fixed designs, all underground: stash vaults (1-20), cavern cabins (21-36), starter holes
(37-48), farms (49-59), mines (60-69), libraries (70-80), spawner rooms (81-90) and obsidian
bunkers (91-100). About one base every 144x144 blocks plus one vault every 384x384.
Only new chunks get them.
To look at one (cheats on): `/place feature moreores:base_1` (any number up to 100).
It builds where you stand.

## AFK people
Every base has a player-shaped person with a random name (vaults have three). Kill one to get
their enchanted netherite plus 1 to 7 shulker boxes. Chests are sorted and labeled.

## /offend
Kills the nearest mob or player (needs cheats/operator) and plays a sound to everyone for up to
30 seconds. To use your own sound, add a resource pack with `assets/moreores/sounds/offend.ogg`
and a `sounds.json` that replaces `offend`.
