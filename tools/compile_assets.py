#!/usr/bin/env python3
"""Publish the actor atlas and compiled areas together after validating both."""

import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

from compile_stage import background_key, prune_visual_images, tileset_image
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


def stage_backgrounds(stage):
    output = stage / GAME / "backgrounds"
    output.mkdir(parents=True, exist_ok=True)
    origins = {}
    for sheet in sorted((EXPORT / "background").rglob("*.json")):
        image = sheet.with_suffix(".png")
        key = background_key(image)
        if key in origins:
            raise ValueError(f"Duplicate background key {key}: {origins[key]} and {sheet}")
        origins[key] = sheet
        if len(validate_sheet(image, sheet)["frames"]) != 1:
            raise ValueError(f"{sheet}: expected a single background frame")
        shutil.copyfile(image, output / (key + ".png"))


def stage_tilesets(stage):
    output = stage / GAME / "themes"
    catalog_paths = list((ROOT / "design/game/themes").glob("*.tsx"))
    catalog_paths.append(ROOT / "design/game/rooms/tools/room-creatures.tsx")
    catalogs = {tileset_image(tsx, ET.parse(tsx).getroot()) for tsx in sorted(catalog_paths)}
    for theme in sorted((EXPORT / "tilesets").iterdir()):
        if not theme.is_dir():
            continue
        pages = []
        origins = {}
        for sheet in sorted(theme.rglob("*.json")):
            image = sheet.with_suffix(".png")
            is_room_tiles = image.name == "tiles.png" and image.parent == theme
            if image in catalogs and not is_room_tiles:
                continue
            data = validate_sheet(image, sheet)
            relative = Path(theme.name) / "tileset" / image.relative_to(theme)
            size = data["meta"]["size"]
            page = [relative.as_posix(), f"size: {size['w']},{size['h']}",
                    "format: RGBA8888", "filter: Nearest,Nearest", "repeat: none"]
            regions = theme_regions(sheet, data)
            if is_room_tiles:
                regions = ((name, [rect]) for name, rect in (
                    [(f"ENV_ROOM_SOLID_{i}", {"x": (i % 4) * 32, "y": (i // 4) * 32, "w": 32, "h": 32}) for i in range(16)]
                    + [(f"ENV_ROOM_BASE_{i}", {"x": (4 + i) * 32, "y": 0, "w": 32, "h": 32}) for i in range(4)]
                    + [(f"ENV_ROOM_SOFT_{name}", {"x": (4 + i) * 32, "y": 32, "w": 32, "h": 32}) for i, name in enumerate(("SINGLE", "LEFT", "MIDDLE", "RIGHT"))]
                    + [(f"ENV_ROOM_INNER_CORNER_{name}", {"x": (4 + i) * 32, "y": 64, "w": 32, "h": 32})
                       for i, name in enumerate(("TL", "TR", "BL", "BR"))]))
            for name, frames in regions:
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
            destination = output / relative
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(image, destination)
            pages.append("\n".join(page))
        if pages:
            (output / (theme.name + ".atlas")).write_text("\n\n".join(pages) + "\n", encoding="utf-8")


def stage_areas(stage):
    for path in ("design/game", "design/export/tilesets", "design/export/background", "core/src"):
        shutil.copytree(ROOT / path, stage / path)
    (stage / "tools").mkdir()
    for script in ("compile_area.py", "compile_stage.py", "export_assets.py"):
        shutil.copyfile(ROOT / "tools" / script, stage / "tools" / script)
    subprocess.run([sys.executable, "tools/compile_area.py", "--all", "--force"], cwd=stage, check=True)
    stage_tilesets(stage)
    stage_backgrounds(stage)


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
    prune_visual_images()
    print("Compiled game.atlas and all areas")


if __name__ == "__main__":
    main()
