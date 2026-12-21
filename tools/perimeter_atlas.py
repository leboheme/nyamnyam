"""Compile perimeter layers and derive runtime metadata from their size groups."""

import json
from pathlib import Path
import subprocess
import tempfile


def compile_perimeter(aseprite, source):
    with tempfile.TemporaryDirectory(prefix='perimeter-export-') as temporary:
        folder = Path(temporary)
        subprocess.run([aseprite, '-b', '--script-param', 'source=' + str(source / 'perimeter.aseprite'),
                        '--script-param', 'output=' + temporary, '--script',
                        str(Path(__file__).with_name('export_perimeter_layers.lua'))], check=True)
        entries = json.loads((folder / 'pieces.json').read_text(encoding='utf-8'))
        catalog = {'version': 1, 'tilePixels': 32, 'horizontal': [], 'vertical': []}
        pieces = []
        for entry in entries:
            name, kind, width, height = (entry[key] for key in ('id', 'kind', 'width', 'height'))
            piece = {'id': name, 'region': 'ENV_PERIMETER_' + name.upper()}
            if kind in ('horizontal', 'vertical'):
                if (height if kind == 'horizontal' else width) != 32:
                    raise SystemExit('Perimeter strips must be one cell thick: ' + name)
                piece.update(length=(width if kind == 'horizontal' else height) // 32, weight=1)
                catalog[kind].append(piece)
            elif kind == 'corner':
                if 'corner' in catalog or (width, height) != (32, 32):
                    raise SystemExit('Expected one 1x1 corner layer')
                catalog['corner'] = piece
            pieces.append(entry)
        for axis in ('horizontal', 'vertical'):
            if not any(piece['length'] == 1 for piece in catalog[axis]):
                raise SystemExit('Perimeter requires a one-cell fallback for ' + axis)
        if 'corner' not in catalog:
            raise SystemExit('Missing perimeter corner')

        image, metadata = folder / 'environment-perimeter.png', folder / 'frames.json'
        subprocess.run([aseprite, '-b', *[str(folder / (entry['id'] + '.aseprite')) for entry in pieces],
                        '--sheet', str(image), '--sheet-type', 'packed', '--data', str(metadata),
                        '--format', 'json-array', '--filename-format', '{title}'], check=True)
        data = json.loads(metadata.read_text(encoding='utf-8'))
        frames = {frame['filename']: frame for frame in data['frames']}
        if len(frames) != len(pieces):
            raise SystemExit('Incorrect perimeter export frame count')
        size = data['meta']['size']
        page = ['environment-perimeter.png', f"size: {size['w']},{size['h']}",
                'format: RGBA8888', 'filter: Nearest,Nearest', 'repeat: none']
        for entry in pieces:
            rect = frames[entry['id']]['frame']
            width, height = entry['width'], entry['height']
            page.extend(['ENV_PERIMETER_' + entry['id'].upper(), '  rotate: false',
                         f"  xy: {rect['x']}, {rect['y']}", f'  size: {width}, {height}',
                         f'  orig: {width}, {height}', '  offset: 0, 0', '  index: -1'])
        return '\n'.join(page), image.read_bytes(), catalog
