<p align="center">
  <img src="images/plugin-logo.png" alt="Cobbleworks - Map Revealer Plugin artwork" width="256" height="256" />
</p>
<h1 align="center">Cobbleworks - Map Revealer Plugin</h1>
<p align="center">
  <b>Fill held maps from terrain or keep complete item-frame map walls synchronized automatically, in any zoom and style.</b><br>
  <b>Render safely from chunk snapshots, update only changed pixels, and control markers, labels, locking, and refresh timing.</b>
</p>
<p align="center">
  <a href="https://github.com/Cobbleworks/Map-Revealer-Plugin/releases"><img src="https://img.shields.io/github/v/release/Cobbleworks/Map-Revealer-Plugin?include_prereleases&style=flat-square&color=4CAF50" alt="Latest Release"></a>&nbsp;&nbsp;<a href="https://github.com/Cobbleworks/Map-Revealer-Plugin/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="License"></a>&nbsp;&nbsp;<img src="https://img.shields.io/badge/Java-17+-orange?style=flat-square" alt="Java Version">&nbsp;&nbsp;<img src="https://img.shields.io/badge/Minecraft-1.20+-green?style=flat-square" alt="Minecraft Version">&nbsp;&nbsp;<img src="https://img.shields.io/badge/Platform-Paper-yellow?style=flat-square" alt="Platform">
</p>

Map Revealer renders the terrain covered by a filled map without requiring a player to explore it first. It also manages rectangular map walls made from normal or glow item frames, including existing aligned map grids and empty frames that need maps. Each wall persists across restarts and refreshes from real terrain on its own schedule.

## Core Features

- One command shape for both modes: `/mapreveal hand|wall [zoom] [style] [y:<level>]`
- Renders all 128 × 128 pixels of the map held in the player's main hand, or turns an empty map into a revealed map of the surrounding area
- Five named zoom levels, `close` to `max`, matching the vanilla map scales, for held maps and walls alike
- Renders Overworld terrain, End islands with transparent void, and Nether slices below the bedrock roof
- Includes normal colors and nine styles for held maps and walls
- Uses vanilla relief shading and water depth shading, which every style preserves
- Automatically locks maps rendered with a style or a depth
- Provides a separate command for locking any filled map
- Creates complete map grids in connected empty item frames and glow item frames
- Adopts correctly aligned maps already sitting in frames without replacing their map IDs
- Refreshes managed walls automatically and writes only map pixels whose colors changed
- Supports per-wall intervals, locked or unlocked maps, player markers, region labels, and optional expansion
- Captures chunks safely, processes immutable terrain snapshots asynchronously, and applies map changes on the server thread
- Refuses irregular layouts, non-map frame contents, mismatched existing maps, and ownership conflicts

## Supported Platforms

- Minecraft 1.20 or newer
- Paper or a compatible Paper fork
- Java 17 or newer

## Table of Contents

