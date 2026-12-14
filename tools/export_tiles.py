#!/usr/bin/env python3
"""Export the layered 16 px theme studies without modifying editable sources."""

import argparse
import json
from pathlib import Path
import re
import shutil
import struct
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'art_files/environment/themes'
TARGET = ROOT / 'assets/data/game/themes'


def compile_theme(aseprite, source, temporary):
    if not re.fullmatch(r'[a-z][a-z0-9_]*', source.stem):
        raise SystemExit(f'Invalid theme ID: {source.stem}')
    settings_path = source.parent / 'catalog.json'
    settings = json.loads(settings_path.read_text(encoding='utf-8')) if settings_path.is_file() else {}
    weights = settings.get('baseWeights', {})
    subprocess.run([
        aseprite, '--batch', '--script-param', f'source={source}',
        '--script-param', f'output={temporary}',
        '--script', str(ROOT / 'tools/export_theme_layers.lua'),
    ], check=True, cwd=ROOT)
    image = (temporary / 'tiles.png').read_bytes()
    if image[:8] != b'\x89PNG\r\n\x1a\n':
        raise SystemExit(f'Invalid exported PNG for {source.stem}')
    width, height = struct.unpack('>II', image[16:24])
    pieces = []
    for row in (temporary / 'pieces.tsv').read_text(encoding='utf-8').splitlines():
        name, family, x, y = row.split('\t')
        pieces.append({'id': name, 'layer': family, 'x': int(x), 'y': int(y),
                       'width': 16, 'height': 16})
        if family == 'base':
            weight = weights.get(name, 1)
            if type(weight) not in (int, float) or not 0 < weight < float('inf'):
                raise SystemExit(f'Invalid base weight: {name}')
            pieces[-1]['weight'] = weight
    ids = {piece['id'] for piece in pieces}
    required = {f'border_{mask}' for mask in range(16)} | {f'collision_{mask}' for mask in range(8)}
    if not required <= ids or not any(piece['layer'] == 'base' for piece in pieces):
        raise SystemExit(f'{source.stem} requires a base, 16 border masks and 8 collision masks')
    if weights.keys() - {piece['id'] for piece in pieces if piece['layer'] == 'base'}:
        raise SystemExit(f'Unknown base IDs in {settings_path}')
    atlas = ['tiles.png', f'size: {width},{height}', 'format: RGBA8888',
             'filter: Nearest,Nearest', 'repeat: none']
    for piece in pieces:
        atlas.extend([piece['id'], '  rotate: false',
                      f"  xy: {piece['x']}, {piece['y']}",
                      '  size: 16, 16', '  orig: 16, 16',
                      '  offset: 0, 0', '  index: -1'])
    metadata = {'version': 1, 'theme': source.stem, 'tilePixels': 16,
                'source': source.relative_to(ROOT).as_posix(), 'pieces': pieces}
    return image, '\n'.join(atlas) + '\n', json.dumps(metadata, indent=2) + '\n'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('theme', nargs='?', help='Theme ID; omit to export all themes')
    args = parser.parse_args()
    if args.theme and not re.fullmatch(r'[a-z][a-z0-9_]*', args.theme):
        parser.error('Theme ID must contain lowercase letters, digits and underscores')
    aseprite = shutil.which('aseprite')
    if aseprite is None:
        raise SystemExit('Aseprite must be available on PATH')
    sources = ([SOURCE / args.theme / f'{args.theme}.aseprite'] if args.theme else
               sorted(path / f'{path.name}.aseprite' for path in SOURCE.iterdir()
                      if path.is_dir() and (path / f'{path.name}.aseprite').is_file()))
    if not sources or any(not source.is_file() for source in sources):
        raise SystemExit('No matching theme source found')
    # Validate/rasterize all requested themes before replacing any outputs.
    compiled = []
    for source in sources:
        try:
            with tempfile.TemporaryDirectory(prefix='nyam-tiles-') as temporary:
                compiled.append((source.stem, compile_theme(aseprite, source, Path(temporary))))
        except subprocess.CalledProcessError as error:
            raise SystemExit(f'Aseprite could not export {source.stem} (exit {error.returncode})') from None
    for theme, (image, atlas, metadata) in compiled:
        target = TARGET / theme
        target.mkdir(parents=True, exist_ok=True)
        (target / 'tiles.png').write_bytes(image)
        (target / 'tiles.atlas').write_text(atlas, encoding='utf-8')
        (target / 'tiles.json').write_text(metadata, encoding='utf-8')
        print(f'Exported {theme}: {target.relative_to(ROOT)}/tiles.{{png,atlas,json}}')
    themes = sorted(path.parent.name for path in TARGET.glob('*/tiles.atlas'))
    (TARGET / 'catalog.json').write_text(json.dumps({'version': 1, 'themes': themes}, indent=2) + '\n', encoding='utf-8')


if __name__ == '__main__':
    main()
