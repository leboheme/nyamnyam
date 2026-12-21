#!/usr/bin/env python3
"""Export the soda pickup, HUD icon and fuse poses from the same Aseprite source."""

from pathlib import Path
import shutil

from actor_atlas import compile_actor_page, replace_actor_page


ROOT = Path(__file__).resolve().parents[1]
ANIMATIONS = {"hud", "pickup", "shake", "pressure"}


def main():
    aseprite = shutil.which("aseprite")
    if aseprite is None:
        raise SystemExit("Aseprite must be available on PATH")
    page, image, count = compile_actor_page(aseprite, ROOT / "design/art/actors/soda/soda.aseprite",
                                           "soda.png", "SODA_", ANIMATIONS, 32)
    target = ROOT / "assets/data/game"
    path = target / "game.atlas"
    atlas = path.read_text(encoding="utf-8")
    if "\nsoda.png\n" in atlas:
        atlas = replace_actor_page(atlas, "soda.png", page)
    else:
        atlas = atlas.rstrip() + "\n\n" + page + "\n"
    (target / "soda.png").write_bytes(image)
    path.write_text(atlas, encoding="utf-8")
    print(f"Exported {count} soda frames")


if __name__ == "__main__":
    main()
