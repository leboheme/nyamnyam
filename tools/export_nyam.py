#!/usr/bin/env python3
"""Export Nyam's editable Aseprite source and refresh its game atlas page."""

from pathlib import Path
import shutil

from actor_atlas import compile_actor_page, replace_actor_page


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "art_files/actors/nyam/nyam.aseprite"
ATLAS = ROOT / "assets/data/game/game.atlas"
TAGS = {"idle", "run", "jump", "fall", "dead", "fire", "eat", "hurt",
        "crouch", "crawl", "side", "top", "bottom"}


def main():
    aseprite = shutil.which("aseprite")
    if aseprite is None:
        raise SystemExit("Aseprite must be available on PATH")

    page, image, count = compile_actor_page(aseprite, SOURCE, "nyam.png", "PLAYER_NYAM_", TAGS, 36)
    atlas = replace_actor_page(ATLAS.read_text(encoding="utf-8"), "nyam.png", page)
    (ROOT / "assets/data/game/nyam.png").write_bytes(image)
    ATLAS.write_text(atlas, encoding="utf-8")
    print(f"Exported {count} frames and {len(TAGS)} animations")


if __name__ == "__main__":
    main()
