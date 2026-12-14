#!/usr/bin/env python3
"""Export park structures and a data-driven module catalog from editable Aseprite sources."""

import json
from pathlib import Path
import shutil
import subprocess
import tempfile

from actor_atlas import compile_actor_page
from perimeter_atlas import compile_perimeter

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'art_files/environment/tiles'
TARGET = ROOT / 'assets/data/game'
TAGS = {'bg', 'solid', 'platform', 'slab', 'frame', 'light'}


def compile_modules(aseprite):
    catalog = json.loads((SOURCE / 'catalog.json').read_text(encoding='utf-8'))
    if catalog['version'] != 1 or catalog['tilePixels'] != 16:
        raise SystemExit('Expected module catalog version 1 with 16 px cells')
    ids = set()
    fallbacks = set()
    sources = []
    for piece in catalog['pieces']:
        name = piece['id']
        if not isinstance(name, str) or not name or any(c not in 'abcdefghijklmnopqrstuvwxyz0123456789_' for c in name) or name in ids:
            raise SystemExit(f'Invalid or repeated module ID: {name}')
        ids.add(name)
        width, height, weight = piece['width'], piece['height'], piece['weight']
        if type(width) is not int or type(height) is not int or min(width, height) < 1:
            raise SystemExit(f'Invalid dimensions for {name}')
        if not isinstance(weight, (float, int)) or not 0 < weight < float('inf'):
            raise SystemExit(f'Invalid weight for {name}')
        if piece['material'] not in {'SOLID', 'PLATFORM', 'SLAB'}:
            raise SystemExit(f'Unsupported material for {name}')
        if piece['material'] != 'SOLID' and height != 1:
            raise SystemExit(f'Shelves must be one cell high: {name}')
        if piece['source'] != name + '.aseprite':
            raise SystemExit(f'Source filename must match module ID: {name}')
        source = SOURCE / piece['source']
        if not source.is_file():
            raise SystemExit(f'Missing source: {source}')
        sources.append(str(source))
        if width == height == 1:
            fallbacks.add(piece['material'])
    if fallbacks != {'SOLID', 'PLATFORM', 'SLAB'}:
        raise SystemExit('Every material requires a positive-weight 1x1 fallback')
    with tempfile.TemporaryDirectory(prefix='environment-export-') as temporary:
        image = Path(temporary) / 'environment-modules.png'
        metadata = Path(temporary) / 'modules.json'
        subprocess.run([aseprite, '-b', *sources, '--sheet', str(image), '--sheet-type', 'packed',
                        '--data', str(metadata), '--format', 'json-array', '--filename-format', '{title}'], check=True)
        data = json.loads(metadata.read_text(encoding='utf-8'))
        frames = {frame['filename']: frame for frame in data['frames']}
        if len(data['frames']) != len(ids) or set(frames) != ids:
            raise SystemExit('Each module source must contain exactly one frame with a unique ID')
        size = data['meta']['size']
        lines = ['environment-modules.png', f"size: {size['w']},{size['h']}",
                 'format: RGBA8888', 'filter: Nearest,Nearest', 'repeat: none']
        exported = []
        for piece in catalog['pieces']:
            frame = frames[piece['id']]
            width, height = piece['width'] * 16, piece['height'] * 16
            if frame['sourceSize'] != {'w': width, 'h': height} or frame['trimmed'] or frame['rotated']:
                raise SystemExit(f"Incorrect source dimensions for {piece['id']}, expected {width}x{height}")
            rect = frame['frame']
            region = 'ENV_MODULE_' + piece['id'].upper()
            lines.extend([region, '  rotate: false', f"  xy: {rect['x']}, {rect['y']}",
                          f'  size: {width}, {height}', f'  orig: {width}, {height}',
                          '  offset: 0, 0', '  index: -1'])
            exported.append({key: piece[key] for key in ('material', 'width', 'height', 'weight')} | {'region': region})
        return '\n'.join(lines), image.read_bytes(), {'version': 1, 'pieces': exported}


