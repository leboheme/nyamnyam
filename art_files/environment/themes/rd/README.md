# R&D — 16×16 art study

Visual prototype only. Not exported to the game, and not a runtime catalog contract.

`rd.aseprite` contains one frame and 35 piece layers on a 16×16 canvas, without tags.
The layers are grouped into `base`, `border` and `collision`. Initially only
`base_plain`, `border_0` and `collision_0` are visible; toggle individual piece
layers to inspect or combine them without stacking every variant at once.
The grid is the existing 0.5 m terrain cell, at 32 px/m.

To export the edited layers without regenerating or overwriting this source, use
`make compile-tiles THEME=rd`. Outputs go to `build/art/themes/rd/`; the build
entry points and output contract are documented in the root [README](../../../../README.md#aseprite-exports).

| Piece layers | Meaning |
| --- | --- |
| `base_plain`, `base_bolts`, `base_hatch`, `base_vent` | Shared-edge thematic fill; no perimeter frame |
| `border_0` … `border_15` | Thin decorative outline; top=1, right=2, bottom=4, left=8 |
| `border_inner_nw/ne/se/sw` | Concave decorative corner studies |
| `collision_0` … `collision_7` | Strong physical remnant; top=1, left=2, right=4 |
| `collision_top_end_left/right`, `collision_top_isolated` | Shaped top-cap terminals |

Border and collision masks deliberately have different bit assignments in this
art study. Their eventual runtime representation has not been agreed yet.
There is no bottom collision artwork. A bottom decorative outline is available.

`assembly.aseprite` is a separate layered review canvas, not another theme source.
It shows a top-only platform, a two-sided wall, an L-shaped joint and a purely
decorative mass. Example base frequencies are 80% plain, 9% bolts, 6% hatch and
5% vent, with a fixed local seed. These are sample weights for visual review.
`assembly-16.png` is native size; `assembly-4x.png` is a nearest-neighbor enlargement.
`pieces-16.png` and `pieces-4x.png` show the isolated components by family.

The approved ImageGen concept is preserved in `reference/tiles-concept.png`.
`import-concept.lua` records the crops, reduction, shared substrate edge treatment
and assembly. Rebuild from the repository root with:

```sh
aseprite --batch --script art_files/environment/themes/rd/import-concept.lua
```

Rebuilding overwrites this art study. Once hand editing starts, the Aseprite file
is authoritative; do not rebuild without preserving those edits.
The generated concept was cropped and reduced in Aseprite. Fine outlines and
combined physical masks are composed from those source strips. Pixel alignment,
terminal continuity and decorative corner quality remain subject to visual review.
