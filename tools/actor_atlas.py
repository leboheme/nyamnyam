"""Compile an editable actor sprite into a PNG and an indexed atlas page."""

import json
from pathlib import Path
import re
import subprocess
import tempfile


def compile_actor_page(aseprite, source, image_name, prefix, animations, canvas, trim_animations=()):
    width, height = (None, None)
    if canvas is not None:
        width, height = (canvas, canvas) if isinstance(canvas, int) else canvas
    with tempfile.TemporaryDirectory(prefix="actor-export-") as temporary:
        sheet = Path(temporary) / image_name
        metadata = Path(temporary) / "frames.json"
        subprocess.run([aseprite, "-b", str(source), "--sheet", str(sheet),
                        "--sheet-type", "horizontal", "--data", str(metadata),
                        "--format", "json-array", "--list-tags"], check=True)
        data = json.loads(metadata.read_text(encoding="utf-8"))
        tags = data["meta"]["frameTags"]
        missing = animations - {tag["name"] for tag in tags}
        if missing:
            raise SystemExit(f"Missing animations in {source.name}: " + ", ".join(sorted(missing)))
        if canvas is not None and any(frame["sourceSize"] != {"w": width, "h": height} for frame in data["frames"]):
            raise SystemExit(f"{source.name} requires a {width} by {height} canvas")

        cropped_frames = None
        if trim_animations:
            cropped_metadata = Path(temporary) / "cropped.json"
            subprocess.run([aseprite, "-b", str(source), "--trim",
                            "--sheet", str(Path(temporary) / "cropped.png"),
                            "--data", str(cropped_metadata), "--format", "json-array"], check=True)
            cropped_frames = json.loads(cropped_metadata.read_text(encoding="utf-8"))["frames"]

        size = data["meta"]["size"]
        lines = [image_name, f"size: {size['w']},{size['h']}", "format: RGBA8888",
                 "filter: Nearest,Nearest", "repeat: none"]
        for tag in tags:
            if tag["name"] not in animations:
                continue
            for index in range(tag["from"], tag["to"] + 1):
                frame = data["frames"][index]["frame"]
                if tag["name"] in trim_animations:
                    crop = cropped_frames[index]["spriteSourceSize"]
                    frame = {"x": frame["x"] + crop["x"], "y": frame["y"] + crop["y"],
                             "w": crop["w"], "h": crop["h"]}
                lines.extend([prefix + tag["name"].upper(), "  rotate: false",
                              f"  xy: {frame['x']}, {frame['y']}",
                              f"  size: {frame['w']}, {frame['h']}",
                              f"  orig: {frame['w']}, {frame['h']}",
                              "  offset: 0, 0", f"  index: {index - tag['from']}"])
        return "\n".join(lines), sheet.read_bytes(), len(data["frames"])


def replace_actor_page(atlas, image_name, page):
    updated, count = re.subn(r"(?ms)^" + re.escape(image_name) + r"\n.*?(?=\n\n|\Z)",
                             lambda match: page, atlas)
    if count != 1:
        raise SystemExit(f"The game atlas must contain one {image_name} page")
    return updated
