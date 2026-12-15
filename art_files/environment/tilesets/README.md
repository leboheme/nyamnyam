# Shared manual tilesets

Shared art tilesets live in `art_files/stages/tilesets/`, each with one Aseprite,
PNG and external TSX. Every world can reference any shared tileset.
The map still has separate `tiles`, `props` and `collision` layers: terrain and
props use the same art tileset, while collision uses the shared technical palette.
Art does not declare physics.

World 01 currently uses [green_hill.aseprite](../../stages/tilesets/green_hill.aseprite)
and [green_hill.tsx](../../stages/tilesets/green_hill.tsx).
All seven rooms reference that single art tileset. The six other rooms were
migrated from their old material grids, preserving every physical face, content
object and connector; intro retains the user's painting. The compiler preserves
the painted visual cells and referenced images; the renderer draws terrain then
props. `make compile-room` compiles the complete world again. `ROOM=1x1/intro`
remains available as an explicit single-room preview.

```sh
make compile-tilesets
make compile-tilesets TILESET=green_hill
```

The exporter discovers shared Aseprite sources; there is no list of worlds or
themes in the script. It exports the entire canvas and regenerates the PNG/TSX beside the source.
Sources require a 32px-aligned canvas, one frame and two layers named `tiles` and
`props`, without tags, using Normal blending and full opacity. Hidden layers are
included. Place artwork in separate parts of the canvas so it does not overlap.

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
