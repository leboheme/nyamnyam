#!/usr/bin/env python3
"""Generate technical 16 px terrain/collision palettes for Tiled authoring."""

from pathlib import Path
import struct
import xml.etree.ElementTree as ET
import zlib

ROOT = Path(__file__).resolve().parents[1]
TARGET = ROOT / 'design/game/legacy/room-tools'


def write_png(path, width, height, pixels):
    def chunk(kind, data):
        return (struct.pack('>I', len(data)) + kind + data
                + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff))
    rows = b''.join(b'\0' + bytes(pixels[y * width * 4:(y + 1) * width * 4])
                    for y in range(height))
    path.write_bytes(b'\x89PNG\r\n\x1a\n'
                     + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
                     + chunk(b'IDAT', zlib.compress(rows)) + chunk(b'IEND', b''))


def palette(name, masks, collision=False):
    columns, width = 4, 64
    height = ((len(masks) + columns - 1) // columns) * 16
    pixels = bytearray(width * height * 4)
    tileset = ET.Element('tileset', {'version': '1.10', 'tiledversion': '1.12.0',
                                    'name': name, 'tilewidth': '16', 'tileheight': '16',
                                    'tilecount': str(len(masks)), 'columns': str(columns)})
    ET.SubElement(tileset, 'image', {'source': name + '.png', 'width': str(width), 'height': str(height)})
    for index, mask in enumerate(masks):
        top = bool(mask & 1)
        right = bool(mask & (4 if collision else 2))
        bottom = False if collision else bool(mask & 4)
        left = bool(mask & (2 if collision else 8))
        sides = [side for side, enabled in [('top', top), ('right', right),
                                            ('bottom', bottom), ('left', left)] if enabled]
        tile = ET.SubElement(tileset, 'tile', {'id': str(index),
                                            'type': 'collision' if collision else 'terrain'})
        properties = ET.SubElement(tile, 'properties')
        ET.SubElement(properties, 'property', {'name': 'collisionMask' if collision else 'borderMask',
                                              'type': 'int', 'value': str(mask)})
        ET.SubElement(properties, 'property', {'name': 'faces' if collision else 'borders',
                                              'value': ','.join(sides) or 'none'})
        thickness = 2 if collision else 1
        for y in range(16):
            for x in range(16):
                edge = ((top and y < thickness) or (bottom and y >= 16 - thickness)
                        or (left and x < thickness) or (right and x >= 16 - thickness))
                color = ((240, 40, 50, 255) if edge else (0, 0, 0, 0)) if collision else (
                    (25, 25, 25, 255) if edge else (174, 174, 174, 255))
                px, py = (index % columns) * 16 + x, (index // columns) * 16 + y
                offset = (py * width + px) * 4
                pixels[offset:offset + 4] = bytes(color)
    write_png(TARGET / (name + '.png'), width, height, pixels)
    ET.indent(tileset, space=' ')
    ET.ElementTree(tileset).write(TARGET / (name + '.tsx'), encoding='UTF-8', xml_declaration=True)


def main():
    palette('terrain-16', list(range(16)))
    palette('collision-16', list(range(1, 8)), collision=True)
    print('Created terrain-16 (16 combinations) and collision-16 (7 combinations)')


if __name__ == '__main__':
    main()
