#!/usr/bin/env python3
"""Export creature sources and their trapped poses into the game atlas."""

from pathlib import Path
import shutil

from actor_atlas import compile_actor_page, replace_actor_page


ROOT = Path(__file__).resolve().parents[1]
ATLAS = ROOT / "assets/data/game/game.atlas"
COMMON = {"idle", "walk", "hurt", "dead", "trapped"}
SPECIES = {
    "walker": COMMON | {"rush"},
    "walker_b": COMMON | {"warn", "charge", "recover"},
    "walker_x": COMMON | {"warn", "charge", "recover"},
    "hopper": COMMON | {"rise", "fall", "warn", "recover"},
    "boof": COMMON | {"rush"},
    "dummy": COMMON,
    "foll": COMMON | {"warn", "fire"},
    "fly_black": {"idle", "hurt", "dead", "trapped"},
    "fly_green": {"idle", "hurt", "dead", "trapped"},
    "fly_red": {"idle", "hurt", "dead", "trapped", "warn", "charge"},
    "banqui": {"idle", "recover", "rise", "fall", "hurt", "dead", "trapped"},
}


def main():
    aseprite = shutil.which("aseprite")
    if aseprite is None:
        raise SystemExit("Aseprite must be available on PATH")
    atlas = ATLAS.read_text(encoding="utf-8")
    exports = []
    for species, animations in SPECIES.items():
        source = ROOT / "design/art/actors/creatures" / (species + ".aseprite")
        name = "creature-" + species + ".png"
        page, image, count = compile_actor_page(aseprite, source, name,
                                               "CREATURE_" + species.upper() + "_",
                                               animations, None, trim_animations={"trapped"})
        atlas = replace_actor_page(atlas, name, page)
        exports.append((name, image, count))

    # Validate every species before replacing any existing runtime asset.
    for name, image, count in exports:
        (ROOT / "assets/data/game" / name).write_bytes(image)
        print(f"Exported {name} with {count} frames")
    ATLAS.write_text(atlas, encoding="utf-8")


if __name__ == "__main__":
    main()
