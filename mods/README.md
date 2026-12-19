# String Client mods

Fabric mods for Minecraft 1.21.11. Every mod has its own folder and builds its own jar.

| Folder | What it is |
|---|---|
| `core` | Shared library every other mod needs: theme, drawing, settings, mod menu, HUD editor |
| `fps` | FPS readout |
| `coordinates` | Coordinates readout |
| `clock` | Clock readout |
| `home` | Home screen that replaces the title screen |
| `ui` | Jetpack Compose buttons and screens |

## Build

Needs JDK 25 to run Gradle (the mods themselves target Java 21).

    ./gradlew build        (gradlew.bat on Windows)

Jars end up in `<folder>/build/libs`. Put them in a Fabric 1.21.11 `mods` folder with Fabric API.

The font in `core` is Inter, under the SIL Open Font License 1.1.
