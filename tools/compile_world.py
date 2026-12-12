#!/usr/bin/env python3
"""Compile a world's authored TMX rooms into one self-contained JSON asset."""

import argparse
import json
import re
import xml.etree.ElementTree as ET

from compile_stage import (DESIGN_DIR, JAVA_SOURCE, ROOT, WORLD_ROOM_HEIGHT,
                           WORLD_ROOM_WIDTH, WORLD_TILE_PIXELS, enum_values, read_room)


CREATURE_TYPES = JAVA_SOURCE.parent.parent / "run" / "creatures" / "CreatureType.java"


def compile_definition(world):
    sources = sorted(source for size in ("1x1", "1x2")
                     for source in (DESIGN_DIR / world / size).rglob("*.tmx"))
    if not sources:
        raise ValueError("World has no authored rooms: " + world)
    supported_enemies = enum_values(CREATURE_TYPES, "CreatureType")
    rooms = {}
    for source in sources:
        piece = source.relative_to(DESIGN_DIR).with_suffix("").as_posix()
        try:
            room = read_room(piece)
        except (ValueError, ET.ParseError, OSError) as error:
            raise ValueError(f"{source.relative_to(ROOT)}: {error}") from error
        size = source.relative_to(DESIGN_DIR / world).parts[0]
        expected_height = WORLD_ROOM_HEIGHT * (1 if size == "1x1" else 2)
        if ((room["width"], room["height"], room["tileSize"]) != (WORLD_ROOM_WIDTH, expected_height, WORLD_TILE_PIXELS)
                or room["tileMeters"] != 0.5):
            raise ValueError(f"Unexpected dimensions for {piece}")
        for layout in room.get("layoutDefinitions", []):
            for enemy in layout["enemies"]:
                if enemy["type"] not in supported_enemies:
                    raise ValueError(f"Unsupported enemy {enemy['type']} in {piece}, "
                                     f"layout {layout['name']!r} at ({enemy['x']}, {enemy['y']})")
        rooms[source.relative_to(DESIGN_DIR / world).with_suffix("").as_posix()] = room
    return {"format": "nyam-world", "version": 2, "theme": "STATIC_TILES", "rooms": rooms}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("world", nargs="?", help="World folder name, for example world_01")
    parser.add_argument("--all", action="store_true", help="Compile every world_* authoring folder")
    parser.add_argument("--force", action="store_true", help="Replace the compiled world JSON")
    args = parser.parse_args()
    if args.all == bool(args.world):
        parser.error("Specify a world folder or --all")
    worlds = sorted(path.name for path in DESIGN_DIR.glob("world_*") if path.is_dir()) if args.all else [args.world]
    if not worlds:
        parser.error("No world_* authoring folders found")
    compiled = []
    for world in worlds:
        if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_-]*", world):
            parser.error("Invalid world folder name")
        target = ROOT / "assets" / "data" / "worlds" / (world + ".json")
        if target.exists() and not args.force:
            parser.error("World JSON already exists; pass --force to replace: " + str(target))
        try:
            result = compile_definition(world)
        except (ValueError, OSError) as error:
            parser.exit(1, f"Error: {error}\n")
        compiled.append((world, target, result))
    # Validate all worlds before replacing any existing package.
    for world, target, result in compiled:
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(result, separators=(",", ":")) + "\n", encoding="utf-8")
        print("Compiled world " + world + " (" + str(len(result["rooms"])) + " rooms) to " + str(target.relative_to(ROOT)))


if __name__ == "__main__":
    main()
