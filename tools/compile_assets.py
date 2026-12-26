#!/usr/bin/env python3
"""Publish the actor atlas and compiled areas together after validating both."""

import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile


ROOT = Path(__file__).resolve().parents[1]
GAME = Path("assets/data/game")
PREVIEW = ROOT / "desktop/build/actor-atlas"


def stage_atlas(stage):
    # These pages contain the existing food, effects and compatibility sprites.
    original = (ROOT / GAME / "game.atlas").read_text(encoding="utf-8")
    pages = original.strip().split("\n\n")
    base = [page for page in pages if page.splitlines()[0] in {"game.png", "walker.png", "hopper.png"}]
    if len(base) != 3:
        raise ValueError("Missing shared pages in game.atlas")
    for page in (PREVIEW / "actors.atlas").read_text(encoding="utf-8").strip().split("\n\n"):
        image, regions = page.split("\n", 1)
        destination = stage / GAME / "actors" / image
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(PREVIEW / image, destination)
        base.append("actors/" + image + "\n" + regions)
    (stage / GAME / "game.atlas").write_text("\n\n".join(base) + "\n", encoding="utf-8")


def stage_areas(stage):
    for path in ("design/game", "core/src"):
        shutil.copytree(ROOT / path, stage / path)
    (stage / "tools").mkdir()
    for script in ("compile_area.py", "compile_stage.py"):
        shutil.copyfile(ROOT / "tools" / script, stage / "tools" / script)
    # Existing TSX files own the tile IDs. Refresh the matching images before reading the rooms.
    themes = stage / "design/game/themes"
    for tileset in themes.glob("*/*.tsx"):
        theme = tileset.parent.name
        sheet = tileset.stem.removeprefix(theme + "_")
        source = ROOT / "design/export/themes" / theme / (sheet + ".png")
        if source.is_file():
            shutil.copyfile(source, tileset.with_suffix(".png"))
    for background in themes.glob("*/background/*.png"):
        source = ROOT / "design/export/themes" / background.parent.parent.name / background.name
        if source.is_file():
            shutil.copyfile(source, background)
    subprocess.run([sys.executable, "tools/compile_area.py", "--all", "--force"], cwd=stage, check=True)


def publish(stage):
    outputs = [
        *(stage / GAME / "actors").glob("*.png"),
        *(stage / "design/game/themes").rglob("*.png"),
        *(stage / "assets/data/areas/tilesets").glob("*.png"),
        *(stage / "assets/data/areas").glob("*.json"),
        stage / GAME / "game.atlas",
    ]
    for source in outputs:
        target = ROOT / source.relative_to(stage)
        if target.is_file() and target.read_bytes() == source.read_bytes():
            continue
        target.parent.mkdir(parents=True, exist_ok=True)
        os.replace(source, target)


def main():
    build = ROOT / "build"
    build.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="compile-assets-", dir=build) as temporary:
        stage = Path(temporary)
        stage_atlas(stage)
        stage_areas(stage)
        publish(stage)
    print("Compiled game.atlas and all areas")


if __name__ == "__main__":
    main()
