#!/usr/bin/env python3
"""Export shared manually composed art tilesets without changing rooms."""
import argparse
from pathlib import Path
import re
import shutil
import struct
import subprocess
import tempfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'art_files/stages/tilesets'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('tileset', nargs='?', help='Tileset name; omit to export all shared tilesets')
    args = parser.parse_args()
    if args.tileset and not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9_-]*', args.tileset):
        parser.error('Invalid tileset name')
    aseprite = shutil.which('aseprite')
    if not aseprite:
        raise SystemExit('Aseprite must be available on PATH')
    sources = ([SOURCE / (args.tileset + '.aseprite')] if args.tileset else sorted(SOURCE.glob('*.aseprite')))
    if not sources or any(not source.is_file() for source in sources):
        raise SystemExit('No matching shared art tileset sources found')
    compiled = []
    for source in sources:
        name = source.stem
        with tempfile.TemporaryDirectory(prefix='nyam-tiled-art-') as temporary:
            output = Path(temporary) / (name + '.png')
            subprocess.run([aseprite, '-b', '--script-param', 'source=' + str(source),
                            '--script-param', 'output=' + str(output), '--script',
                            str(ROOT / 'tools/export_tileset_layers.lua')], check=True)
            image = output.read_bytes()
            if image[:8] != b'\x89PNG\r\n\x1a\n':
                raise SystemExit('Invalid exported PNG: ' + str(source))
            width, height = struct.unpack('>II', image[16:24])
            tileset = ET.Element('tileset', version='1.10', tiledversion='1.12.0', name=name,
                                 tilewidth='32', tileheight='32', tilecount=str(width * height // 1024),
                                 columns=str(width // 32))
            ET.SubElement(tileset, 'image', source=name + '.png', width=str(width), height=str(height))
            ET.indent(tileset)
            compiled.append((source, image, ET.tostring(tileset, encoding='utf-8', xml_declaration=True)))
    if not compiled:
        raise SystemExit('No shared art tilesets found')
    for source, image, tileset in compiled:
        source.with_suffix('.png').write_bytes(image)
        source.with_suffix('.tsx').write_bytes(tileset + b'\n')
        print('Exported ' + str(source.with_suffix('').relative_to(ROOT)) + '.{png,tsx}')


if __name__ == '__main__':
    main()
