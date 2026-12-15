#!/usr/bin/env python3
"""Export current park background, perimeter, lighting and door sources."""

import json
from pathlib import Path
import shutil
import subprocess
import tempfile

from actor_atlas import compile_actor_page
from perimeter_atlas import compile_perimeter

ROOT = Path(__file__).resolve().parents[1]
TARGET = ROOT / 'assets/data/game'


def compile_doors(aseprite):
    source = ROOT / 'art_files/environment/doors'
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


def main():
    aseprite = shutil.which('aseprite')
    if aseprite is None:
        raise SystemExit('Aseprite must be available on PATH')
    displays, display_image, _ = compile_actor_page(
        aseprite, ROOT / 'art_files/environment/background/displays.aseprite',
        'environment-displays.png', 'ENV_DISPLAY_', {'off', 'glass'}, 64)
    landscape, landscape_image, _ = compile_actor_page(
        aseprite, ROOT / 'art_files/environment/background/forest.aseprite',
        'environment-landscape.png', 'ENV_', {'landscape'}, (1152, 512))
    perimeter, perimeter_image, perimeter_catalog = compile_perimeter(
        aseprite, ROOT / 'art_files/environment/perimeter')
    lighting, lighting_image, _ = compile_actor_page(
        aseprite, ROOT / 'art_files/environment/perimeter/glow.aseprite',
        'environment-lighting.png', 'ENV_LIGHT_', {'glow'}, (128, 64))
    doors, door_image = compile_doors(aseprite)
    # Validate all sources before replacing runtime assets.
    for name, image in [('environment-displays.png', display_image),
                        ('environment-landscape.png', landscape_image),
                        ('environment-perimeter.png', perimeter_image),
                        ('environment-lighting.png', lighting_image),
                        ('environment-doors.png', door_image)]:
        (TARGET / name).write_bytes(image)
    (TARGET / 'environment.atlas').write_text(
        '\n\n'.join((displays, landscape, perimeter, lighting, doors)) + '\n', encoding='utf-8')
    (TARGET / 'environment-perimeter.json').write_text(
        json.dumps(perimeter_catalog, indent=2) + '\n', encoding='utf-8')
    print("Exported park background, perimeter, lighting and doors")


if __name__ == '__main__':
    main()
