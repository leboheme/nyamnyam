# Compact Earm terrain and decoration

The active world source is `art_files/stages/tilesets/green_hill/props.aseprite`.
The filename is retained so the existing external TSX reference in intro remains
valid. The art is the user's supplied 160×160 sheet derived from Earm, not the
previous generated Green Hill artwork.

`reference/user-sheet.png` preserves the supplied image exactly. It was imported
in Aseprite without resizing or changing pixels. The two editor layers separate
terrain and props in the same canvas. `make compile-tilesets TILESET=green_hill`
exports one PNG and one TSX with 32×32 cells and 10 columns. The later
64 px/m migration enlarges the active source exactly 2× to 320×320; the original
reference image remains unchanged.

The source image's patterns can be selected as multi-cell regions in Tiled.
The palette carries no physics. Any diagonal terrain shapes are visual;
collision remains authored independently with the existing TOP/LEFT/RIGHT faces.
