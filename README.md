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

The game builds its runtime assets from the versioned exports in `design/export/`
and the Tiled sources in `design/game/`. Editable originals live outside Git,
linked at `design/art/`:

```bash
ln -s "/path/to/Art/NyamNyam" design/art
```

Keep the iCloud folder downloaded when editing or exporting art. Cloning the
repository is enough to edit maps, compile areas and build the game from existing
art exports. Run `make compile-assets` to recreate a missing `assets/` directory.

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

The generator reads the TTF files and writes the `.fnt` and `.png` files in
`design/export/data/`. Run `make compile-assets` to publish them. This
keeps font rendering independent of native FreeType in the browser build.

## Aseprite exports

### Collect Aseprite sheets

Save the PNG and JSON next to the original `.aseprite` under
`design/art/actors/`, `design/art/tilesets/` or `design/art/background/`, using the same basename. In **File → Export Sprite Sheet**,
use the same layout and output settings for all sheets.

- **Layout** — Horizontal, no constraints. Disable Merge Duplicates, Ignore Empty and Size=x2.
- **Sprite** — Sprite, Visible Layers, All Frames. Disable Split Tags.
  Enable Split Layers for `actors/` and disable it for `tilesets/` and `background/`.
- **Borders** — Set all padding and spacing to zero. Disable Trim Sprite, Trim Cels and Extrude.
- **Output** — Enable PNG and JSON Data, choose Array and include Layers, Tags and Slices.
  Keep the default item filename and tag name.

Before exporting an actor, make every layer needed by the renderer visible.
For static actors, use one named layer per piece. For animations, name each
sequence with a tag. Aseprite writes all frames of one layer before the next.
Tag ranges refer to the original timeline. For example, with four frames
per layer, frame 3 of the second layer is entry 7 in the exported array.
Tilesets preserve the Tiled grid. Save each background under
`design/art/background/<theme>/`, for example `park/forest.aseprite`. See [background selection](docs/REMAKE_DIRECTION.md#organización-de-fuentes-y-entorno-del-área).

From the repository root, export an actor and a tileset with

```bash
aseprite -b --split-layers design/art/actors/player/nyam.aseprite \
  --sheet design/art/actors/player/nyam.png \
  --data design/art/actors/player/nyam.json \
  --sheet-type horizontal --format json-array \
  --list-layers --list-tags --list-slices

aseprite -b design/art/tilesets/park/props.aseprite \
  --sheet design/art/tilesets/park/props.png \
  --data design/art/tilesets/park/props.json \
  --sheet-type horizontal --format json-array \
  --list-layers --list-tags --list-slices

make export-assets
```

`make export-assets` uses Python 3 to collect every complete pair recursively.
It validates the sheets, replaces the matching files under `design/export/` and
removes the collected copies beside the originals. Actor sheets go directly into
`design/export/actors/`. Tilesets retain their paths under `design/export/tilesets/`.
Backgrounds retain their paths under `design/export/background/`.
For example, Nyam produces `design/export/actors/nyam.png` and `nyam.json`.
Keep basenames unique across actors. The collector skips `files/`, `backups/`
and sources ending in `_old.aseprite`. Track both files in Git. Sources with neither
output are skipped. A missing partner or invalid sheet stops collection before
any files move. This step requires the local art folder and works without Aseprite.

### Preview actor atlas

Run the [actor key preview](docs/REMAKE_DIRECTION.md#claves-del-atlas-de-actores)
with Java 17 and the Gradle dependencies cached locally. It reads the versioned
exports and writes `desktop/build/actor-atlas/actors.atlas` and its PNG pages.

```bash
./gradlew --offline :desktop:previewActorAtlas -Pactors=fire,electric_panel,glass
```

Omit `-Pactors` to check all actor sheets for duplicate keys. The full asset
build uses this same task with all sheets.

### Build runtime assets

After exporting sheets in Aseprite or editing rooms in Tiled, run

```bash
make compile-assets
```

This collects pending exports when `design/art/` is available. It builds the
actor and theme atlases, publishes backgrounds and compiles all areas. Tiled
and the compiler read the same images from `design/export/`. The build stages
the outputs before publishing to `assets/`. It can start with an empty
`assets/` directory using Python 3, Java 17 and a local Gradle cache.
See the [compilation contract](docs/REMAKE_DIRECTION.md#organización-de-fuentes-y-entorno-del-área).

The ready-to-use screens, sounds, fonts, translations, shared atlas pages
and terrain compatibility catalog live in `design/export/data/`. The build
copies them to `assets/data/` unchanged before adding generated content. Edit
these files in `design/export/data/`, not their runtime copies in `assets/data/`:
the next asset compilation overwrites the runtime copies. In particular,
translation bundles are `design/export/data/i18n/literals*.properties`.

For a new Tiled catalog, save the TSX as `design/game/themes/<theme>_<name>.tsx` and
select the PNG in `design/export/tilesets/<theme>/`. The compiler uses
the TSX image reference to identify the sheet. See the [Tiled authoring contract](docs/REMAKE_DIRECTION.md#tilesets-pintados-en-tiled).

Sheets have one frame and a canvas aligned to 32px cells. Layer names, groups,
opacity and blending are unrestricted: Aseprite composes the visible document,
excluding hidden guides/references. Export preserves the full canvas. Keep the image dimensions and tile IDs in sync with the TSX, including species
associations in `green_hill_creatures.tsx`.
The room compiler resolves the versioned TSX images and packages them for
`bg_props` and `fg_props`. Collision is independent.

`make compile-room` compiles all authored areas again. All 12 `the_lobby`
rooms use the shared manual art tileset. To isolate one room temporarily, use
`make compile-room ROOM=intro/1x1/intro`; rerun without `ROOM` to restore the full area.
`make compile-area AREA=the_lobby FORCE=1` recompiles one complete area.

Start new rooms from `design/game/rooms/templates/template_1x1.tmx` or
`template_1x2.tmx`; see the [room authoring steps](docs/REMAKE_DIRECTION.md#crear-una-room-desde-plantilla)
for destination paths, layers, objects and door slots.

Room templates are in `design/game/rooms/templates/`. The versioned game tree
also preserves historical maps/tools in `design/game/legacy/`. The external art
folder contains actors, tilesets, background, references and compatibility art sources.
See [theme selection and fallback](docs/REMAKE_DIRECTION.md#organización-de-fuentes-y-entorno-del-área).
