# Remember Serverpack Position
A simple Minecraft mod to remember the serverpack position relative to other packs.

The mod also uses a number of fallbacks to attempt to remember the serverpack location even if it is updated by the server.

Other mods exist to force the serverpack to the bottom, or unlock it but none remember the serverpack's position relative to other packs. Useful if you want the serverpack to be somewhere in the middle of the packlist instead of at the top or bottom.

## Install on Minecraft 1.21.11

Use Fabric Loader 0.20.1 or newer with Java 21. Place the matching mod JAR in the client's `mods` directory. Fabric API is optional. Remove Server Pack Unlocker and Serverpack Priority first because they also change pack order.

## Set a position

1. Join the server and accept its resource pack as usual. On the first visit the server pack starts below all movable packs.
2. Open **Options → Resource Packs**. Higher entries have higher priority. For Wynncraft, move Fresh Animations to the bottom of the movable packs, immediately below the Wynncraft pack. Leave your other overrides above Wynncraft.
3. Press **Done**. The next connection to that address uses the saved order, even if the server changes the download URL, hash, filename or UUID.

Move either the server pack or a local pack across it to change the preference. If a server supplies several packs, the group moves together in the order supplied by Minecraft. Only the outer rows can move the group. Vanilla's fixed resources stay fixed and required packs stay required.

## How it works

The mod stores each address in `config/remember-serverpack-position.json`. Hostnames are case-insensitive and the default port is 25565. Different ports and hostname aliases have separate preferences. No server files are copied or edited.

- **TOP** and **BOTTOM** keep the group at the corresponding edge of the movable list.
- **RELATIVE** tries the pack immediately below the group, then the pack immediately above it, then the number of movable packs below it. The result is bounded by the available slots.
- Missing or renamed local packs can trigger a fallback. Reconnecting, reloading, and toggling a pack off do not erase the saved anchors.
- To reset, close Minecraft and remove the address entry or delete the config file. A malformed or unsupported file stays intact. Changes remain in memory until the file is repaired and Minecraft restarts.

## Build and test

Use JDK 25 for Gradle on both branches. This branch targets Java 21 bytecode for Minecraft 1.21.11.

Run `./gradlew clean build` on Linux or macOS, or `.\gradlew.bat clean build` in Windows PowerShell. Install the regular JAR from `build/libs/`. The sources JAR is for development.

The build runs headless Fabric tests against Minecraft's selection menu, repository and resource manager. Tests include conflicting PNG textures, a replacement server pack, multiple required packs, missing neighbors and config persistence.

For an in-game check, set the order above, verify a conflicting texture, press F3+T and reconnect. Restart the game and check the same server again. Try another address to verify isolation, then temporarily disable and reenable Fresh Animations. Server acceptance prompts, downloading, validation and load reporting are handled by Minecraft.
