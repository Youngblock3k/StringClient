<div align="center">

<img src="mods/ui/src/main/resources/assets/stringclient-ui/home/logo.png" width="110" alt="String Client">

# String Client

**Minecraft 1.21.11 · Fabric · by GameStudios**

[Website](https://stringclient.com) · [Store](https://stringclient.com/store) · [Licence](LICENSE)

</div>

---

A Minecraft client made of small mods, with its own home screen, mod menu and cosmetics, in black, white and warm cream.

## The mods

| Mod | What it does |
|:---|:---|
| [`core`](mods/core) | Needed by all the others: mod menu, HUD editor, zoom, settings and the String Cape |
| [`home`](mods/home) | A new home screen with your player, worlds, servers, skin and stats |
| [`ui`](mods/ui) | The buttons and screens the home screen uses |
| [`fps`](mods/fps) | Your frame rate on screen |
| [`coordinates`](mods/coordinates) | Where you are, and which way you face |
| [`clock`](mods/clock) | The time, 12 or 24 hour |

Every readout can be moved, resized, recoloured and given its own show/hide key.

## Install

> **You need** Minecraft Java 1.21.11, Fabric Loader 0.20.1 or newer and Fabric API.

1. Install Fabric for Minecraft 1.21.11.
2. Put Fabric API in your `mods` folder.
3. Add the String Client jars to the same folder. Always include `core`.
4. Start the game.

## Keys

| Key | Does |
|:---:|:---|
| <kbd>Right Shift</kbd> | Open or close the mod menu |
| <kbd>C</kbd> | Hold to zoom (changeable) |
| <kbd>Esc</kbd> | Go back |

## Cosmetics

Try them on your own skin in the [store](https://stringclient.com/store): type your username, drag to turn, and view the String Cape as a cape or as elytra. The website preview may be newer than what you see in game.

## Build

Building needs written permission (see the [licence](LICENSE)) and JDK 25.

```bash
cd mods
./gradlew build        # Windows: gradlew.bat build
```

---

<div align="center">

**© 2026 Youngblock2k (GameStudios). All rights reserved.**
Play official builds for personal use. Do not copy, change, share, sell or reuse.

<sub>Not affiliated with or endorsed by Mojang or Microsoft.</sub>

</div>
