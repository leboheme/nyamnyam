"""Export the two fire states and their one-cell Tiled previews."""

from pathlib import Path
import shutil
import subprocess
import tempfile

from actor_atlas import compile_actor_page, replace_actor_page


ROOT = Path(__file__).resolve().parents[1]


def main():
    aseprite = shutil.which("aseprite")
    if aseprite is None:
        raise SystemExit("Aseprite must be available on PATH")
    source = ROOT / "design/art/actors/fire/fire.aseprite"
    page, image, count = compile_actor_page(aseprite, source, "fire.png", "FIRE_", {"flame", "ashes"}, 36)
    target = ROOT / "assets/data/game"
    path = target / "game.atlas"
    atlas = path.read_text(encoding="utf-8")
    if "\nfire.png\n" in atlas:
        atlas = replace_actor_page(atlas, "fire.png", page)
    else:
        atlas = atlas.rstrip() + "\n\n" + page + "\n"
    with tempfile.TemporaryDirectory(prefix="fire-preview-") as temporary:
        preview = Path(temporary)
        subprocess.run([aseprite, "-b", "--script-param", "source=" + str(source),
                        "--script-param", "output=" + str(preview), "--script",
                        str(ROOT / "tools/export_fire_preview.lua")], check=True)
        for name in ("fire.png", "fire_off.png"):
            (ROOT / "design/game/rooms/tools" / name).write_bytes((preview / name).read_bytes())
    (target / "fire.png").write_bytes(image)
    path.write_text(atlas.rstrip() + "\n", encoding="utf-8")
    print(f"Exported {count} fire frames")


if __name__ == "__main__":
    main()
