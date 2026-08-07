# StringClient — in-game companion mod

Fabric mod that adds the in-game ImGui overlay for the String Client
launcher: Mods, HUD Editor, and Cosmetics, styled to match the launcher's
theme. The launcher force-injects this mod and forces Fabric on every launch
(see `injectStringClientMod` / `requestedLoader` in `main.js`), so it's
always active regardless of what loader is selected in the UI.

## Version support

**Built and verified against Minecraft 1.21.11 only.** `fabric.mod.json` now
pins `"minecraft": "1.21.11"` exactly. It previously declared
`">=1.16 <1.22"` on the theory that the three hooked APIs
(`net.minecraft.client.Keyboard#onKey`, Fabric API's `HudRenderCallback`,
`ScreenEvents`) had been stable since the 1.16 era — but `KeyboardMixin`
targets the exact Yarn-mapped `onKey` signature for `1.21.11+build.6`
specifically, and that signature is not guaranteed to match on other
versions/mappings. Advertising the wide range meant Fabric would happily
load the mod on an incompatible version and then hard-crash on the required
mixin failing to apply — this is what was causing "a lot of errors" for
players who picked it up on a Minecraft version other than 1.21.11 (e.g. via
Modrinth). The launcher (`main.js`) also now only force-injects this mod
into an instance whose version is exactly 1.21.11, and cleans up any
previously-injected copy on other versions instead of forcing it everywhere.

True multi-version coverage would need separate builds per major MC era
(different `minecraft_version`/`yarn_mappings` in `gradle.properties`,
rebuilt and verified per era) — a bigger, separate effort from this fix.

## Trigger

**Right Shift** toggles the overlay open/closed (matches Lunar Client's
in-game menu trigger). **Escape** also closes it while it's open. There is no
mouse-based trigger — an earlier shift+right-click binding was replaced with
this key-only trigger per design direction.

## Layout

- `src/main/java/me/stringclient/Stringclient.java` — main `ModInitializer` (empty; this is a client-only mod).
- `src/main/java/me/stringclient/client/StringclientClient.java` — `ClientModInitializer`; wires the HUD render hook (overlay + in-world watermark) and `ScreenEvents` (watermark on every other screen).
- `src/main/java/me/stringclient/mixin/KeyboardMixin.java` — Mixin into `Keyboard.onKey`: Right Shift toggles the overlay, Escape closes it.
- `src/main/java/me/stringclient/client/Watermark.java` — persistent "StringClient" chip, bottom-right corner.
- `src/main/java/me/stringclient/client/gui/` — `ImGuiManager` (imgui-java lifecycle bound to Minecraft's existing GLFW/GL context), `StringClientOverlay` (tab rail + Mods/HUD Editor/Cosmetics), `HudEditorPanel` (the actual in-game drag-to-reposition HUD editor), `ThemeColors`.
- `src/main/java/me/stringclient/client/LauncherConfig.java` — reads/writes `hud-layout.json` (this mod now owns it entirely) and reads `cosmetics.json` (owned by the launcher's Profile tab) under `%APPDATA%/String Client/config/`.
- `src/main/java/me/stringclient/client/ModToggleRegistry.java` — placeholder toggleable feature list for the Mods tab; wire real feature flags in here.

## HUD Editor

Lives entirely in-game now (not in the Electron launcher — that tab was
removed). Opens as one of the overlay's tabs: a mini preview of the game
screen with draggable boxes for each HUD element (coordinates, armor,
potions, hotbar, health, FPS). Dragging a box updates its position and
persists to `hud-layout.json` on release. A future render hook can read that
file to actually reposition the real HUD elements in-world — this editor
lays out *where* things go; wiring the vanilla HUD to render at those
coordinates is a follow-up step.

## Build status

**Builds successfully** — verified with `./gradlew build` using Gradle 9.6.1
and a locally-available JDK 21 (Loom needs 21; a newer JDK on `PATH`, e.g.
26, is not used — point Gradle at 21 via `org.gradle.java.home` if your
`PATH` defaults elsewhere). Produces `build/libs/stringclient-1.0-SNAPSHOT.jar`
(~2.7MB, imgui-java bundled as nested Jar-in-Jar per `fabric.mod.json`'s
`"jars"` array — confirmed present in the built jar).

### If the build fails

1. **imgui-java / LWJGL mismatch** — `imgui_java_version` in `gradle.properties`
   is pinned to `1.87.7`. If Loom resolves a different LWJGL version for this
   Minecraft version than what that imgui-java release was built against,
   bump `imgui_java_version` or find the natives artifact matching your
   platform (`imgui-java-natives-windows` is the only natives dependency
   declared — add `-linux`/`-macos` if you build cross-platform).
2. **Mixin target signature** — `Keyboard#onKey(long, int, int, int, int)`
   is the Yarn-mapped signature for `1.21.11+build.6`. If mappings shift,
   Loom's `genSources` / your IDE's mixin plugin will flag a stale target.
3. **JDK version** — must build with JDK 21 (`sourceCompatibility`/
   `targetCompatibility` = 21). A newer JDK on `PATH` (e.g. 26) is not
   guaranteed to work with this Loom version; point Gradle at a JDK 21 via
   `org.gradle.java.home` in `gradle.properties` or `JAVA_HOME` if needed.

## Installing

The String Client launcher auto-copies `build/libs/stringclient-*.jar` into
the active instance's `mods/` folder on every launch when Fabric is selected
(see `injectStringClientMod` in `main.js`) — no manual install needed once
this project is built.
