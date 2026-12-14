# Green Hill — premade pattern study

Candidate artwork, not yet installed in the world. The active sheet and painted
intro map remain unchanged while the candidate is reviewed.

`green_hill-patterns.aseprite` is a single 128×320 sheet with `tiles` and `props`
layers. It keeps eight columns and preserves the original 48 cell positions.
The original terrain cells receive matching replacement art; the original props
remain in place. New patterns and resized props are appended below, so accepting
this candidate does not require remapping existing GIDs.

Select these rectangular areas from the candidate palette to stamp whole patterns.
Coordinates below are in 16px cells, starting at the upper-left:

| Pattern | X | Y | Width | Height |
| --- | ---: | ---: | ---: | ---: |
| Grassy block | 0 | 6 | 4 | 3 |
| Alternate block | 4 | 6 | 4 | 3 |
| Long platform | 0 | 9 | 4 | 1 |
| Short platform | 4 | 9 | 2 | 1 |
| Stepping stones | 6 / 7 | 9 | 1 | 1 |
| Step / L shape | 0 | 10 | 4 | 4 |
| Column | 4 | 10 | 2 | 4 |
| Alternate column | 6 | 10 | 2 | 4 |
| Palm | 0 | 14 | 3 | 4 |
| Shrub | 3 | 14 | 3 | 2 |
| Sunflower | 6 | 14 | 1 | 2 |
| Red flower | 7 | 14 | 1 | 2 |
| Rock | 3 | 16 | 2 | 1 |
| Grass | 5 | 16 | 2 | 1 |
| Fern | 3 | 17 | 2 | 2 |
| Sign | 5 | 17 | 2 | 2 |

One cell still means 0.5m. The palm is 48×64px (1.5×2m), versus Nyam's 27px visual
height. Grass caps and terrain outlines use larger shapes to remain legible.
The grid is for slicing only: there are no internal frame lines in the artwork.

`green_hill-patterns.tsx` can be opened as an external tileset for review. Do not
add it alongside the active tileset if the aim is to replace it; validate the art
first, then promote the candidate using the existing tile positions.

`patterns-source.png` is the generated original. Cropping/reduction and assembly
were done in Aseprite. Existing generated Green Hill props were recropped from
their high-resolution source at the new sizes. The candidate is an art study;
collision masks remain authored independently and no ramps are introduced.

`import-patterns.lua` documents the source crops, grid normalization and prop
cleanup. It rebuilds this candidate only, preserving the active world source.
Once the candidate is hand-edited, its Aseprite becomes authoritative; rebuilding
would overwrite those edits.
