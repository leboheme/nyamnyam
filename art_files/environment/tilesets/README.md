# Shared manual tilesets

Each shared catalog lives in `art_files/stages/tilesets/<theme>/`:
`props.aseprite`, `props.png`, `props.tsx` for terrain and decorations, and optional
`creatures.aseprite`, `creatures.png`, `creatures.tsx` for editor thumbnails.
Any world can reference any catalog. The current source is
[green_hill/props.aseprite](../../stages/tilesets/green_hill/props.aseprite).

Rooms compose arbitrary ordered tile layers inside `bg_props` and `fg_props`,
behind and in front of actors. Physics stays in the root `collision` layer.
See the [authoring contract](../../../docs/REMAKE_DIRECTION.md#tilesets-pintados-en-tiled).

```sh
make compile-tilesets
make compile-tilesets TILESET=green_hill
```

The exporter discovers `*/props.aseprite` sources; there is no list of worlds or
themes in the script. It exports the entire canvas and regenerates the PNG/TSX beside the source.
Sources require a 32px-aligned canvas, one frame and two layers named `tiles` and
`props`, without tags, using Normal blending and full opacity. Hidden layers are
included. Place artwork in separate parts of the canvas so it does not overlap.

If `creatures.aseprite` exists, the same command exports its one-frame, 32px-aligned
canvas and preserves per-tile species metadata in the existing `creatures.tsx`.
Keep its columns and tile IDs stable. These thumbnails are editor-only; the current
Green Hill sheet uses the six supported creatures and retains their previous IDs.

The active sheet is the user's compact Earm-derived artwork, imported unchanged
at 160×160 pixels, subsequently enlarged exactly 2× for 64 px/m:
the active canvas is 320×320 pixels, with 10×10 cells of 32px. Terrain and props occupy separate areas
of one PNG and retain exactly the positions in the supplied image. The source
Aseprite separates these areas into `tiles` and `props` layers. The original
user-supplied PNG is preserved in
[earm/reference/user-sheet.png](earm/reference/user-sheet.png).

The earlier generated Green Hill sheet is preserved in `green_hill/archive/`,
and the unused pattern proposal remains in `green_hill/refinement/`. Neither is
exported by the active world command. Existing painted room cells need review
when migrating from the previous 8-column sheet to this 10-column sheet.

Keep the sheet width and existing piece positions stable when adding artwork:
Tiled IDs depend on the column count and each piece's coordinates. Append rows or
use the reserved cells; moving pieces requires remapping existing maps.

The R&D source remains in [rd/r&d.aseprite](rd/r&d.aseprite) as an unused art
study, outside the world exporter. The active sheet's proportions and pixels
were verified during Aseprite import. The later density migration enlarges
the active source exactly 2×, without redrawing or changing tile IDs.
