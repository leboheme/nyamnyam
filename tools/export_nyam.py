#!/usr/bin/env python3
"""Export Nyam's editable Aseprite source and refresh its game atlas page."""

from pathlib import Path
import shutil

from actor_atlas import compile_actor_page, replace_actor_page


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "design/art/actors/nyam/nyam.aseprite"
ATLAS = ROOT / "assets/data/game/game.atlas"
TAGS = {"idle", "run", "jump", "fall", "dead", "fire", "eat", "hurt",
        "crouch", "crawl", "side", "top", "bottom"}


def main():
    aseprite = shutil.which("aseprite")
    if aseprite is None:
        raise SystemExit("Aseprite must be available on PATH")

    page, image, count = compile_actor_page(aseprite, SOURCE, "nyam.png", "PLAYER_NYAM_", TAGS, None)
    beam, beam_image, _ = compile_actor_page(
        aseprite, ROOT / "design/art/actors/nyam/beam.aseprite", "nyam-beam.png",
        "NYAM_BEAM_", {"flight", "impact"}, None)
    atlas = replace_actor_page(ATLAS.read_text(encoding="utf-8"), "nyam.png", page)
    atlas = replace_actor_page(atlas, "nyam-beam.png", beam)
    (ROOT / "assets/data/game/nyam.png").write_bytes(image)
    (ROOT / "assets/data/game/nyam-beam.png").write_bytes(beam_image)
    ATLAS.write_text(atlas, encoding="utf-8")
    print(f"Exported {count} frames and {len(TAGS)} animations")


if __name__ == "__main__":
    main()
