# Remember Serverpack Position
A simple Minecraft mod to remember the serverpack position relative to other packs.

The mod also uses a number of fallbacks to attempt to remember the serverpack location even if it is updated by the server.

Other mods exist to force the serverpack to the bottom, or unlock it but none remember the serverpack's position relative to other packs. Useful if you want the serverpack to be somewhere in the middle of the packlist instead of at the top or bottom.

## How it works

The mod stores each address in `config/remember-serverpack-position.json`. Hostnames are case-insensitive and the default port is 25565. Different ports and hostname aliases have separate preferences. No server files are copied or edited.

- **TOP** and **BOTTOM** keep the group at the corresponding edge of the movable list.
- **RELATIVE** tries the pack immediately below the group, then the pack immediately above it, then the number of movable packs below it. The result is bounded by the available slots.
- Missing or renamed local packs can trigger a fallback. Reconnecting, reloading, and toggling a pack off do not erase the saved anchors.
- To reset, close Minecraft and remove the address entry or delete the config file. A malformed or unsupported file stays intact. Changes remain in memory until the file is repaired and Minecraft restarts.
