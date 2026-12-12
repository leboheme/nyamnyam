#!/usr/bin/env python3
"""Export creature sources and their trapped poses into the game atlas."""

from pathlib import Path
import shutil

from actor_atlas import compile_actor_page, replace_actor_page


ROOT = Path(__file__).resolve().parents[1]
ATLAS = ROOT / "assets/data/game/game.atlas"
COMMON = {"idle", "walk", "hurt", "dead", "trapped"}
SPECIES = {
    "walker": (32, COMMON | {"rush"}),
    "walker_b": (32, COMMON | {"warn", "charge", "recover"}),
    "walker_x": (32, COMMON | {"warn", "charge", "recover"}),
    "hopper": (40, COMMON | {"rush", "rise", "fall", "warn", "charge", "recover"}),
    "boof": (52, COMMON | {"rush", "rise", "fall"}),
    "dummy": ((22, 48), COMMON),
}


def main():
    aseprite = shutil.which("aseprite")
    if aseprite is None:
        raise SystemExit("Aseprite must be available on PATH")
    atlas = ATLAS.read_text(encoding="utf-8")
    exports = []
    for species, (canvas, animations) in SPECIES.items():
        source = ROOT / "art_files/actors/creatures" / (species + ".aseprite")
        name = "creature-" + species + ".png"
        page, image, count = compile_actor_page(aseprite, source, name,
                                               "CREATURE_" + species.upper() + "_",
                                               animations, canvas, trim_animations={"trapped"})
        atlas = replace_actor_page(atlas, name, page)
        exports.append((name, image, count))

    # Validate every species before replacing any existing runtime asset.
    for name, image, count in exports:
        (ROOT / "assets/data/game" / name).write_bytes(image)
        print(f"Exported {name} with {count} frames")
    ATLAS.write_text(atlas, encoding="utf-8")


if __name__ == "__main__":
    main()