def compile_doors(aseprite):
    source = ROOT / 'art_files/environment/doors'
    sizes = {'side_open': (24, 80), 'side_closed': (24, 80),
             'front_open': (64, 80), 'front_closed': (64, 80)}
    with tempfile.TemporaryDirectory(prefix='door-export-') as temporary:
        image = Path(temporary) / 'environment-doors.png'
        metadata = Path(temporary) / 'doors.json'
        sources = [str(source / (name + '.aseprite')) for name in sizes]
        subprocess.run([aseprite, '-b', *sources, '--sheet', str(image), '--sheet-type', 'packed',
                        '--data', str(metadata), '--format', 'json-array', '--filename-format', '{title}'], check=True)
        data = json.loads(metadata.read_text(encoding='utf-8'))
        frames = {frame['filename']: frame for frame in data['frames']}
        if len(data['frames']) != len(sizes) or set(frames) != set(sizes):
            raise SystemExit('Each door source requires exactly one uniquely named frame')
        page = data['meta']['size']
        lines = ['environment-doors.png', f"size: {page['w']},{page['h']}",
                 'format: RGBA8888', 'filter: Nearest,Nearest', 'repeat: none']
        for name, (width, height) in sizes.items():
            frame = frames[name]
            if frame['sourceSize'] != {'w': width, 'h': height} or frame['trimmed'] or frame['rotated']:
                raise SystemExit(f'Incorrect door source dimensions: {name}')
            rect = frame['frame']
            lines.extend(['ENV_DOOR_' + name.upper(), '  rotate: false',
                          f"  xy: {rect['x']}, {rect['y']}", f'  size: {width}, {height}',
                          f'  orig: {width}, {height}', '  offset: 0, 0', '  index: -1'])
        return '\n'.join(lines), image.read_bytes()


def main():
    aseprite = shutil.which('aseprite')
    if aseprite is None:
        raise SystemExit('Aseprite must be available on PATH')
    panels, panel_image, _ = compile_actor_page(
        aseprite, ROOT / 'art_files/environment/panels/panels.aseprite',
        'environment.png', 'ENV_', TAGS, 16)
    edges, edge_image, _ = compile_actor_page(
        aseprite, SOURCE / 'edges.aseprite', 'environment-edges.png', 'ENV_',
        {'edge', 'platform_end', 'slab_end'}, 16)
    modules, module_image, catalog = compile_modules(aseprite)
    displays, display_image, _ = compile_actor_page(
        aseprite, ROOT / 'art_files/environment/background/displays.aseprite',
        'environment-displays.png', 'ENV_DISPLAY_', {'off', 'glass'}, 32)
    landscape, landscape_image, _ = compile_actor_page(
        aseprite, ROOT / 'art_files/environment/background/forest.aseprite',
        'environment-landscape.png', 'ENV_', {'landscape'}, (576, 256))
    perimeter, perimeter_image, perimeter_catalog = compile_perimeter(
        aseprite, ROOT / 'art_files/environment/perimeter')
    lighting, lighting_image, _ = compile_actor_page(
        aseprite, ROOT / 'art_files/environment/perimeter/glow.aseprite',
        'environment-lighting.png', 'ENV_LIGHT_', {'glow'}, (64, 32))
    doors, door_image = compile_doors(aseprite)
    # Validate all sources before replacing runtime assets.
    for name, image in [('environment.png', panel_image), ('environment-edges.png', edge_image),
                        ('environment-modules.png', module_image),
                        ('environment-displays.png', display_image),
                        ('environment-landscape.png', landscape_image),
                        ('environment-perimeter.png', perimeter_image),
                        ('environment-lighting.png', lighting_image),
                        ('environment-doors.png', door_image)]:
        (TARGET / name).write_bytes(image)
    (TARGET / 'environment.atlas').write_text(
        '\n\n'.join((panels, edges, modules, displays, landscape, perimeter, lighting, doors)) + '\n', encoding='utf-8')
    (TARGET / 'environment-modules.json').write_text(json.dumps(catalog, indent=2) + '\n', encoding='utf-8')
    (TARGET / 'environment-perimeter.json').write_text(
        json.dumps(perimeter_catalog, indent=2) + '\n', encoding='utf-8')
    print(f"Exported {len(catalog['pieces'])} structural modules, contours and park panels")


if __name__ == '__main__':
    main()