1. [Core Features](#core-features)
2. [Supported Platforms](#supported-platforms)
3. [Installation](#installation)
4. [Third-Party Plugins](#third-party-plugins)
5. [Configuration](#configuration)
6. [Using Map Revealer](#using-map-revealer)
7. [Managed Map Walls](#managed-map-walls)
    - [Creating a Wall](#creating-a-wall)
    - [Existing Maps and Safety](#existing-maps-and-safety)
    - [Refreshes and Changed Regions](#refreshes-and-changed-regions)
    - [Markers, Labels, Locking, and Expansion](#markers-labels-locking-and-expansion)
8. [Map Styles](#map-styles)
9. [Commands](#commands)
10. [Permissions](#permissions)
11. [Operational Notes](#operational-notes)
12. [Building From Source](#building-from-source)
13. [License](#license)
14. [Screenshots](#screenshots)

## Installation

1. Download the latest jar from [Releases](https://github.com/Cobbleworks/Map-Revealer-Plugin/releases).
2. Stop the server and copy the jar into `plugins/`.
3. Start the server.
4. Give trusted players `maprevealer.reveal`, or use the command as an operator.
5. Hold a filled map or an empty map in the main hand and run `/mapreveal hand`.

The first start creates `plugins/MapRevealer/config.yml`. Managed walls are stored separately in `walls.yml`; edit neither file while the server is running.

For a first test, use a normal map at scale 0 in a familiar area. Once the result looks correct, try a themed scheme or a fixed depth. Copy valuable map items before experimenting: rendering replaces the pixel data on the held map rather than creating a separate item.

## Third-Party Plugins

None. Map Revealer is self-contained and does not hook into a permissions plugin directly. Any Paper-compatible permission manager can grant its permission nodes.

## Configuration

| Setting | Default | Description |
|---------|---------|-------------|
| `rendering.default-zoom` | `near` | Zoom for new held maps and new walls: `close`, `near`, `medium`, `far`, `max`, or `0`–`4` |
| `rendering.generate-missing-chunks` | `false` | Allow a reveal to generate terrain that does not exist yet |
| `rendering.max-chunks-per-map` | `16384` | Refuse a single map render above this terrain-chunk count |
| `rendering.capture-chunks-per-tick` | `16` | Maximum chunk captures requested per batch |
| `rendering.lookup-chunks-per-tick` | `256` | Maximum asynchronous chunk lookups per server tick; snapshots still obey the capture limit |
| `rendering.nether-depth` | `64` | Default downward slice in Nether worlds; avoids the roof |
| `rendering.max-pending-maps` | `256` | Maximum queued wall or held-map renders |
| `map-walls.max-frames` | `256` | Maximum maps managed by one wall |
| `map-walls.max-scale` | `4` | Largest zoom (0–4) accepted when creating, adopting, or re-zooming a wall |
| `map-walls.discovery-span` | `24` | Maximum frame discovery distance from the selected frame |
| `map-walls.minimum-refresh-minutes` | `5` | Lowest per-wall interval accepted by commands |
| `map-walls.defaults.refresh-minutes` | `30` | Initial automatic refresh interval |
| `map-walls.defaults.locked` | `true` | Lock newly generated wall maps by default |
| `map-walls.defaults.player-markers` | `false` | Show online players on new walls |
| `map-walls.defaults.auto-expand` | `false` | Automatically claim a newly placed adjacent empty frame |

When upgrading an older configuration without `config-version`, the previous shipped limits (`max-scale: 1` and `max-chunks-per-map: 4096`) are upgraded automatically. Other customized limits are preserved. Nether depth and capture limits use the defaults above when absent.

## Map Scales and Dimensions

[Minecraft Wiki](https://minecraft.wiki/w/Tutorial:Mapping) documents five map scales. Map Revealer names them as zoom levels; the number works as well:

| Zoom | Scale | Blocks per pixel | Terrain covered by each map |
|------|-------|------------------|-----------------------------|
| `close` | `0` | 1 | 128 × 128 |
| `near` (default) | `1` | 2 | 256 × 256 |
| `medium` | `2` | 4 | 512 × 512 |
| `far` | `3` | 8 | 1024 × 1024 |
| `max` | `4` | 16 | 2048 × 2048 |

All zoom levels work for held maps and walls. New held maps snap to the same grid as vanilla maps, so a map made by Map Revealer lines up with one made at a cartography table. Larger scales take longer to load, particularly when generating new terrain. Chunk capture runs in bounded strips rather than keeping an entire scale-4 map's snapshots in memory. Terrain appears progressively, starting with maps nearest the selected frame, and wall refreshes report progress every ten seconds.

A **10×10 wall at scale 4 covers 20,480×20,480 blocks**, or up to **1,638,400 chunks**. Frame contents appear immediately, but terrain rendering follows through the queue. With the default `generate-missing-chunks: false`, unexplored, ungenerated terrain remains transparent permanently until it exists and the wall is refreshed. Waiting alone cannot fill that terrain. Start with `close` or `near` for a local wall, or explore/pregenerate the larger area and run `/mapreveal wall refresh`. Completion messages report missing chunks and maps with no generated terrain. Existing End void also remains transparent by design.

In the End, islands render normally and void remains transparent. In the Nether, automatic rendering samples downward from `rendering.nether-depth` (Y=64 by default), exposing lava, terrain, and structures below the roof. A depth slice shows one layer of the dimension: choose another Y-level to reveal a different floor. A `nether` style changes colors independently of the world's dimension.

## Using Map Revealer

Hold a map and run `/mapreveal hand [zoom] [style] [y:<level>]`. Every option is optional and the order does not matter:

- **Empty map:** a new map is created around your position at the chosen zoom (or `rendering.default-zoom`), aligned to the vanilla map grid, and one empty map is used up.
- **Filled map, no zoom or the same zoom:** the map is re-rendered in place with the chosen style and depth.
- **Filled map, different zoom:** like a cartography table, a new map at that zoom replaces the held copy; other copies of the old map are left untouched.
- Maps that belong to a managed wall are refused; change those through `/mapreveal wall`.

The command samples one world position for every map pixel. The map's own world, center, and scale determine the sampled X/Z coordinates.

- With no depth, each pixel uses the world's surface and skips fully transparent blocks. Nether worlds use the configured below-roof slice instead.
- With a depth, sampling begins at the requested Y-level and moves downward past air or transparent blocks.
- Water and foliage receive specialized color handling; surrounding elevation is used for terrain shading.
- Terrain shading follows vanilla: ground rising to the south is brighter, falling ground darker, and water is brighter when shallow.
- A style remaps the calculated Minecraft map color while keeping its shade, so relief survives every style.
- The completed pixel data is written to the existing map item; the command does not create a new map.
- Generated terrain chunks are loaded asynchronously. Ungenerated chunks stay blank unless `generate-missing-chunks` is explicitly enabled.

The player must remain online for the completion message, and the filled map must contain a valid `MapView`.

## Managed Map Walls

### Creating a Wall

Build a complete rectangular grid of item frames or glow item frames on one vertical surface. Look directly at the frame that should represent your current location and run:

```text
/mapreveal wall near autumn
```

The options are the same as for held maps: zoom, style, and `y:<level>`, in any order. Add `name:<wall>` to choose a name; otherwise walls are named `wall-1`, `wall-2`, and so on. For a 3×3 wall, use the center frame. Empty frames receive newly created maps; the selected frame is centered on the player's current X/Z position and neighboring maps are offset by exactly one map width. The wall definition and frame/map IDs are saved in `walls.yml`, then the first refresh is queued.

### Existing Maps and Safety

A connected wall may already contain filled maps. Map Revealer adopts them only when every existing map uses the same world and scale and its center belongs to the expected seamless grid. Their map IDs are preserved. Empty frames in the same grid receive new maps.

Creation stops before making changes if it encounters an irregular frame shape, another managed wall, an invalid or misaligned map, or an item other than a filled map. Automatic expansion is off by default and only ever claims a newly placed empty frame. Removing a wall definition clears Cobbleworks ownership data but leaves every frame and map item in place.

### Refreshes and Changed Regions

Every wall has its own interval, initially `30` minutes. Refresh jobs are serialized so large walls cannot start all of their maps simultaneously. Paper loads existing terrain chunks asynchronously, immutable chunk snapshots are processed off-thread, and the resulting colors are applied on the server thread. The map writer compares the new buffer with the saved vanilla buffer and marks only changed pixels dirty.

To change an existing wall, look at any of its frames and run the same command with new options, for example `/mapreveal wall far sepia` or `/mapreveal wall y:64`. `/mapreveal wall` without options shows the wall's settings. Changing the zoom re-centers every map of the wall around the same origin, keeping their map IDs. Style, zoom, and depth queue a refresh automatically and survive restarts. Styled, depth-sliced, and Nether wall maps stay locked to preserve their pixels.

Use `/mapreveal wall refresh` for an immediate refresh of the wall you look at, or name it: `/mapreveal wall refresh <wall>`. Frames that are unloaded, removed, emptied, or contain a different map are skipped rather than repaired or overwritten.

### Markers, Labels, Locking, and Expansion

- `markers on` adds live player cursors to maps that currently contain those players.
- `label <text>` places a named region marker on the selected origin map; use `label off` to remove it.
- `locked on|off` controls the locked state of every managed map without disabling plugin refreshes.
- `/mapreveal wall expand` explicitly claims connected empty frames around a selected managed frame.
- `auto-expand on` lets a wall claim a newly placed adjacent empty frame. It remains opt-in so ordinary decoration is never changed unexpectedly.

## Map Styles

There are 10 styles: the standard palette plus nine alternatives. They work for held maps and walls. Each style grades all 61 Minecraft map colors and picks the closest color the map palette can display, keeping each pixel's shade.

| Style | Appearance |
|-------|------------|
| `normal` | Standard Minecraft map colors |
| `withered` | Faded, dusty, washed-out colors |
| `ender` | Void purple with pale end-stone highlights |
| `mystic` | Moonlit blue and violet tones |
| `nether` | Crimson and ember tones; water becomes lava |
| `sepia` | Antique parchment browns |
| `grayscale` | True black and white tones |
| `inverted` | Photographic negative, including inverted relief |
| `ocean` | Teal and sea-blue nautical tones |
| `autumn` | Orange and red foliage on golden fields, steel-blue water |

Any style other than `normal`, or any depth slice, is locked automatically after rendering. Normal maps remain able to update through ordinary Minecraft exploration unless `/mapreveal lock` is used. `theme` and `scheme` are accepted wherever `style` is.

## Commands

`/revealmap` and `/reveal` are aliases for `/mapreveal`. Commands are player-only. Options in `[zoom] [style] [y:<level>]` may be given in any order; `surface` selects the dimension default depth.

| Command | Description |
|---------|-------------|
| `/mapreveal hand [zoom] [style] [y:<level>]` | Render the held map. An empty map becomes a new map of your area; a different zoom makes a new map like a cartography table. |
| `/mapreveal wall [zoom] [style] [y:<level>] [name:<wall>]` | Look at an item-frame wall: create it, or change the managed wall you look at. Without options, show its settings. |
| `/mapreveal wall info\|refresh\|expand\|remove [wall]` | Act on the wall you look at, or on a named wall. |
| `/mapreveal wall refresh all` | Refresh every managed wall. |
| `/mapreveal wall set [wall] <setting> <value>` | Settings: `zoom`, `style`, `depth` (`Y` or `auto`), `interval` (minutes), `locked`, `markers`, `auto-expand` (`on`/`off`), `label` (`text` or `off`). |
| `/mapreveal wall list` | Show all walls. `/mapreveal walls` does the same. |
| `/mapreveal styles` | List styles and zoom levels. |
| `/mapreveal lock` | Lock the held map against normal exploration updates. |
| `/mapreveal help` | Show the in-game command summary. |

Examples:

```text
/mapreveal hand
/mapreveal hand far autumn
/mapreveal hand sepia y:64
/mapreveal wall near nether
/mapreveal wall max sepia name:atlas
/mapreveal wall set atlas interval 60
```

Older forms keep working: `/revealmap [depth] [scheme]`, `/revealmap reveal [depth] [theme]`, `/revealmap wall create <name> [scale]`, and `/revealmap wall set <name> theme <theme>`. In those older hand forms a bare number is still a Y-level; in `/mapreveal hand` a bare number from 0 to 4 is a zoom.

## Permissions

| Permission | Default | Description |
|------------|---------|-------------|
| `maprevealer.reveal` | Operators | Reveal or lock a filled map held in the main hand. |
| `maprevealer.wall.manage` | Operators | Create, configure, expand, refresh, and remove managed map walls. |

## Operational Notes

- Larger map scales sample positions farther apart but still render 16,384 pixels.
- Revealing terrain may load generated world chunks covered by the map, so test queue and chunk limits under normal server load before creating a very large wall.
- `far` and `max` maps (scales 3 and 4) can address thousands of terrain chunks. Managed walls support every zoom by default, and `max-chunks-per-map` provides a hard safety limit.
- The plugin uses Paper's public locking API. Persistent pixel-buffer access remains version-sensitive because Bukkit does not expose a public saved-map pixel writer; verify a test map after a major server implementation update.
- Progress and completion output include the map ID, zoom, style, depth, changed pixels, center, and elapsed time.

## Building From Source

Requirements: Java 17 or newer and Maven 3.6 or newer.

```bash
git clone https://github.com/Cobbleworks/Map-Revealer-Plugin.git
cd Map-Revealer-Plugin
mvn clean package
```

The compiled jar is written to `target/`.

## License

This project is licensed under the [MIT License](LICENSE).

## Screenshots

<table>
  <tr>
    <th>Sepia Theme in an Item Frame</th>
    <th>Grayscale Theme</th>
  </tr>
  <tr>
    <td><a href="images/screenshot-sepia-itemframe.png"><img src="images/screenshot-sepia-itemframe.png" alt="Sepia map displayed in an item frame" width="450"></a></td>
    <td><a href="images/screenshot-grayscale-theme.png"><img src="images/screenshot-grayscale-theme.png" alt="Grayscale map theme" width="450"></a></td>
  </tr>
  <tr>
    <th>Mystic Theme</th>
    <th>Autumn Theme</th>
  </tr>
  <tr>
    <td><a href="images/screenshot-mystic-theme.png"><img src="images/screenshot-mystic-theme.png" alt="Mystic map theme" width="450"></a></td>
    <td><a href="images/screenshot-autumn-theme.png"><img src="images/screenshot-autumn-theme.png" alt="Autumn map theme" width="450"></a></td>
  </tr>
  <tr>
    <th>Desert Reveal</th>
    <th>Nether Theme</th>
  </tr>
  <tr>
    <td><a href="images/screenshot-desert-reveal.png"><img src="images/screenshot-desert-reveal.png" alt="Revealed desert map" width="450"></a></td>
    <td><a href="images/screenshot-nether-map.png"><img src="images/screenshot-nether-map.png" alt="Nether map theme" width="450"></a></td>
  </tr>
</table>
