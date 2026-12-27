#!/usr/bin/env python3
"""Publish the actor atlas and compiled areas together after validating both."""

import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

from compile_stage import tileset_image
from export_assets import validate_sheet


ROOT = Path(__file__).resolve().parents[1]
GAME = Path("assets/data/game")
EXPORT = ROOT / "design/export"
PREVIEW = ROOT / "desktop/build/actor-atlas"


def stage_atlas(stage):
    target = stage / GAME / "game.atlas"
    base = [target.read_text(encoding="utf-8").strip()]
    for page in (PREVIEW / "actors.atlas").read_text(encoding="utf-8").strip().split("\n\n"):
        image, regions = page.split("\n", 1)
        destination = stage / GAME / "actors" / image
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(PREVIEW / image, destination)
        base.append("actors/" + image + "\n" + regions)
    target.write_text("\n\n".join(base) + "\n", encoding="utf-8")


def theme_regions(sheet, data):
    meta = data["meta"]
    frames = data["frames"]
    for item in meta["slices"]:
        keys = item["keys"]
        if len(keys) != 1 or keys[0]["frame"] != 0:
            raise ValueError(f"{sheet}: expected a static slice for {item['name']}")
        yield item["name"], [keys[0]["bounds"]]
    for tag in meta["frameTags"]:
        yield tag["name"], [frame["frame"] for frame in frames[tag["from"]:tag["to"] + 1]]
    if not meta["slices"] and not meta["frameTags"]:
        yield sheet.stem, [frame["frame"] for frame in frames]


def stage_themes(stage):
    output = stage / GAME / "themes"
    catalogs = {tileset_image(tsx, ET.parse(tsx).getroot())
                for tsx in sorted((ROOT / "design/game/themes").rglob("*.tsx"))}
    backgrounds = {}
    for theme in sorted((EXPORT / "themes").iterdir()):
        if not theme.is_dir():
            continue
        pages = []
        origins = {}
        for sheet in sorted(theme.rglob("*.json")):
            image = sheet.with_suffix(".png")
            if image in catalogs:
                continue
            data = validate_sheet(image, sheet)
            relative = image.relative_to(theme)
            if relative.parts[0] == "background":
                key = sheet.stem
                if not re.fullmatch(r"bg_[a-z0-9_]+", key):
                    raise ValueError(f"{sheet}: expected a background name starting with bg_ in snake_case")
                if key in backgrounds:
                    raise ValueError(f"Duplicate background {key}: {backgrounds[key]} and {sheet}")
                if len(data["frames"]) != 1:
                    raise ValueError(f"{sheet}: expected a single background frame")
                backgrounds[key] = sheet
                destination = stage / GAME / "backgrounds" / image.name
                destination.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(image, destination)
                continue
            if relative.parts[0] != "tileset":
                raise ValueError(f"{sheet}: expected a sheet in tileset/ or background/")
            size = data["meta"]["size"]
            page = [image.relative_to(EXPORT / "themes").as_posix(), f"size: {size['w']},{size['h']}",
                    "format: RGBA8888", "filter: Nearest,Nearest", "repeat: none"]
            for name, frames in theme_regions(sheet, data):
                key = name.upper().replace(" ", "_")
                if key in origins:
                    raise ValueError(f"Duplicate key {key}: {origins[key]} and {sheet}")
                origins[key] = sheet
                for index, rect in enumerate(frames):
                    x, y, w, h = (rect[k] for k in ("x", "y", "w", "h"))
                    if min(x, y) < 0 or min(w, h) <= 0 or x + w > size["w"] or y + h > size["h"]:
                        raise ValueError(f"{sheet}: region {key} outside the PNG")
                    page.extend([key, "  rotate: false", f"  xy: {x}, {y}", f"  size: {w}, {h}",
                                 f"  orig: {w}, {h}", "  offset: 0, 0", f"  index: {index}"])
            destination = output / theme.name / relative
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(image, destination)
            pages.append("\n".join(page))
        if pages:
            (output / (theme.name + ".atlas")).write_text("\n\n".join(pages) + "\n", encoding="utf-8")


def stage_areas(stage):
    for path in ("design/game", "design/export/themes", "core/src"):
        shutil.copytree(ROOT / path, stage / path)
    (stage / "tools").mkdir()
    for script in ("compile_area.py", "compile_stage.py", "export_assets.py"):
        shutil.copyfile(ROOT / "tools" / script, stage / "tools" / script)
    subprocess.run([sys.executable, "tools/compile_area.py", "--all", "--force"], cwd=stage, check=True)
    stage_themes(stage)


def publish(stage):
    for source in (stage / "assets").rglob("*"):
        if not source.is_file():
            continue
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
        shutil.copytree(EXPORT / "data", stage / "assets/data")
        stage_atlas(stage)
        stage_areas(stage)
        publish(stage)
    print("Compiled game.atlas and all areas")


if __name__ == "__main__":
    main()
