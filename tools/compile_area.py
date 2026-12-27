#!/usr/bin/env python3
"""Compile a area's authored TMX rooms into one self-contained JSON asset."""

import argparse
import json
import re
import xml.etree.ElementTree as ET

from compile_stage import (DESIGN_DIR, JAVA_SOURCE, ROOT, AREA_ROOM_HEIGHT,
                           AREA_ROOM_WIDTH, WORLD_TILE_PIXELS, enum_values, read_room, package_visual_images,
                           prune_visual_images)


CREATURE_TYPES = JAVA_SOURCE.parent.parent / "run" / "creatures" / "CreatureType.java"


def compile_definition(area, room_filter=None):
    sources = sorted((DESIGN_DIR / area).glob("*/*/*.tmx"))
    if room_filter:
        sources = [source for source in sources if source.relative_to(DESIGN_DIR / area).with_suffix("").as_posix() == room_filter]
    if not sources:
        raise ValueError("Area has no authored rooms: " + area)
    supported_enemies = enum_values(CREATURE_TYPES, "CreatureType")
    rooms = {}
    for source in sources:
        piece = source.relative_to(DESIGN_DIR).with_suffix("").as_posix()
        try:
            room = read_room(piece)
        except (ValueError, ET.ParseError, OSError) as error:
            raise ValueError(f"{source.relative_to(ROOT)}: {error}") from error
        size = source.parent.name
        match = re.fullmatch(r"([1-9][0-9]*)x([1-9][0-9]*)", size)
        if not match:
            raise ValueError(f"Invalid room size folder {size!r} for {piece}")
        modules_wide, modules_high = map(int, match.groups())
        expected_width = AREA_ROOM_WIDTH * modules_wide
        expected_height = AREA_ROOM_HEIGHT * modules_high
        if ((room["width"], room["height"]) != (expected_width, expected_height)
                or room["tileSize"] != WORLD_TILE_PIXELS or room["tileMeters"] != 0.5):
            raise ValueError(f"Unexpected dimensions for {piece}: folder {size!r} requires "
                             f"{expected_width}x{expected_height} tiles at "
                             f"{WORLD_TILE_PIXELS} px and 0.5 m per tile")
        for layout in room.get("layoutDefinitions", []):
            for enemy in layout["enemies"]:
                if enemy["type"] not in supported_enemies:
                    raise ValueError(f"Unsupported enemy {enemy['type']} in {piece}, "
                                     f"layout {layout['name']!r} at ({enemy['x']}, {enemy['y']})")
        rooms[source.relative_to(DESIGN_DIR / area).with_suffix("").as_posix()] = room
    return {"format": "nyam-area", "version": 2, "theme": "STATIC_TILES", "previewRoom": room_filter, "rooms": rooms}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("area", nargs="?", help="Area folder name, for example the_lobby")
    parser.add_argument("--all", action="store_true", help="Compile every area folder containing type/size rooms")
    parser.add_argument("--force", action="store_true", help="Replace the compiled area JSON")
    parser.add_argument("--room", help="Compile only this room path and run it as a single-room preview")
    args = parser.parse_args()
    if args.room and args.all:
        parser.error("--room requires one explicit area")
    if args.all == bool(args.area):
        parser.error("Specify a area folder or --all")
    areas = sorted(path.name for path in DESIGN_DIR.iterdir()
                   if path.is_dir() and any(path.glob("*/*/*.tmx"))) if args.all else [args.area]
    if not areas:
        parser.error("No area authoring folders found")
    compiled = []
    for area in areas:
        if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_-]*", area):
            parser.error("Invalid area folder name")
        target = ROOT / "assets" / "data" / "areas" / (area + ".json")
        if target.exists() and not args.force:
            parser.error("Area JSON already exists; pass --force to replace: " + str(target))
        try:
            result = compile_definition(area, args.room)
        except (ValueError, OSError) as error:
            parser.exit(1, f"Error: {error}\n")
        compiled.append((area, target, result))
    # Resolve visual images by content, so cross-area references cannot collide.
    visual_images = package_visual_images(room for _, _, result in compiled for room in result["rooms"].values())
    for path, data in visual_images.items():
        target = ROOT / "assets" / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)
    # Validate all areas before replacing any existing package.
    for area, target, result in compiled:
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(result, separators=(",", ":")) + "\n", encoding="utf-8")
        print("Compiled area " + area + " (" + str(len(result["rooms"])) + " rooms) to " + str(target.relative_to(ROOT)))
    prune_visual_images()


if __name__ == "__main__":
    main()
