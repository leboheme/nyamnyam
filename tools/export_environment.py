#!/usr/bin/env python3
"""Export the neutral park panel kit from its editable Aseprite source."""

from pathlib import Path
import shutil

from actor_atlas import compile_actor_page

ROOT = Path(__file__).resolve().parents[1]
TAGS = {"bg", "solid", "platform", "slab", "frame", "light"}


def main():
    aseprite = shutil.which("aseprite")
    if aseprite is None:
        raise SystemExit("Aseprite must be available on PATH")
    page, image, count = compile_actor_page(
        aseprite, ROOT / "art_files/environment/panels/panels.aseprite",
        "environment.png", "ENV_", TAGS, 16)
    target = ROOT / "assets/data/game"
    (target / "environment.png").write_bytes(image)
    (target / "environment.atlas").write_text(page + "\n", encoding="utf-8")
    print(f"Exported {count} environment tiles")


if __name__ == "__main__":
    main()
