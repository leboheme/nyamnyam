#!/usr/bin/env python3
"""Export the bubble lifecycle and pressure animations from Aseprite."""

from pathlib import Path
import shutil

from actor_atlas import compile_actor_page, replace_actor_page


ROOT = Path(__file__).resolve().parents[1]
ANIMATIONS = {"cold", "warm", "hot", "pressed", "burst", "expire"}


def main():
    aseprite = shutil.which("aseprite")
    if aseprite is None:
        raise SystemExit("Aseprite must be available on PATH")
    page, image, count = compile_actor_page(aseprite, ROOT / "design/art/actors/bubbles/bubbles.aseprite",
                                           "bubbles.png", "BUBBLE_", ANIMATIONS, None)
    path = ROOT / "assets/data/game/game.atlas"
    atlas = replace_actor_page(path.read_text(encoding="utf-8"), "bubbles.png", page)
    (ROOT / "assets/data/game/bubbles.png").write_bytes(image)
    path.write_text(atlas, encoding="utf-8")
    print(f"Exported {count} bubble frames")


if __name__ == "__main__":
    main()
