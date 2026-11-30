#!/usr/bin/env python3
"""Compile authored area pieces from a world pool (or archived composition/room catalogs)."""

import argparse
import json
import re

from compile_stage import ROOT, OUTPUT_DIR, compile_room


CONTENT_PATH = r"[A-Za-z0-9][A-Za-z0-9_-]*(?:/[A-Za-z0-9][A-Za-z0-9_-]*)*"


def catalog_pieces(catalog):
    data = json.loads(catalog.read_text(encoding="utf-8"))
    areas = data.get("areas")
    if areas is not None:
        if (not isinstance(areas, list) or not areas
                or any(not isinstance(p, str) or not re.fullmatch(CONTENT_PATH, p) for p in areas)
                or len(set(areas)) != len(areas)):
            raise ValueError("World areas must be nonempty, valid and unique")
        return areas
    compositions = data.get("compositions")
    if compositions is None:
        # Preserve compilation of old catalogs; the new runtime generator never consumes them.
        pieces = data.get("rooms")
        if not isinstance(pieces, list) or not pieces or any(not isinstance(p, str) for p in pieces):
            raise ValueError("World requires a nonempty composition catalog")
        if len(set(pieces)) != len(pieces):
            raise ValueError("Legacy room paths must be unique")
    else:
        if not isinstance(compositions, list) or not compositions:
            raise ValueError("World compositions must be a nonempty list")
        pieces = []
        seen = set()
        for composition in compositions:
            if not isinstance(composition, str) or not re.fullmatch(CONTENT_PATH, composition):
                raise ValueError("Invalid composition path: " + str(composition))
            if composition in seen:
                raise ValueError("Duplicate composition: " + composition)
            seen.add(composition)
            source = ROOT / "assets" / "data" / "room-compositions" / (composition + ".json")
            areas = json.loads(source.read_text(encoding="utf-8")).get("areas")
            if not isinstance(areas, list) or len(areas) not in (1, 2):
                raise ValueError("Composition requires one or two pieces: " + composition)
            for area in areas:
                piece = area.get("piece") if isinstance(area, dict) else None
                if not isinstance(piece, str) or not re.fullmatch(CONTENT_PATH, piece):
                    raise ValueError("Invalid area piece in " + composition + ": " + str(piece))
                if piece not in pieces:
                    pieces.append(piece)
    if any(not re.fullmatch(CONTENT_PATH, piece) for piece in pieces):
        raise ValueError("Invalid area piece path")
    return pieces


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("world", help="World catalog name, for example world_01")
    parser.add_argument("--force", action="store_true", help="Replace existing piece JSON files")
    args = parser.parse_args()
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_-]*", args.world):
        parser.error("Invalid world catalog name")
    catalog = ROOT / "assets" / "data" / "worlds" / (args.world + ".json")
    try:
        pieces = catalog_pieces(catalog)
    except (ValueError, OSError) as exception:
        parser.error(str(exception))
    if not args.force:
        existing = [piece for piece in pieces if (OUTPUT_DIR / (piece + ".json")).exists()]
        if existing:
            parser.error("Piece JSON already exists; pass --force to replace: " + ", ".join(existing))
    for piece in pieces:
        compile_room(piece, args.force)


if __name__ == "__main__":
    main()
