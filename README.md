# Offscreen

[![CurseForge downloads](https://cf.way2muchnoise.eu/1899396.svg)](https://www.curseforge.com/minecraft/mc-mods/offscreen-modern)

Puts any screen in its own window. This is a client-side port of
Offscreen by sbancuz to Minecraft 1.20.1 (Forge, Fabric) and 1.21.1, 26.1.2, 26.2, 26.3 and 26.4 (NeoForge,
Fabric).

The Fabric jars need Fabric API.

## Guide
Open a chest, a crafting table, your inventory or any other screen and press **F7**. The screen moves into a window of
its own and you get your mouse back in the game, so you can walk around with the chest still open on a second monitor.
Press F7 in that window to bring the screen back (the game window must have no screen open), or close the window. You can change the key in Controls > Offscreen.

* The window keeps updating and its slots can be clicked while the server still considers the container open. If you
  walk too far away or open another container, the window turns red, says "(closed)" in its title and keeps showing
  the old contents. Clicks in it do nothing.
* You can open your own inventory in the game and look at both. The server allows one open container at a time, so
  the first click in your inventory closes the chest. In creative mode the chest stays open.
* The game does not pause when it loses focus while a window is open.
* Recipe viewers and inventory mods get the window's screen events the same way they get the main window's.

## Settings
`config/offscreen.properties`, read again when you save it:

| key | default | range | meaning |
|---|---|---|---|
| `focusedFps` | 60 | 1 to 240 | frame limit of a window that has focus |
| `unfocusedFps` | 10 | 1 to 60 | frame limit of a window without focus |

## For other mods
`gtnhqol.offscreen.api.OffscreenAPI` opens, closes and drives windows, and can draw a background under a window's
screens. Its `open` call refuses the player inventory, as in the original.

## Known limits
* Text composition (IME) is not shown inside a window; the finished text arrives.
* With NEI Rewrite installed, its search text, page and open menus are shared by all windows.
* Autocrafting in a window and turning item zoom off there need NEI Rewrite 1.5.0 or newer. In survival,
  autocrafting in a window stops while your own inventory is open in the game window over that window's container.
* While a chest is open in a window, your offhand and armor can look out of date until it closes. A container that
  shows no inventory slots, such as a lectern, holds back every inventory update until it closes.
* In survival, your inventory in a window does nothing while a chest is open in the game.
* A book and quill saves to the slot you opened it from. If you move the book while its window is open, the edit is
  not saved.

## Building
`tools/build.sh all` builds every version. The jars to test land in `dist/dev/`. `tools/build.sh 26.2` builds one.
The script runs Gradle offline, so on a machine that has never built a version, first run
`python3 tools/sync.py 26.2` and then `./gradlew build` in `Versions/26.2`.

## Credits and license
This is a port of [Offscreen](https://github.com/GTNewHorizons/Offscreen) by sbancuz, made for GT New Horizons.
Not affiliated with sbancuz or the GTNH team. License: MIT.
