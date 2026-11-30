#!/usr/bin/env python3
"""Compile a world's authored TMX areas into one self-contained JSON asset."""

import argparse
import json
import re

from compile_stage import DESIGN_DIR, ROOT, read_room


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("world", help="World folder name, for example world_01")
    parser.add_argument("--force", action="store_true", help="Replace the compiled world JSON")
    args = parser.parse_args()
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_-]*", args.world):
        parser.error("Invalid world folder name")
    target = ROOT / "assets" / "data" / "worlds" / (args.world + ".json")
    if target.exists() and not args.force:
        parser.error("World JSON already exists; pass --force to replace: " + str(target))
    sources = sorted(source for size in ("1x1", "1x2")
                     for source in (DESIGN_DIR / args.world / size).rglob("*.tmx"))
    if not sources:
        parser.error("World has no authored areas: " + args.world)
    areas = {}
    for source in sources:
        piece = source.relative_to(DESIGN_DIR).with_suffix("").as_posix()
        areas[source.relative_to(DESIGN_DIR / args.world).with_suffix("").as_posix()] = read_room(piece)
    result = {"format": "nyam-world", "version": 1, "theme": "STATIC_TILES", "areas": areas}
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(result, separators=(",", ":")) + "\n", encoding="utf-8")
    print("Compiled world " + args.world + " (" + str(len(areas)) + " areas) to " + str(target.relative_to(ROOT)))


if __name__ == "__main__":
    main()
