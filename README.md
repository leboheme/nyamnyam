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

Runtime assets in `assets/` are versioned; editable sources in `art_files` are
local and ignored by Git. To edit or export art and rooms, link your source folder
at the repository root before running the authoring commands:

```bash
ln -s "/path/to/Art/NyamNyam" art_files
```

Keep the complete source tree together so Tiled's relative references remain valid.
On iCloud Drive, keep the folder downloaded for offline editing and exports.
Building the game from existing runtime assets does not require the source folder.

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

`compile-tiles` exports all `art_files/legacy/themes/<theme>/<theme>.aseprite`
sources, or just `THEME`. Each source has one 32×32 frame and piece layers grouped
under `base`, `border` and `collision`. Hidden piece layers are exported too.
It generates `tiles.png`, a LibGDX `tiles.atlas` and `tiles.json` with piece IDs,
families and coordinates in `assets/data/game/themes/<theme>/`. The generated theme index is loaded by
`MediaManager.GAME`; rooms choose their visual theme with `terrainTheme` (default `rd`).
Optional `catalog.json` beside the Aseprite defines `baseWeights` by layer ID.
See the [R&D art study](art_files/legacy/themes/rd/README.md).

`compile-tilesets` exports shared art sheets from the Aseprite sources in
`art_files/themes/<theme>/props.aseprite`, placing its PNG and external TSX beside
it. Each source combines terrain and decoration on a single sheet, with editable
layers `tiles` and `props`. The room compiler resolves TSX images and packages them for the authored visual
groups `bg_props` and `fg_props`; `collision` remains independent.
Optional `creatures.aseprite` in the same folder exports editor thumbnails while
preserving species metadata in `creatures.tsx`.
See the [manual tileset workflow](art_files/references/tilesets/README.md).

`make compile-room` compiles all authored worlds again. All seven `world_01`
rooms use the shared manual art tileset. To isolate one room temporarily, use
`make compile-room ROOM=1x1/intro`; rerun without `ROOM` to restore the full world.
`make compile-world WORLD=world_01 FORCE=1` recompiles one complete world.

Start new rooms from `art_files/rooms/templates/template_1x1.tmx` or
`template_1x2.tmx`; see the [room authoring steps](docs/REMAKE_DIRECTION.md#crear-una-room-desde-plantilla)
for destination paths, layers, objects and door slots.

The external art tree uses `actors/`, `themes/`, `rooms/`, `references/` and
`legacy/`. Room templates are in `art_files/rooms/templates/`; theme art lives in
`art_files/themes/<theme>/`. Environment themes export to
`assets/data/game/environments/<theme>/` and are selected per world in
`WorldDefinition` (default `PARK`).
