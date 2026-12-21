#!/usr/bin/env python3
"""Export current park background, perimeter and door sources."""

import json
import re
from pathlib import Path
import shutil
import subprocess
import tempfile

from actor_atlas import compile_actor_page
from perimeter_atlas import compile_perimeter

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'design/art/themes'
TARGET = ROOT / 'assets/data/game/environments'


def compile_doors(aseprite, source):
    sizes = {'side_open': (48, 128), 'side_closed': (48, 128),
             'front_open': (128, 128), 'front_closed': (128, 128)}
    with tempfile.TemporaryDirectory(prefix='door-export-') as temporary:
        image = Path(temporary) / 'environment-doors.png'
        subprocess.run([aseprite, '-b', '--script-param', 'source=' + str(source / 'doors.aseprite'),
                        '--script-param', 'output=' + str(image), '--script',
                        str(ROOT / 'tools/export_door_layers.lua')], check=True)
        lines = ['environment-doors.png', 'size: 512,128',
                 'format: RGBA8888', 'filter: Nearest,Nearest', 'repeat: none']
        for index, (name, (width, height)) in enumerate(sizes.items()):
            lines.extend(['ENV_DOOR_' + name.upper(), '  rotate: false',
                          f'  xy: {index * 128}, 0', f'  size: {width}, {height}',
                          f'  orig: {width}, {height}', '  offset: 0, 0', '  index: -1'])
        return '\n'.join(lines), image.read_bytes()


def compile_environment(aseprite, theme):
    displays, display_image, _ = compile_actor_page(
        aseprite, theme / 'background/displays.aseprite',
        'environment-displays.png', 'ENV_DISPLAY_', {'off', 'glass'}, 64)
    landscape, landscape_image, _ = compile_actor_page(
        aseprite, theme / 'background/forest.aseprite',
        'environment-landscape.png', 'ENV_', {'landscape'}, (1152, 512))
    perimeter, perimeter_image, perimeter_catalog = compile_perimeter(
        aseprite, theme / 'perimeter')
    doors, door_image = compile_doors(aseprite, theme / "doors")
    pages = [displays, landscape, perimeter, doors]
    result = {
        'environment-displays.png': display_image,
        'environment-landscape.png': landscape_image,
        'environment-perimeter.png': perimeter_image,
        'environment-doors.png': door_image,
        'environment-perimeter.json': (json.dumps(perimeter_catalog, indent=2) + '\n').encode(),
    }
    blocks = theme / 'breakables/breakable_blocks.aseprite'
    if blocks.is_file():
        page, image, _ = compile_actor_page(
            aseprite, blocks, 'environment-breakable-blocks.png', 'ENV_BREAKABLE_', {'light', 'dark'}, 48)
        pages.append(page)
        result['environment-breakable-blocks.png'] = image
        if theme.name == 'park':
            with tempfile.TemporaryDirectory(prefix='block-preview-') as temporary:
                preview = Path(temporary) / 'breakable_block.png'
                subprocess.run([aseprite, '-b', '--script-param', 'source=' + str(blocks),
                                '--script-param', 'output=' + str(preview), '--script',
                                str(ROOT / 'tools/export_breakable_preview.lua')], check=True)
                result['breakable_block.png'] = preview.read_bytes()
    elif theme.name == 'park':
        raise SystemExit('Park requires breakable_blocks.aseprite as the default theme')
    result['environment.atlas'] = ('\n\n'.join(pages) + '\n').encode()
    return result


def main():
    aseprite = shutil.which('aseprite')
    if aseprite is None:
        raise SystemExit('Aseprite must be available on PATH')
    compiled = []
    for theme in sorted(SOURCE.iterdir()):
        if not theme.is_dir() or not any((theme / part).is_dir() for part in ('background', 'perimeter', 'doors')):
            continue
        if not re.fullmatch(r'[a-z][a-z0-9_]*', theme.name):
            raise SystemExit('Invalid environment theme name: ' + theme.name)
        compiled.append((theme.name, compile_environment(aseprite, theme)))
    if not compiled:
        raise SystemExit('No environment themes found')
    # Validate all themes before replacing runtime assets.
    for name, files in compiled:
        output = TARGET / name
        output.mkdir(parents=True, exist_ok=True)
        for filename, data in files.items():
            target = ROOT / "design/game/rooms/tools" / filename if filename == "breakable_block.png" else output / filename
            target.write_bytes(data)
        print('Exported environment: ' + name)


if __name__ == '__main__':
    main()
