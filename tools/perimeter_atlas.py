"""Compile frame strips and independent lamp overlays from the park perimeter catalog."""

import json
from pathlib import Path
import subprocess
import tempfile


def compile_perimeter(aseprite, source):
    catalog = json.loads((source / 'catalog.json').read_text(encoding='utf-8'))
    if catalog['version'] != 1 or catalog['tilePixels'] != 32:
        raise SystemExit('Expected perimeter catalog version 1 with 32 px cells')
    entries = []
    for axis in ('horizontal', 'vertical'):
        fallback = False
        for piece in catalog[axis]:
            length = piece['length']
            if type(length) is not int or length < 1 or not 0 < piece['weight'] < float('inf'):
                raise SystemExit(f'Invalid perimeter segment: {piece}')
            width, height = (length * 32, 32) if axis == 'horizontal' else (32, length * 32)
            entries.append((piece, width, height))
            fallback |= length == 1
        if not fallback:
            raise SystemExit(f'Perimeter {axis} requires a one-cell fallback')
    entries.append((catalog['corner'], 32, 32))
    for axis in ('horizontal', 'vertical'):
        entries.append((catalog['lights'][axis], 32, 32))
    spacing, offset = catalog['lights']['spacingTiles'], catalog['lights']['offsetTiles']
    if type(spacing) is not int or spacing < 1 or type(offset) is not int or not 0 <= offset < spacing:
        raise SystemExit('Perimeter lights need a positive integer spacing and an offset within that spacing')
    ids = set()
    sources = []
    for piece, _, _ in entries:
        name = piece['id']
        if not isinstance(name, str) or not name or any(c not in 'abcdefghijklmnopqrstuvwxyz0123456789_' for c in name) or name in ids:
            raise SystemExit(f'Invalid or repeated perimeter ID: {name}')
        if piece['source'] != name + '.aseprite' or not (source / piece['source']).is_file():
            raise SystemExit(f'Missing or inconsistent perimeter source: {name}')
        ids.add(name)
        sources.append(str(source / piece['source']))
    with tempfile.TemporaryDirectory(prefix='perimeter-export-') as temporary:
        image = Path(temporary) / 'environment-perimeter.png'
        metadata = Path(temporary) / 'frames.json'
        subprocess.run([aseprite, '-b', *sources, '--sheet', str(image), '--sheet-type', 'packed',
                        '--data', str(metadata), '--format', 'json-array', '--filename-format', '{title}'], check=True)
        data = json.loads(metadata.read_text(encoding='utf-8'))
        frames = {frame['filename']: frame for frame in data['frames']}
        if len(data['frames']) != len(entries) or set(frames) != ids:
            raise SystemExit('Perimeter sources must each have exactly one frame')
        size = data['meta']['size']
        page = ['environment-perimeter.png', f"size: {size['w']},{size['h']}",
                'format: RGBA8888', 'filter: Nearest,Nearest', 'repeat: none']
        for piece, width, height in entries:
            frame = frames[piece['id']]
            if frame['sourceSize'] != {'w': width, 'h': height} or frame['trimmed'] or frame['rotated']:
                raise SystemExit(f"Incorrect perimeter canvas: {piece['id']}, expected {width}x{height}")
            rect = frame['frame']
            region = 'ENV_PERIMETER_' + piece['id'].upper()
            page.extend([region, '  rotate: false', f"  xy: {rect['x']}, {rect['y']}",
                         f'  size: {width}, {height}', f'  orig: {width}, {height}',
                         '  offset: 0, 0', '  index: -1'])
            piece.pop('source')
            piece['region'] = region
        return '\n'.join(page), image.read_bytes(), catalog
