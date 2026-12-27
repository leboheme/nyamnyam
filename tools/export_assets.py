#!/usr/bin/env python3
"""Collect Aseprite sprite sheets exported beside their editable sources."""

import json
from pathlib import Path
import shutil
import struct
import tempfile


ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / "design/art"
EXPORT = ROOT / "design/export"


def validate_sheet(png, metadata):
    with png.open("rb") as image:
        header = image.read(24)
    if not header.startswith(b"\x89PNG\r\n\x1a\n\x00\x00\x00\x0dIHDR") or len(header) != 24:
        raise ValueError(f"{png}: invalid PNG header")
    width, height = struct.unpack(">II", header[16:])
    try:
        sheet = json.loads(metadata.read_text(encoding="utf-8"))
        meta = sheet["meta"]
        frames = sheet["frames"]
        if not isinstance(frames, list) or not frames:
            raise ValueError("expected a non-empty frames array (choose Array in Aseprite)")
        if meta["image"] != png.name or meta["size"] != {"w": width, "h": height}:
            raise ValueError(f"expected {png.name} at {width}x{height}")
        for index, frame in enumerate(frames):
            rect = frame["frame"]
            x, y, w, h = (rect[key] for key in ("x", "y", "w", "h"))
            if x < 0 or y < 0 or w <= 0 or h <= 0 or x + w > width or y + h > height:
                raise ValueError(f"frame {index} outside the PNG")
        for tag in meta["frameTags"]:
            if not 0 <= tag["from"] <= tag["to"] < len(frames):
                raise ValueError(f"invalid frame range for tag {tag['name']}")
        if not isinstance(meta["slices"], list) or not isinstance(meta["layers"], list):
            raise ValueError("expected slices and layers arrays")
    except (KeyError, TypeError, ValueError) as error:
        raise ValueError(f"{metadata}: {error}") from error
    return sheet


def sheet_sources():
    if not ART.is_dir():
        raise ValueError(f"Missing art folder: {ART}")
    sources = {}
    for folder in ("actors", "tilesets", "backgrounds"):
        for source in sorted((ART / folder).rglob("*.aseprite")):
            relative = source.relative_to(ART)
            if "backups" in relative.parts or "files" in relative.parts or source.stem.endswith("_old"):
                continue
            directory = EXPORT / folder
            if folder == "tilesets":
                directory /= relative.parent.relative_to(folder)
            target = directory / source.name
            key = str(target).casefold()
            if key in sources:
                raise ValueError(f"Duplicate export {target}: {sources[key][0]} and {source}")
            sources[key] = (source, directory)
    return sources.values()


def collect_sheets():
    pairs = []
    for source, destination in sheet_sources():
        png = source.with_suffix(".png")
        metadata = source.with_suffix(".json")
        if not png.exists() and not metadata.exists():
            continue
        for path in (png, metadata):
            if not path.is_file():
                raise ValueError(f"Incomplete export for {source}: missing {path.name}")
        validate_sheet(png, metadata)
        pairs.append(((png, metadata), destination))
    return pairs


def move_sheet(pair, destination):
    destination.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=destination) as temporary:
        staging = Path(temporary)
        backups = staging / "previous"
        backups.mkdir()
        for source in pair:
            copy = staging / source.name
            shutil.copyfile(source, copy)
            if copy.read_bytes() != source.read_bytes():
                raise ValueError(f"Copy verification failed: {source}")
            target = destination / source.name
            if target.exists():
                shutil.copyfile(target, backups / source.name)

        installed = []
        try:
            for source in pair:
                target = destination / source.name
                (staging / source.name).replace(target)
                installed.append(target)
        except OSError:
            for target in installed:
                previous = backups / target.name
                if previous.exists():
                    previous.replace(target)
                else:
                    target.unlink()
            raise

    for source in pair:
        source.unlink()
    print(f"Exported {pair[0].stem} to {destination.relative_to(ROOT)}")


def main():
    try:
        pairs = collect_sheets()
        for pair, destination in pairs:
            move_sheet(pair, destination)
    except (OSError, ValueError) as error:
        raise SystemExit(f"Error: {error}") from error
    print(f"Collected {len(pairs)} Aseprite sheets")


if __name__ == "__main__":
    main()
