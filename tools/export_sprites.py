#!/usr/bin/env python3
"""Discover static actor sheets and export their named layers to the game atlas."""

import json
from pathlib import Path
import re
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'design/art/actors'
TARGET = ROOT / 'assets/data/game'
# These families have animation-specific exporters and existing region IDs.
ANIMATED_FAMILIES = {'nyam', 'creatures', 'bubbles', 'soda', 'projectiles', 'fire'}


def main():
    aseprite = shutil.which('aseprite')
    if not aseprite:
        raise SystemExit('Aseprite must be available on PATH')
    atlas_path = TARGET / 'game.atlas'
    atlas = atlas_path.read_text(encoding='utf-8')
    exports = []
    for source in sorted(SOURCE.glob('*/*.aseprite')):
        family = source.parent.name
        if family in ANIMATED_FAMILIES:
            continue
        if not all(re.fullmatch(r'[a-z][a-z0-9_]*', name)
                   for name in (family, source.stem)):
            raise SystemExit('Expected snake_case family and sheet names: ' + str(source))
        identifier = family if source.stem == family else family + '_' + source.stem
        image_name = 'sprites-' + identifier + '.png'
        if any(name == image_name for name, _ in exports):
            raise SystemExit('Duplicate sprite sheet ID: ' + identifier)
        with tempfile.TemporaryDirectory(prefix='nyam-sprites-') as temporary:
            image = Path(temporary) / image_name
            metadata = Path(temporary) / 'layers.json'
            subprocess.run([aseprite, '-b', '--script-param', 'source=' + str(source),
                            '--script-param', 'output=' + str(image),
                            '--script-param', 'metadata=' + str(metadata), '--script',
                            str(ROOT / 'tools/export_sprite_layers.lua')], check=True)
            data = json.loads(metadata.read_text(encoding='utf-8'))
            width, height = data['width'], data['height']
            lines = [image_name, f"size: {width * len(data['layers'])},{height}",
                     'format: RGBA8888', 'filter: Nearest,Nearest', 'repeat: none']
            for index, layer in enumerate(data['layers']):
                region = (identifier + '_' + layer).upper()
                lines.extend([region, '  rotate: false', f'  xy: {index * width}, 0',
                              f'  size: {width}, {height}', f'  orig: {width}, {height}',
                              '  offset: 0, 0', '  index: -1'])
            page = '\n'.join(lines)
            pattern = r'(?ms)^' + re.escape(image_name) + r'\n.*?(?=\n\n|\Z)'
            atlas, count = re.subn(pattern, lambda match: page, atlas)
            if count > 1:
                raise SystemExit('Duplicate atlas page: ' + image_name)
            if count == 0:
                atlas = atlas.rstrip() + '\n\n' + page + '\n'
            exports.append((image_name, image.read_bytes()))
    glass = SOURCE / 'glass/glass.aseprite'
    if glass.is_file():
        with tempfile.TemporaryDirectory(prefix='nyam-glass-preview-') as temporary:
            preview = Path(temporary) / 'glass.png'
            subprocess.run([aseprite, '-b', '--layer', 'variant_1', str(glass),
                            '--save-as', str(preview)], check=True)
            (ROOT / 'design/game/rooms/tools/glass.png').write_bytes(preview.read_bytes())
    electric_panel = SOURCE / 'electric_panel/electric_panel.aseprite'
    if electric_panel.is_file():
        with tempfile.TemporaryDirectory(prefix='nyam-electric-panel-preview-') as temporary:
            preview = Path(temporary) / 'electric_panel.png'
            subprocess.run([aseprite, '-b', '--script-param', 'source=' + str(electric_panel),
                            '--script-param', 'output=' + str(preview), '--script',
                            str(ROOT / 'tools/export_electric_panel_preview.lua')], check=True)
            (ROOT / 'design/game/rooms/tools/electric_panel.png').write_bytes(preview.read_bytes())
    # Validate all sources before updating runtime assets.
    for name, image in exports:
        (TARGET / name).write_bytes(image)
        print('Exported ' + name)
    if exports:
        atlas_path.write_text(atlas, encoding='utf-8')


if __name__ == '__main__':
    main()
