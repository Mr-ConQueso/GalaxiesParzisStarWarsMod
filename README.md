# Galaxies: Parzi’s Star Wars Mod for NeoForge

This fork is building a native NeoForge port for Minecraft 1.21.1. The target combines the current PSWG development bundle and playable content from the Fabric 1.20.1 release. See [the parity matrix](PORT_PARITY.md) for the port status and [the asset collection audit](ASSET_COLLECTION.md) for the recovered vehicles, creatures, wearables, and modeled props.

## Installation

Use a fresh world with Minecraft 1.21.1 and Java 21. Put the PSWG JAR and Curios API in the `mods` folder on each client and the dedicated server. The tested combination is NeoForge 21.1.93 and Curios API 9.5.1+1.21.1. [Curios API download](https://modrinth.com/mod/curios/version/9.5.1%2B1.21.1)

Equip jetpacks and backpacks in the Back slot in the Curios inventory. By default, G opens Curios and B toggles blaster patrol posture.

Find Electrobinoculars in PSWG Items. Hold Use to look through them and scroll to adjust the magnification from 2× to 10×. Find the Sonic Imploder in PSWG Gear. Use throws it with a live fuse, and Attack lets you prime it before throwing. The blast leaves blocks intact and briefly muffles audio for players within 24 blocks.

Find the Bacta Bomb in PSWG Gear. Use throws it with a 2.5-second fuse. For 10 seconds, its cyan ground fog restores one heart per second to players and mobs inside it.

Find the 15 archived blasters in the PSWG Blasters tab. J reloads them in survival, and pressing the trigger with an empty magazine also starts a reload. Ammo types and reload times are listed in the [blaster profiles](ASSET_COLLECTION.md#blasters).

## Configuration

NeoForge generates these TOML files with defaults and comments. The client file appears on client startup. The server file appears when starting a dedicated server or opening a single-player world. A copy of `pswg-server.toml` in a world's `serverconfig/` folder overrides the instance-wide settings for that world.

| File | Settings |
| --- | --- |
| `config/pswg-client.toml` | Flight mouse mode, chase camera, blaster screen shake and first-person aiming, Iris energy rendering and lightsaber brightness, the one-time character tip, the update check, Electrobinocular zoom steps, and Sonic Imploder audio |
| `config/pswg-server.toml` | Vehicle permission level and hull collisions, blaster damage to nonliving targets, weapon block destruction, Sonic Imploder blast and range, Bacta Bomb healing, CryoBan freezing, and plate capacity |

Set `allowDestruction = false` under `[server]` to protect blocks from weapon effects while keeping entity damage. The server uses the configured gameplay values in both single-player and multiplayer. Blaster profiles and workstation recipes are configured through datapacks. The update check uses the NeoForge fork's GitHub releases and takes effect on client restart. Fabric's crash-report uploader was disabled under Forge and is absent from the port.

## Development

Use Java 21 and the included Gradle wrapper.

| Command | Purpose |
| --- | --- |
| `./gradlew build` | Build the development JAR in `build/libs` |
| `./gradlew runData` | Regenerate the 1.21.1 item models, block tags, and loot tables |
| `./gradlew runGameTestServer` | Check behavior on the dedicated GameTest server |
| `./gradlew runClient` | Start the NeoForge development client |
| `./gradlew runServer` | Start an isolated dedicated server under `run/server` |

## Credits

Galaxies was created by the [Parzivail Modding Team](https://github.com/Parzivail-Modding-Team/GalaxiesParzisStarWarsMod). Some ideas and concepts are copyright or trademarks of Lucasfilm Ltd., LucasArts, or Disney. Code is licensed under [LGPL-3.0](LICENSE). Unless otherwise stated, non-code assets are licensed under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
