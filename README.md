# Nyam Nyam

Nyam Nyam is a LibGDX game with desktop and browser targets. `desktop` is the
development launcher. `html` builds a TeaVM runtime and a small Vite shell for
browser testing and distribution. The web canvas keeps a horizontal 800 × 480
aspect ratio and scales to fit its container.

See the [legacy campaign reference](docs/LEGACY_GAME_DESIGN.md) and the [revamp runtime and authoring contract](docs/REMAKE_DIRECTION.md).

## Requirements

- Java 17 or later as the Gradle runtime. The TeaVM Gradle plugin requires it.
- Node.js 20 or later and npm for the web shell.

## Build

Runtime assets in `assets/` and game authoring data in `design/game/` are
versioned. Editable art originals live outside Git, linked at `design/art/`:

```bash
ln -s "/path/to/Art/NyamNyam" design/art
```

Keep the iCloud folder downloaded when editing or exporting art. Cloning the
repository is enough to edit maps, compile areas and build the game from existing
art exports; these operations do not require the external art folder.

```bash
./gradlew :desktop:run
make compile
./gradlew core:compileJava
./gradlew build
make web-dev
make html-build
make html-serve
make html-zip
```

Make targets select Java 17 with macOS `java_home` when it is installed. On
other systems, or to choose a specific installation, set `JAVA17_HOME` before
running Make. Direct Gradle commands require Java 17+ in `JAVA_HOME` or `PATH`.

`make web-dev` prepares the TeaVM runtime and starts Vite on port 5174, next
to Mino's development server on port 5173. It binds to the local network so
the browser build can also be opened from another device.

The static site is written to `html/build/web/`. The ZIP distribution is
written to `html/build/distributions/nyamnyam-html.zip`.

Bitmap fonts are generated from the original screen TTF assets with:

```bash
./gradlew :desktop:generateBitmapFonts
```

The generated `.fnt` and `.png` files are checked in as runtime assets. This
keeps font rendering independent of native FreeType in the browser build.

## Aseprite exports

With `aseprite` on PATH, export editable game art without opening the export dialog:

```bash
make compile-assets
make compile-tiles
make compile-tiles THEME=rd
make compile-tilesets
make compile-tilesets TILESET=green_hill
```

`compile-assets` runs the existing character, creature, bubble and environment
exporters sequentially, then exports the layered tile themes and the manual Tiled sheets. The existing
exporters update the runtime files in `assets/data/game/`.

`compile-tiles` exports all `design/art/legacy/themes/<theme>/<theme>.aseprite`
sources, or just `THEME`. Each source has one 32×32 frame and piece layers grouped
under `base`, `border` and `collision`. Hidden piece layers are exported too.
It generates `tiles.png`, a LibGDX `tiles.atlas` and `tiles.json` with piece IDs,
families and coordinates in `assets/data/game/themes/<theme>/`. The generated theme index is loaded by
`MediaManager.GAME`; rooms choose their visual theme with `terrainTheme` (default `rd`).
Optional `catalog.json` beside the Aseprite defines `baseWeights` by layer ID.
See the [R&D art study](design/art/legacy/themes/rd/README.md).

`compile-tilesets` exports shared art sheets from the Aseprite sources in
`design/art/themes/<theme>/props.aseprite`, placing its PNG and external TSX in
`design/game/themes/<theme>/`. Each source combines terrain and decoration on a single sheet, with editable
layers `tiles` and `props`. The room compiler resolves TSX images and packages them for the authored visual
groups `bg_props` and `fg_props`; `collision` remains independent.
Optional `creatures.aseprite` in the art theme folder exports editor thumbnails to
`design/game/themes/<theme>/creatures.png`, preserving species metadata in the
versioned `creatures.tsx`.
See the [manual tileset workflow](design/art/references/tilesets/README.md).

`make compile-room` compiles all authored areas again. All seven `the_lobby`
rooms use the shared manual art tileset. To isolate one room temporarily, use
`make compile-room ROOM=1x1/intro`; rerun without `ROOM` to restore the full area.
`make compile-area AREA=the_lobby FORCE=1` recompiles one complete area.

Start new rooms from `design/game/rooms/templates/template_1x1.tmx` or
`template_1x2.tmx`; see the [room authoring steps](docs/REMAKE_DIRECTION.md#crear-una-room-desde-plantilla)
for destination paths, layers, objects and door slots.

The two authoring steps are independent:

1. `make compile-assets`: art in `design/art/` → PNG/TSX in `design/game/` and
   runtime atlases in `assets/`. It does not import Krita documents automatically.
2. `make compile-room`: TMX/TSX/PNG in `design/game/` → area packages and referenced
   textures in `assets/`, without accessing `design/art/`.

Room templates are in `design/game/rooms/templates/`. The versioned game tree
also preserves historical maps/tools in `design/game/legacy/`. The external art
folder contains actors, themes, references and compatibility art sources.
Environment themes export to `assets/data/game/environments/<theme>/` and are
selected per area in `AreaDefinition` (default `PARK`).
