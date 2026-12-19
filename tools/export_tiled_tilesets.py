#!/usr/bin/env python3
"""Export each theme's top-level Aseprite sheets to versioned Tiled PNG/TSX pairs."""
import argparse
from pathlib import Path
import re
import shutil
import struct
import subprocess
import tempfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'design/art/themes'
TARGET = ROOT / 'design/game/themes'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('tileset', nargs='?', help='Theme folder; omit to export every theme')
    args = parser.parse_args()
    if args.tileset and not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9_-]*', args.tileset):
        parser.error('Invalid theme name')
    aseprite = shutil.which('aseprite')
    if not aseprite:
        raise SystemExit('Aseprite must be available on PATH')
    sources = (sorted((SOURCE / args.tileset).glob('*.aseprite')) if args.tileset
               else sorted(SOURCE.glob('*/*.aseprite')))
    if not sources:
        raise SystemExit('No matching theme Aseprite sheets found')
    compiled = []
    for source in sources:
        theme = source.parent.name
        if not all(re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9_-]*', part) for part in (theme, source.stem)):
            raise SystemExit('Invalid theme or sheet name: ' + str(source))
        name = theme + '_' + source.stem
        destination = TARGET / theme / name
        with tempfile.TemporaryDirectory(prefix='nyam-tiled-art-') as temporary:
            output = Path(temporary) / (name + '.png')
            subprocess.run([aseprite, '-b', '--script-param', 'source=' + str(source),
                            '--script-param', 'output=' + str(output), '--script',
                            str(ROOT / 'tools/export_tileset_layers.lua')], check=True)
            image = output.read_bytes()
            if image[:8] != b'\x89PNG\r\n\x1a\n':
                raise SystemExit('Invalid exported PNG: ' + str(source))
            width, height = struct.unpack('>II', image[16:24])
            columns, count = width // 32, width * height // 1024
            metadata_path = destination.with_suffix('.tsx')
            if metadata_path.is_file():
                tileset = ET.parse(metadata_path).getroot()
                if (int(tileset.get('tilewidth')) != 32 or int(tileset.get('tileheight')) != 32
                        or int(tileset.get('spacing', '0')) or int(tileset.get('margin', '0'))):
                    raise SystemExit('Expected a 32px tileset without margin or spacing: ' + str(metadata_path))
                tiles = tileset.findall('tile')
                if ((tiles and int(tileset.get('columns')) != columns)
                        or any(int(tile.get('id')) >= count for tile in tiles)):
                    raise SystemExit('Sheet dimensions would invalidate per-tile metadata: ' + str(metadata_path))
                images = tileset.findall('image')
                if len(images) != 1:
                    raise SystemExit('Expected one sheet image: ' + str(metadata_path))
                sheet = images[0]
            else:
                tileset = ET.Element('tileset', version='1.10', tiledversion='1.12.0',
                                     tilewidth='32', tileheight='32')
                sheet = ET.SubElement(tileset, 'image')
            tileset.attrib.update(name=name, tilecount=str(count), columns=str(columns))
            sheet.attrib.update(source=name + '.png', width=str(width), height=str(height))
            ET.indent(tileset)
            compiled.append((destination, image,
                             ET.tostring(tileset, encoding='utf-8', xml_declaration=True)))
    # Validate every source before replacing any outputs.
    for destination, image, tileset in compiled:
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.with_suffix('.png').write_bytes(image)
        destination.with_suffix('.tsx').write_bytes(tileset + b'\n')
        print('Exported ' + str(destination.relative_to(ROOT)) + '.{png,tsx}')


if __name__ == '__main__':
    main()
