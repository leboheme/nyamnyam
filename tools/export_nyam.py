#!/usr/bin/env python3
"""Export Nyam's editable Aseprite source and refresh its game atlas page."""

import json
from pathlib import Path
import re
import shutil
import subprocess
import tempfile


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "art_files/actors/nyam/nyam.aseprite"
ATLAS = ROOT / "assets/data/game/game.atlas"
TAGS = {"idle", "run", "jump", "fall", "dead", "fire", "eat", "hurt",
        "crouch", "crawl", "side", "top", "bottom"}


def main():
    aseprite = shutil.which("aseprite")
    if aseprite is None:
        raise SystemExit("Aseprite must be available on PATH")

    with tempfile.TemporaryDirectory(prefix="nyam-export-") as temporary:
        sheet = Path(temporary) / "nyam.png"
        metadata = Path(temporary) / "nyam.json"
        subprocess.run([aseprite, "-b", str(SOURCE), "--sheet", str(sheet),
                        "--sheet-type", "horizontal", "--data", str(metadata),
                        "--format", "json-array", "--list-tags"], check=True)
        data = json.loads(metadata.read_text(encoding="utf-8"))
        tags = data["meta"]["frameTags"]
        missing = TAGS - {tag["name"] for tag in tags}
        if missing:
            raise SystemExit("Missing animation tags " + ", ".join(sorted(missing)))
        if any(frame["sourceSize"] != {"w": 36, "h": 36} for frame in data["frames"]):
            raise SystemExit("Nyam frames must use the current 36 by 36 canvas")

        size = data["meta"]["size"]
        lines = ["nyam.png", f"size: {size['w']},{size['h']}", "format: RGBA8888",
                 "filter: Nearest,Nearest", "repeat: none"]
        for tag in tags:
            if tag["name"] not in TAGS:
                continue
            for index in range(tag["from"], tag["to"] + 1):
                frame = data["frames"][index]["frame"]
                lines.extend(["PLAYER_NYAM_" + tag["name"].upper(), "  rotate: false",
                              f"  xy: {frame['x']}, {frame['y']}", "  size: 36, 36",
                              "  orig: 36, 36", "  offset: 0, 0",
                              f"  index: {index - tag['from']}"])

        atlas, replacements = re.subn(r"(?ms)^nyam\.png\n.*?(?=\n\n|\Z)",
                                      lambda match: "\n".join(lines),
                                      ATLAS.read_text(encoding="utf-8"))
        if replacements != 1:
            raise SystemExit("The game atlas must contain one Nyam page")
        shutil.copyfile(sheet, ROOT / "assets/data/game/nyam.png")
        ATLAS.write_text(atlas, encoding="utf-8")
        print(f"Exported {len(data['frames'])} frames and {len(TAGS)} animations")


if __name__ == "__main__":
    main()
