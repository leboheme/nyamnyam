#!/usr/bin/env python3
"""Export animated projectile sources to the game atlas."""

from pathlib import Path
import shutil

from actor_atlas import compile_actor_page, replace_actor_page


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "design/art/actors/projectiles"
TARGET = ROOT / "assets/data/game"
ATLAS = TARGET / "game.atlas"


def main():
    aseprite = shutil.which("aseprite")
    if aseprite is None:
        raise SystemExit("Aseprite must be available on PATH")
    atlas = ATLAS.read_text(encoding="utf-8")
    exports = []
    for source in sorted(SOURCE.glob("*.aseprite")):
        name = f"projectile-{source.stem}.png"
        page, image, count = compile_actor_page(
            aseprite, source, name, f"PROJECTILE_{source.stem.upper()}_",
            {"flight", "impact"}, None)
        if f"\n{name}\n" in atlas:
            atlas = replace_actor_page(atlas, name, page)
        else:
            atlas = atlas.rstrip() + "\n\n" + page + "\n"
        exports.append((name, image, count))
    if not exports:
        raise SystemExit("No projectile sources found")
    for name, image, count in exports:
        (TARGET / name).write_bytes(image)
        print(f"Exported {name} with {count} frames")
    ATLAS.write_text(atlas.rstrip() + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
