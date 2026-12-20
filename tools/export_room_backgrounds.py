#!/usr/bin/env python3
"""Export static room walls to versioned PNGs selectable as Tiled image layers."""

import re
import shutil
import struct
import subprocess
import tempfile
from pathlib import Path

from export_tiled_tilesets import ROOT, SOURCE, TARGET


def main():
    aseprite = shutil.which('aseprite')
    if not aseprite:
        raise SystemExit('Aseprite must be available on PATH')
    compiled = []
    for source in sorted(SOURCE.glob('*/background/room_*.aseprite')):
        theme = source.parent.parent.name
        match = re.fullmatch(r'room_([1-9][0-9]*)x([1-9][0-9]*)(?:_[A-Za-z0-9_-]+)?', source.stem)
        if match is None or not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9_-]*', theme):
            raise SystemExit('Invalid room background name: ' + str(source))
        width, height = (int(value) for value in match.groups())
        with tempfile.TemporaryDirectory(prefix='nyam-room-background-') as temporary:
            output = Path(temporary) / 'wall.png'
            subprocess.run([aseprite, '-b', '--script-param', 'source=' + str(source),
                            '--script-param', 'output=' + str(output), '--script',
                            str(ROOT / 'tools/export_tileset_layers.lua')], check=True)
            data = output.read_bytes()
            if data[:8] != b'\x89PNG\r\n\x1a\n' or struct.unpack('>II', data[16:24]) != (768 * width, 384 * height):
                raise SystemExit(f'{source.name} requires a {768 * width}x{384 * height} canvas')
            compiled.append((TARGET / theme / 'background' / (source.stem + '.png'), data))
    for target, data in compiled:
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)
        print('Exported ' + str(target.relative_to(ROOT)))


if __name__ == '__main__':
    main()
