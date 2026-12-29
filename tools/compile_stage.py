#!/usr/bin/env python3
"""Compile an authored room TMX into the runtime room JSON format."""

import argparse
import math
import base64
import gzip
import json
import re
import struct
import zlib
import xml.etree.ElementTree as ET
from pathlib import Path

from export_assets import validate_sheet


ROOT = Path(__file__).resolve().parents[1]
GAME_ROOT = (ROOT / "design" / "game").resolve()
EXPORT = ROOT / "design/export"
DESIGN_DIR = GAME_ROOT / "rooms"
OUTPUT_DIR = ROOT / "assets" / "data" / "rooms"
GID_MASK = 0x1FFFFFFF
MATERIAL_CODES = {"solid": "s", "platform": "p", "slab": "l", "upper_half": "h"}
MODULE_WIDTH = 20  # Logical world tiles; the outer tile margin is implicit.
MODULE_HEIGHT = 25
AREA_ROOM_WIDTH = 24
AREA_ROOM_HEIGHT = 12
WORLD_TILE_PIXELS = 32
STANDALONE_ROOM_MODULE_HEIGHTS = {26: 11, 30: 16, 15: 6}
JAVA_SOURCE = ROOT / "core" / "src" / "com" / "aramirezochoa" / "nyamnyam" / "screen" / "game" / "core" / "entity"


def enum_values(source_path, enum_name):
    source = source_path.read_text(encoding="utf-8")
    match = re.search(r"public enum " + re.escape(enum_name) + r"\b[^\{]*\{", source)
    if not match:
        raise ValueError("Could not read Java enum " + enum_name)
    start = match.end()
    depth = 1
    end = start
    while end < len(source):
        char = source[end]
        if char == "{":
            depth += 1
        elif char == "}":
            depth -= 1
        elif char == ";" and depth == 1:
            break
        end += 1
    return set(re.findall(r"\b([A-Z][A-Z0-9_]*)\s*(?=[(,;])", source[start:end]))


def read_content_layouts(map_root, width, height, tile_width, tile_height, source_path):
    groups = [group for group in map_root.findall("group") if group.get("name") == "content"]
    if len(groups) > 1:
        raise ValueError("Room TMX may contain only one group named 'content'")
    if not groups:
        return []

    tool_tiles = read_tool_tiles(map_root, source_path)
    layouts = []
    map_pixel_height = height * tile_height
    for layer in groups[0].findall("objectgroup"):
        layout = {"name": layer.get("name", ""), "enemies": []}
        for obj in layer.findall("object"):
            if obj.get("gid") is None:
                raise ValueError("Content objects must use a tile from a tool tileset in " + str(source_path))
            tool = tool_tiles.get(int(obj.get("gid")) & GID_MASK)
            if not tool:
                raise ValueError("Object tile has no tool metadata in " + str(source_path))
            x = float(obj.get("x", "0"))
            y = float(obj.get("y", "0"))
            tile_x = round(x / tile_width)
            tile_y = round((map_pixel_height - y) / tile_height)
            if abs(x - tile_x * tile_width) > 0.001 or abs((map_pixel_height - y) - tile_y * tile_height) > 0.001:
                raise ValueError("Content objects must be aligned to the room grid: " + str(obj.get("name", "")))
            if not (0 <= tile_x < width and 0 <= tile_y < height):
                raise ValueError("Content object outside room bounds: " + str(obj.get("name", "")))

            if tool.get("kind") in ("enemy", "boss"):
                name = tool.get("enemyType")
                facing = read_properties(obj).get("facing", "RIGHT").upper()
                if facing not in ("LEFT", "RIGHT"):
                    raise ValueError("Invalid facing for enemy " + name + ": " + facing)
                layout["enemies"].append({"type": name, "x": tile_x, "y": tile_y, "facing": facing})
            else:
                raise ValueError("Unsupported tool tile kind in content layer: " + str(tool.get("kind")))

        layouts.append(layout)
    return layouts


def read_properties(element):
    result = {}
    properties = element.find("properties")
    if properties is not None:
        for prop in properties.findall("property"):
            result[prop.get("name")] = prop.get("value", prop.text or "")
    return result


def read_footprint(map_root, source_path):
    value = read_properties(map_root).get("footprint")
    if value is None:
        area_piece = (int(map_root.get("width", "0")), int(map_root.get("height", "0"))) in ((18, 11), (18, 23))
        if ((map_root.find("objectgroup[@name='connectors']") is not None and not area_piece
             and int(map_root.get("width", "0")) not in STANDALONE_ROOM_MODULE_HEIGHTS
             and not (int(map_root.get("width", "0")) == AREA_ROOM_WIDTH
                      and float(read_properties(map_root).get("tileMeters", "1")) == 0.5))
                or map_root.find("objectgroup[@name='exclusions']") is not None):
            raise ValueError("Connectors and exclusions require a footprint in " + str(source_path))
        return None  # Pre-modular rooms, including room 7.
    cells = set()
    for item in value.split(";"):
        match = re.fullmatch(r"\s*(\d+)\s*,\s*(\d+)\s*", item)
        if not match:
            raise ValueError("Invalid footprint cell: " + item)
        cell = (int(match.group(1)), int(match.group(2)))
        if cell in cells:
            raise ValueError("Duplicate footprint cell: " + item)
        cells.add(cell)
    if not cells or min(x for x, _ in cells) != 0 or min(y for _, y in cells) != 0:
        raise ValueError("Footprint must be nonempty and start at local x=0,y=0")
    visited = {next(iter(cells))}
    pending = list(visited)
    while pending:
        x, y = pending.pop()
        for neighbor in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
            if neighbor in cells and neighbor not in visited:
                visited.add(neighbor)
                pending.append(neighbor)
    if visited != cells:
        raise ValueError("Footprint is disconnected in " + str(source_path))
    expected_width = MODULE_WIDTH * (max(x for x, _ in cells) + 1) - 2
    expected_height = MODULE_HEIGHT * (max(y for _, y in cells) + 1) - 2
    if (int(map_root.get("width")) != expected_width
            or int(map_root.get("height")) != expected_height):
        raise ValueError("Room size does not match its module footprint in " + str(source_path))
    return [{"x": x, "y": y} for x, y in sorted(cells)]


def connector_slots(footprint):
    cells = {(cell["x"], cell["y"]) for cell in footprint}
    slots = {}
    for side, dx, dy in (("W", -1, 0), ("E", 1, 0), ("S", 0, -1), ("N", 0, 1)):
        edges = [(x, y) for x, y in cells if (x + dx, y + dy) not in cells]
        edges.sort(key=lambda cell: (cell[1], cell[0]) if side in ("W", "E") else (cell[0], cell[1]))
        if len(edges) > 2:
            raise ValueError("More than two exterior slots on side " + side)
        for index, (x, y) in enumerate(edges):
            slots[side + str(index)] = (x, y)
    return slots


def module_at(col, row, height):
    return (col + 1) // MODULE_WIDTH, (height - row) // MODULE_HEIGHT


def read_playable_cells(map_root, footprint, width, height, tile_size, rows):
    occupied = {(cell["x"], cell["y"]) for cell in footprint}
    mask = [[module_at(col, row, height) in occupied for col in range(width)] for row in range(height)]
    groups = map_root.findall("objectgroup[@name='exclusions']")
    if len(groups) > 1:
        raise ValueError("Room TMX may contain only one exclusions layer")
    for obj in groups[0].findall("object") if groups else []:
        if (obj.find("point") is not None or obj.find("polyline") is not None
                or obj.find("ellipse") is not None or obj.find("polygon") is not None
                or obj.get("gid") is not None or float(obj.get("rotation", "0")) != 0):
            raise ValueError("Module exclusion must be a rectangle")
        x, y, w, h = (float(obj.get(key, "0")) for key in ("x", "y", "width", "height"))
        values = (x, y, w, h)
        if (w <= 0 or h <= 0 or x < 0 or y < 0
                or x + w > width * tile_size or y + h > height * tile_size
                or any(abs(v / tile_size - round(v / tile_size)) > 0.001 for v in values)):
            raise ValueError("Module exclusion must fit and align to room tiles")
        covered = [(col, row) for row in range(round(y / tile_size), round((y + h) / tile_size))
                   for col in range(round(x / tile_size), round((x + w) / tile_size))]
        modules = {module_at(col, row, height) for col, row in covered}
        if len(modules) != 1 or not modules.issubset(occupied):
            raise ValueError("Each exclusion must stay inside one occupied module")
        for col, row in covered:
            mask[row][col] = False
    for row in range(height):
        for col in range(width):
            if not mask[row][col] and rows[row][col] != ".":
                raise ValueError("Material lies outside the playable module area")
    return ["".join("1" if cell else "0" for cell in row) for row in mask]


def tile_object_rect(obj, tool, kind, expected_width, expected_height, tile_size):
    """Return the top-left rectangle of a bottom-left aligned technical tile object."""
    gid = int(obj.get("gid", "0"))
    x, bottom, w, h = (float(obj.get(key, "0")) for key in ("x", "y", "width", "height"))
    y = bottom - h
    if (tool.get("kind") != kind or gid & ~GID_MASK or float(obj.get("rotation", "0")) != 0
            or (w, h) != (expected_width, expected_height)
            or any(not math.isfinite(v) or abs(v / tile_size - round(v / tile_size)) > 0.001 for v in (x, y))
            or any(obj.find(shape) is not None for shape in ("polyline", "polygon", "point", "ellipse"))):
        raise ValueError(f"Invalid {kind} tile object {obj.get('id')}: expected unrotated "
                         f"{expected_width}x{expected_height} aligned to the grid")
    return round(x / tile_size) * tile_size, round(y / tile_size) * tile_size, w, h


def read_connectors(map_root, footprint, width, height, tile_size, rows, playable_cells,
                    door_objects, tools, area_piece=False):
    groups = map_root.findall("objectgroup[@name='connectors']")
    if len(groups) > 1:
        raise ValueError("Room TMX may contain only one connectors layer")
    if groups and door_objects:
        raise ValueError("Room TMX cannot mix connectors with door objects in objects")
    if not groups and not door_objects:
        return []
    standalone_room = footprint is None
    tile_meters = float(read_properties(map_root).get("tileMeters", "1"))
    area_room = standalone_room and ((width == AREA_ROOM_WIDTH and tile_meters == 0.5)
                                      or (width == 15 and tile_size == 32))
    if standalone_room:
        module_height = AREA_ROOM_HEIGHT if width == AREA_ROOM_WIDTH and tile_meters == 0.5 else STANDALONE_ROOM_MODULE_HEIGHTS[width]
        footprint = [{"x": 0, "y": module} for module in range(height // module_height)]
    slots = connector_slots(footprint)
    lateral_height = round(2 / tile_meters) if area_room else 3
    front_width = 2 if area_room else 2
    front_height = 2 if area_room else 2 if standalone_room else 3
    def door_module(col, row):
        if standalone_room:
            return 0, (height - 1 - row) // module_height
        return module_at(col, row, height)
    if area_piece and height == 23:
        slots.update({"W1": (0, 0), "E1": (0, 0)})
    doors = {}
    for obj in (groups[0].findall("object") if groups else door_objects):
        if obj.get("gid") is not None:
            if tile_size != WORLD_TILE_PIXELS or tile_meters != 0.5:
                raise ValueError("Door tiles require 32px cells at 0.5m")
            tool = tools.get(int(obj.get("gid")) & GID_MASK, {})
            name = tool.get("slot", "")
            if name in doors:
                raise ValueError("Duplicate connector " + name)
            lateral = name.startswith(("W", "E"))
            x, y, w, h = tile_object_rect(obj, tool, "door", tile_size if lateral else 2 * tile_size,
                                           (4 if lateral else 2) * tile_size, tile_size)
            if lateral:
                doors[name] = (x + (w if name.startswith("E") else 0), y, 0, h)
            else:
                doors[name] = (x, y, w, h)
            continue
        name = obj.get("name", "")
        if name in doors:
            raise ValueError("Duplicate connector " + name)
        if (obj.get("type") != "door" or obj.find("point") is not None
                or obj.find("ellipse") is not None or obj.find("polygon") is not None
                or obj.get("gid") is not None or float(obj.get("rotation", "0")) != 0):
            raise ValueError("Connector must be a door line or rectangle: " + name)
        if name.startswith(("W", "E")):
            line = obj.find("polyline")
            points = line.get("points", "").split() if line is not None else []
            if len(points) != 2:
                raise ValueError("Lateral door must be a vertical grid-aligned line: " + name)
            try:
                start_x, start_y = (float(value) for value in points[0].split(","))
                end_x, end_y = (float(value) for value in points[1].split(","))
            except ValueError:
                raise ValueError("Invalid lateral door line: " + name)
            if (start_x, start_y, end_x, end_y) != (0, 0, 0, lateral_height * tile_size):
                raise ValueError("Lateral door must be a vertical grid-aligned line: " + name)
            doors[name] = (float(obj.get("x", "0")), float(obj.get("y", "0")), 0, lateral_height * tile_size)
        else:
            if obj.find("polyline") is not None:
                raise ValueError("Front door must be a grid-aligned rectangle: " + name)
            doors[name] = tuple(float(obj.get(key, "0")) for key in ("x", "y", "width", "height"))
    result = []
    used_intervals = []
    occupied = {(cell["x"], cell["y"]) for cell in (footprint or [])}
    def outside_module(col, row):
        return (col < 0 or row < 0 or col >= width or row >= height
                or door_module(col, row) not in occupied)

    for name, (x, y, door_w, door_h) in doors.items():
        if name not in slots:
            raise ValueError("Invalid or internal connector slot: " + name)
        side = name[0]
        lateral = side in "WE"
        values = (x, y, door_w, door_h)
        expected = (0, lateral_height) if lateral else (front_width, front_height)
        if (door_w, door_h) != tuple(size * tile_size for size in expected) \
                or any(abs(v / tile_size - round(v / tile_size)) > 0.001 for v in values):
            raise ValueError("Door dimensions must match its format and align to the grid: " + name)
        top_margin = tile_size if lateral and area_room else 0
        if x < 0 or y < -top_margin or x + door_w > width * tile_size or y + door_h > height * tile_size:
            raise ValueError("Connector outside room: " + name)
        col, row = round(x / tile_size), round(y / tile_size)
        rows_high = round(door_h / tile_size)
        if side == "W":
            boundary = x
            inside = [(col, cy) for cy in range(row + (1 if area_room else 0), row + rows_high)]
            outside = [(col - 1, cy) for cy in range(row + (1 if area_room else 0), row + rows_high)]
        elif side == "E":
            boundary = x
            inside = [(col - 1, cy) for cy in range(row + (1 if area_room else 0), row + rows_high)]
            outside = [(col, cy) for cy in range(row + (1 if area_room else 0), row + rows_high)]
        elif side == "N":
            boundary = y
            inside = [(cx, cy) for cy in range(row, row + rows_high) for cx in range(col, col + front_width)]
        else:
            boundary = y + door_h
            inside = [(cx, cy) for cy in range(row, row + rows_high) for cx in range(col, col + front_width)]
        module = slots[name]
        if not inside or not all(0 <= cx < width and 0 <= cy < height
                                 and (not lateral or door_module(cx, cy) == module)
                                 and (standalone_room or playable_cells[cy][cx] == "1")
                                 for cx, cy in inside):
            raise ValueError("Door passage is outside its playable area or blocked: " + name)
        if lateral and not area_room and not all(outside_module(cx, cy) for cx, cy in outside):
            raise ValueError(
                f"Door {name} at TMX coordinates (x={x:g}, y={y:g}) "
                "does not face the physical room boundary"
            )
        start = y if lateral else x
        end = start + (door_h if lateral else door_w)
        if any(other_side == side and other_boundary == boundary and start < other_end and other_start < end
               for other_side, other_boundary, other_start, other_end in used_intervals):
            raise ValueError("Overlapping physical connectors on side " + side)
        used_intervals.append((side, boundary, start, end))
        module_x, module_y = slots[name]
        result.append({"slot": name, "moduleX": module_x, "moduleY": module_y,
                       "x": x, "y": height * tile_size - (y + door_h),
                       "width": door_w, "height": door_h})
    if area_piece:
        for side in ("W", "E"):
            lower = next((door for door in result if door["slot"] == side + "0"), None)
            upper = next((door for door in result if door["slot"] == side + "1"), None)
            if lower and upper and lower["y"] + lower["height"] > upper["y"]:
                raise ValueError("Area lateral slots must be ordered bottom to top: " + side)
    return sorted(result, key=lambda item: item["slot"])


def read_room_objects(map_root, source_path):
    layers = {"portal": "portals", "bubbleEmitter": "bubbleEmitters", "attractor": "attractors"}
    objects = {kind: [] for kind in layers}
    objects["breakable_block"] = []
    objects["fire"] = []
    objects["glass"] = []
    objects["electric_panel"] = []
    objects["door"] = []
    groups = map_root.findall("objectgroup[@name='objects']")
    if len(groups) > 1:
        raise ValueError("Room TMX may contain only one objects layer")

    for kind, layer in layers.items():
        legacy = map_root.findall(f"objectgroup[@name='{layer}']")
        if len(legacy) > 1:
            raise ValueError(f"Room TMX may contain only one {layer} layer")
        if legacy:
            if groups:
                raise ValueError(f"Room TMX cannot mix objects with the {layer} layer")
            objects[kind] = legacy[0].findall("object")

    if groups:
        tool_tiles = read_tool_tiles(map_root, source_path)
        for obj in groups[0].findall("object"):
            kind = obj.get("type", obj.get("class", ""))
            if obj.get("gid") is not None:
                tool = tool_tiles.get(int(obj.get("gid")) & GID_MASK, {})
                if tool.get("kind") in ("breakable_block", "door", "bubbleEmitter", "fire", "glass", "electric_panel", "portal"):
                    kind = tool["kind"]
                elif tool.get("kind") == "bubbleAttractor":
                    kind = "attractor"
            if kind not in objects:
                raise ValueError(f"Unknown class {kind!r} in objects for object ID {obj.get('id')}")
            objects[kind].append(obj)
    return objects


def read_cell_objects(kind, objects, tools, width, height, tile_size, tile_meters, faces, playable):
    if not objects:
        return []
    label = {"breakable_block": "Breakable block", "fire": "Fire", "glass": "Glass", "electric_panel": "Electric panel"}[kind]
    cells = set()
    ids = set()
    result = []
    for obj in objects:
        gid = int(obj.get("gid", "0"))
        x = float(obj.get("x", "0")) / tile_size
        y = height - float(obj.get("y", "0")) / tile_size
        object_id = int(obj.get("id", "0"))
        if (tile_meters != 0.5 or tile_size != 32 or faces is None or gid & ~GID_MASK
                or tools.get(gid, {}).get("kind") != kind
                or float(obj.get("rotation", "0")) != 0
                or any(float(obj.get(key, "0")) != 32 for key in ("width", "height"))
                or not math.isfinite(x) or not math.isfinite(y)
                or abs(x - round(x)) > 0.001 or abs(y - round(y)) > 0.001):
            raise ValueError(f"{label} must be an unrotated 32x32 tool tile aligned to the grid")
        col, bottom = round(x), round(y)
        row = height - 1 - bottom
        if (not 0 <= col < width or not 0 <= row < height or object_id <= 0 or object_id in ids
                or (col, row) in cells or faces["collision"][row][col] != 0
                or (playable is not None and playable[row][col] != "1")):
            raise ValueError(f"{label} needs a unique empty playable cell: {object_id}")
        cells.add((col, row))
        ids.add(object_id)
        placement = {"id": object_id, "x": col, "y": bottom}
        if kind == "fire":
            state = tools[gid].get("initialState", "LIT")
            if state not in ("LIT", "EXTINGUISHED"):
                raise ValueError(f"Invalid fire state for object {object_id}: {state}")
            placement["initialState"] = state
        if kind == "electric_panel":
            pattern = read_properties(obj).get("pattern", tools[gid].get("pattern", "TWO_SAFE"))
            if pattern not in ("ALTERNATING", "TWO_SAFE", "DOUBLE_DISCHARGE"):
                raise ValueError(f"Invalid electric panel pattern for object {object_id}: {pattern}")
            placement["pattern"] = pattern
        result.append(placement)
    return result


def read_portals(objects, width, height, tile_size, tile_meters=1, tools=None):
    result = []
    pairs = {}
    size = max(32, round(tile_size / tile_meters))
    for obj in objects:
        name = obj.get("name", "")
        is_tile = obj.get("gid") is not None
        if is_tile:
            tool = (tools or {}).get(int(obj.get("gid")) & GID_MASK, {})
            tile_object_rect(obj, tool, "portal", size, size, tile_size)
        if ((not is_tile and obj.get("type", obj.get("class")) != "portal")
                or float(obj.get("rotation", "0")) != 0
                or any(obj.find(shape) is not None for shape in ("polyline", "ellipse", "point", "polygon"))
                or any(float(obj.get(key, "0")) != size for key in ("width", "height"))):
            raise ValueError("Portal must be an unrotated square of the required size: " + name)
        label = re.fullmatch(r"([NSEW])([0-9]+)", name)
        if label is None:
            raise ValueError("Portal name must be N/S/E/W followed by a pair number: " + name)
        side, pair_number = label.groups()
        pair = pair_number.lstrip("0") or "0"
        direction = {"N": "UP", "S": "DOWN", "E": "RIGHT", "W": "LEFT"}[side]
        x = float(obj.get("x", "0"))
        y = height * tile_size - float(obj.get("y", "0")) - (0 if is_tile else size)
        if (any(not math.isfinite(v) or abs(v / tile_size - round(v / tile_size)) > 0.001 for v in (x, y))
                or x < 0 or y < 0 or x + size > width * tile_size or y + size > height * tile_size):
            raise ValueError("Portal must fit and align to the room grid: " + name)
        x, y = (round(value / tile_size) * tile_size for value in (x, y))
        result.append({"pair": pair, "x": x, "y": y, "length": size, "direction": direction, "square": True})
        pairs[pair] = pairs.get(pair, 0) + 1
    for pair, count in pairs.items():
        if count != 2:
            raise ValueError("Portal pair requires exactly two mouths: " + pair)
    return result


def read_bubble_emitters(objects, width, height, tile_size, tile_meters, tools):
    result = []
    minimum_length = max(32, round(tile_size / tile_meters))
    for obj in objects:
        if obj.get("gid") is not None:
            if tile_size != WORLD_TILE_PIXELS or tile_meters != 0.5:
                raise ValueError("Bubble emitter tiles require 32px cells at 0.5m")
            tool = tools.get(int(obj.get("gid")) & GID_MASK, {})
            direction = tool.get("direction", "")
            if direction not in ("NORTH", "SOUTH", "EAST", "WEST"):
                raise ValueError("Invalid bubble emitter direction")
            vertical = direction in ("EAST", "WEST")
            x, y, w, h = tile_object_rect(obj, tool, "bubbleEmitter", tile_size if vertical else 2 * tile_size,
                                           2 * tile_size if vertical else tile_size, tile_size)
            if x < 0 or y < 0 or x + w > width * tile_size or y + h > height * tile_size:
                raise ValueError("Bubble emitter tile outside room: " + str(obj.get("id")))
            properties = read_properties(obj)
            kind = properties.get("bubbleType", tool.get("bubbleType", "EMPTY")).upper()
            if kind != "EMPTY":
                raise ValueError("Unsupported bubbleType: " + kind + " (currently EMPTY)")
            # The edge opposite the direction of emission remains the old runtime mouth.
            mouth_x = x + (w if direction == "WEST" else 0)
            mouth_y = height * tile_size - (y if direction == "SOUTH" else y + h)
            emitter = {"type": kind, "direction": direction, "x": mouth_x, "y": mouth_y,
                       "length": 2 * tile_size}
            if "intervalSeconds" in properties:
                interval = float(properties["intervalSeconds"])
                if not math.isfinite(interval) or interval <= 0:
                    raise ValueError("Bubble emitter intervalSeconds must be positive and finite")
                emitter["intervalSeconds"] = interval
            result.append(emitter)
            continue
        name = obj.get("name", "")
        label = re.fullmatch(r"Bubble_(Empty|Spikes|Tornado)_(North|South|East|West)", name)
        line = obj.find("polyline")
        if label is None or line is None or obj.get("gid") is not None or float(obj.get("rotation", "0")) != 0:
            raise ValueError("Bubble emitter requires an unrotated segment named Bubble_<Empty|Spikes|Tornado>_<North|South|East|West>: " + name)
        points = [tuple(float(v) for v in point.split(",")) for point in line.get("points", "").split()]
        if len(points) != 2 or any(len(point) != 2 for point in points):
            raise ValueError("Bubble emitter requires two points: " + name)
        (x0, y0), (x1, y1) = points
        kind, direction = label.groups()
        vertical = direction in ("East", "West")
        if (x0 == x1) == (y0 == y1) or vertical != (x0 == x1):
            raise ValueError("Bubble emitter North/South must be horizontal and East/West vertical: " + name)
        x = float(obj.get("x", "0")) + min(x0, x1)
        y = height * tile_size - float(obj.get("y", "0")) - max(y0, y1)
        length = abs(y1 - y0) if vertical else abs(x1 - x0)
        if (any(not math.isfinite(v) or abs(v / tile_size - round(v / tile_size)) > 0.001 for v in (x, y, length))
                or length < minimum_length or x < 0 or y < 0
                or x + (0 if vertical else length) > width * tile_size
                or y + (length if vertical else 0) > height * tile_size):
            raise ValueError("Bubble emitter must fit the room grid and meet the minimum length: " + name)
        x, y, length = (round(v / tile_size) * tile_size for v in (x, y, length))
        emitter = {"type": kind.upper(), "direction": direction.upper(), "x": x, "y": y, "length": length}
        properties = read_properties(obj)
        if "intervalSeconds" in properties:
            interval = float(properties["intervalSeconds"])
            if not math.isfinite(interval) or interval <= 0:
                raise ValueError("Bubble emitter intervalSeconds must be positive and finite: " + name)
            emitter["intervalSeconds"] = interval
        result.append(emitter)
    return result


def read_attractors(objects, map_root, width, height, tile_width, tile_height, source_path):
    if not objects:
        return []
    tool_tiles = read_tool_tiles(map_root, source_path)
    result = []
    map_pixel_height = height * tile_height
    for obj in objects:
        tool = tool_tiles.get(int(obj.get("gid", "0")) & GID_MASK)
        if not tool or tool.get("kind") != "bubbleAttractor":
            raise ValueError("Room objects must use a bubble attractor tool tile in " + str(source_path))
        x = (float(obj.get("x", "0")) + float(obj.get("width", "0")) / 2) / tile_width
        y = (map_pixel_height - float(obj.get("y", "0")) - float(obj.get("height", "0")) / 2) / tile_height
        if not (0 <= x <= width and 0 <= y <= height):
            raise ValueError("Bubble attractor outside room bounds in " + str(source_path))
        result.append({"x": x, "y": y})
    return result


def read_tool_tiles(map_root, source_path):
    result = {}
    for tileset_ref in map_root.findall("tileset"):
        first_gid = int(tileset_ref.get("firstgid"))
        source = tileset_ref.get("source")
        tileset = tileset_ref
        if source:
            path = (source_path.parent / source).resolve()
            if not path.is_file():
                raise ValueError("Tileset file not found: " + str(path))
            tileset = ET.parse(path).getroot()
        for tile in tileset.findall("tile"):
            properties = read_properties(tile)
            if "kind" in properties:
                result[first_gid + int(tile.get("id"))] = properties
        # Existing rooms can still compile after the authoring palette moves to room-tiles.
        if source and Path(source).name == "room-objects.tsx":
            result[first_gid + 24] = {"kind": "breakable_block"}
    return result


def read_tileset_materials(map_root, source_path):
    materials = {}
    for tileset_ref in map_root.findall("tileset"):
        first_gid = int(tileset_ref.get("firstgid"))
        source = tileset_ref.get("source")
        tileset = tileset_ref
        if source:
            tileset_path = (source_path.parent / source).resolve()
            if not tileset_path.is_file():
                raise ValueError("Tileset file not found: " + str(tileset_path))
            tileset = ET.parse(tileset_path).getroot()
        for tile in tileset.findall("tile"):
            material = read_properties(tile).get("material")
            if material:
                materials[first_gid + int(tile.get("id"))] = material
    if not materials:
        raise ValueError("No tiles with a 'material' property were found")
    return materials


def exported_image(source, image, folder):
    if image is None or not image.get("source"):
        raise ValueError(f"{source}: missing {folder} image source")
    path = (source.parent / image.get("source")).resolve()
    directory = EXPORT / folder
    if not path.is_relative_to(directory) or path.suffix != ".png":
        raise ValueError(f"{source}: expected PNG in design/export/{folder}/: {path}")
    for file in (path, path.with_suffix(".json")):
        if not file.is_file():
            raise ValueError(f"{source}: missing export {file.relative_to(ROOT)}")
    sheet = validate_sheet(path, path.with_suffix(".json"))
    if len(sheet["frames"]) != 1:
        raise ValueError(f"{source}: expected one frame in {path}")
    return path, sheet["meta"]["size"]


def background_key(image):
    parts = image.relative_to(EXPORT / "background").parts
    if len(parts) != 2 or not all(re.fullmatch(r"[a-z0-9_]+", name) for name in (parts[0], image.stem)):
        raise ValueError(f"{image}: expected background/<theme>/<name>.png in snake_case")
    return f"bg_{parts[0]}_{image.stem}"


def tileset_image(source, tileset):
    image = tileset.find("image")
    path, size = exported_image(source, image, "tilesets")
    if path.parent == EXPORT / "tilesets":
        raise ValueError(f"{source}: expected a theme folder under design/export/tilesets/: {path}")
    if (size["w"], size["h"]) != (int(image.get("width", "0")), int(image.get("height", "0"))):
        raise ValueError(f"{source}: invalid tileset PNG dimensions: {path}")
    if (int(tileset.get("tilewidth")), int(tileset.get("tileheight"))) != (WORLD_TILE_PIXELS, WORLD_TILE_PIXELS):
        raise ValueError(f"{source}: visual tilesets require 32x32 cells")
    if int(tileset.get("spacing", "0")) or int(tileset.get("margin", "0")):
        raise ValueError(f"{source}: visual tilesets require zero margin and spacing")
    columns = int(tileset.get("columns"))
    count = int(tileset.get("tilecount"))
    if (columns < 1 or columns * WORLD_TILE_PIXELS > size["w"]
            or count > columns * (size["h"] // WORLD_TILE_PIXELS)):
        raise ValueError(f"{source}: visual tiles outside {path}")
    return path


def read_visual_layers(root, source, width, height):
    backgrounds = root.findall('imagelayer')
    if len(backgrounds) > 1 or any(layer.get('name') != 'background' for layer in backgrounds):
        raise ValueError('Only one root image layer named background is supported')
    background_group = root.find("group[@name='bg_props']")
    if backgrounds and background_group is not None and list(root).index(backgrounds[0]) > list(root).index(background_group):
        raise ValueError('Background image layer must precede bg_props')
    groups = {name: root.findall("group[@name='" + name + "']") for name in ("bg_props", "fg_props")}
    grouped = any(groups.values())
    if grouped:
        if any(len(value) != 1 for value in groups.values()):
            raise ValueError("Exactly one bg_props and one fg_props group are required")
        if any(root.findall("layer[@name='" + name + "']") for name in ("tiles", "props")):
            raise ValueError("Cannot mix grouped props with legacy tiles/props layers")
        layers = {}
        for name, entries in groups.items():
            group = entries[0]
            if any(child.tag != "layer" for child in group):
                raise ValueError("Props groups contain only tile layers")
            if (any(float(group.get(key, "0")) != 0 for key in ("x", "y", "offsetx", "offsety"))
                    or float(group.get("opacity", "1")) != 1 or group.get("visible", "1") != "1"):
                raise ValueError("Props groups must be visible, opaque and aligned to the room grid")
            layers[name] = list(group)
    else:
        legacy = {name: root.findall("layer[@name='" + name + "']") for name in ("tiles", "props")}
        if not any(legacy.values()):
            if backgrounds:
                raise ValueError('Background image requires authored prop groups')
            return None
        if any(len(value) != 1 for value in legacy.values()):
            raise ValueError("Exactly one tiles and one props layer are required")
        layers = legacy
    definitions = {}
    technical_tiles = read_tool_tiles(root, source)
    for reference in root.findall("tileset"):
        path = (source.parent / reference.get("source")).resolve() if reference.get("source") else source
        if not path.is_relative_to(GAME_ROOT):
            raise ValueError(f"Tileset must be inside design/game: {path}")
        tileset = ET.parse(path).getroot() if reference.get("source") else reference
        if tileset.find("image") is None:
            for image in tileset.findall("tile/image"):
                preview = (path.parent / image.get("source", "")).resolve()
                if not preview.is_relative_to(GAME_ROOT) or not preview.is_file():
                    raise ValueError(f"{path}: missing tool image {preview}")
            continue
        image_path = tileset_image(path, tileset)
        relative = image_path.relative_to(ROOT).as_posix()
        first = int(reference.get("firstgid"))
        count, columns = int(tileset.get("tilecount")), int(tileset.get("columns"))
        for local in range(count):
            definitions[first + local] = (relative, local, columns)
    images, palette, ids = [], [], {}
    background = {}
    if backgrounds:
        layer = backgrounds[0]
        if (any(float(layer.get(key, '0')) != 0 for key in ('x', 'y', 'offsetx', 'offsety', 'repeatx', 'repeaty'))
                or any(float(layer.get(key, '1')) != 1 for key in ('opacity', 'parallaxx', 'parallaxy'))):
            raise ValueError('Background must be opaque, non-repeating and aligned to the room origin')
        image = layer.find('image')
        image_path, size = exported_image(source, image, "background")
        key = background_key(image_path)
        if image.get('trans'):
            raise ValueError(f"Background requires a PNG with native alpha: {image_path}")
        if (size["w"], size["h"]) != (width * WORLD_TILE_PIXELS, height * WORLD_TILE_PIXELS):
            raise ValueError('Background PNG must match room dimensions in pixels: ' + str(image_path))
        if layer.get('visible', '1') != '0':
            background = {"backgroundKey": key, "backgroundSource": image_path.relative_to(ROOT).as_posix()}
    result = {}
    for name, entries in layers.items():
        result[name] = []
        for layer in entries:
            if (int(layer.get("width")), int(layer.get("height"))) != (width, height):
                raise ValueError("Visual layer dimensions differ from room: " + name)
            if any(float(layer.get(key, "0")) != 0 for key in ("x", "y", "offsetx", "offsety")):
                raise ValueError("Visual layers must align to the room grid")
            if float(layer.get("opacity", "1")) != 1 or layer.get("visible", "1") != "1":
                raise ValueError("Visual layers must be visible and fully opaque")
            cells = []
            for row_index, row in enumerate(read_layer(layer, width, height)):
                values = []
                for column, gid in enumerate(row):
                    if gid & ~GID_MASK:
                        raise ValueError("Flipped or rotated visual tiles are not supported in this prototype")
                    if gid == 0:
                        values.append(0)
                        continue
                    if gid not in ids:
                        kind = technical_tiles.get(gid, {}).get("kind")
                        if kind in ("breakable_block", "fire", "glass", "electric_panel"):
                            label = {"breakable_block": "Breakable block", "fire": "Fire", "glass": "Glass", "electric_panel": "Electric panel"}[kind]
                            raise ValueError(f"{label} at ({column}, {row_index}) in {name}/{layer.get('name')} "
                                             "must be placed as a tile object in the objects layer")
                        if gid not in definitions:
                            raise ValueError("Unknown visual tile GID: " + str(gid))
                        relative, local, columns = definitions[gid]
                        if relative not in images:
                            images.append(relative)
                        palette.append({"image": images.index(relative), "x": local % columns * WORLD_TILE_PIXELS, "y": local // columns * WORLD_TILE_PIXELS})
                        ids[gid] = len(palette)
                    values.append(ids[gid])
                cells.append(values)
            result[name].append(cells)
    if grouped:
        result = {"bgProps": result["bg_props"], "fgProps": result["fg_props"]}
    else:
        result = {name: entries[0] for name, entries in result.items()}
    return {"images": images, "palette": palette, **result, **background}


def read_face_layers(root, source, width, height):
    layers = {name: [layer for layer in root.findall("layer") if layer.get("name") == name]
              for name in ("terrain", "collision")}
    manual = (root.find("layer[@name='tiles']") is not None
              or root.find("group[@name='bg_props']") is not None)
    if manual and not layers["terrain"]:
        layers["terrain"] = [None]
    if not any(layers.values()):
        return None
    if any(len(value) != 1 for value in layers.values()):
        raise ValueError("Exactly one terrain and one collision layer are required")
    definitions = {}
    room_tile_gids = set()
    collision_ids = {"SOFT": 1, "SOLID": 2}
    for reference in root.findall("tileset"):
        tileset = ET.parse(source.parent / reference.get("source")).getroot() if reference.get("source") else reference
        first = int(reference.get("firstgid"))
        for tile in tileset.findall("tile"):
            gid = first + int(tile.get("id"))
            definitions[gid] = read_properties(tile)
            if reference.get("source") and (source.parent / reference.get("source")).resolve() == (DESIGN_DIR / "tools/room-tiles.tsx").resolve():
                kind = tile.get("type")
                if kind in collision_ids and definitions[gid].get("collisionType") != str(collision_ids[kind]):
                    raise ValueError(f"Invalid collisionType for {kind}")
                if kind not in collision_ids and kind != "BROKEN":
                    raise ValueError(f"Unknown room tile: {kind}")
                room_tile_gids.add(gid)
    result = {}
    broken_cells = []
    for name, empty, prop, valid_values in (("terrain", -1, "borderMask", range(16)),
                                           ("collision", 0, "collisionType", collision_ids.values())):
        layer = layers[name][0]
        if layer is None:
            result[name] = [[empty] * width for _ in range(height)]
            continue
        if int(layer.get("width")) != width or int(layer.get("height")) != height:
            raise ValueError("Layer dimensions differ from room: " + name)
        if any(float(layer.get(key, "0")) != 0 for key in ("offsetx", "offsety", "x", "y")):
            raise ValueError("Directional layers must not have offsets")
        rows = []
        for y, row in enumerate(read_layer(layer, width, height)):
            cells = []
            for x, gid in enumerate(row):
                if gid & ~GID_MASK:
                    raise ValueError("Directional tiles cannot be flipped or rotated at {},{}".format(x,y))
                if not gid:
                    cells.append(empty)
                    continue
                definition = definitions.get(gid, {})
                if name == "collision" and gid not in room_tile_gids:
                    raise ValueError(f"Collision tile at ({x}, {y}) must come from rooms/tools/room-tiles.tsx (gid {gid})")
                if name == "collision" and definition.get("roomTile") == "BROKEN":
                    broken_cells.append({"id": 1000000000 + y * width + x, "x": x, "y": height - 1 - y})
                    cells.append(0)
                    continue
                value = definition.get(prop)
                if (value is None or not re.fullmatch(r"\d+", value)
                        or int(value) not in valid_values):
                    raise ValueError("Invalid {} at {},{}".format(prop,x,y))
                cells.append(int(value))
            rows.append(cells)
        result[name] = rows
    result["brokenCells"] = broken_cells
    return result


def read_layer(layer, width, height):
    if int(layer.get("width", width)) != width or int(layer.get("height", height)) != height:
        raise ValueError("Room layer dimensions must match the map")
    data = layer.find("data")
    if data is None:
        raise ValueError("Room layer has no tile data")

    encoding = data.get("encoding")
    if encoding == "base64":
        raw = base64.b64decode("".join((data.text or "").split()), validate=True)
        compression = data.get("compression")
        if compression == "zlib":
            raw = zlib.decompress(raw)
        elif compression == "gzip":
            raw = gzip.decompress(raw)
        elif compression:
            raise ValueError("Unsupported TMX compression: " + compression)
    elif encoding == "csv":
        values = [int(value.strip()) for value in (data.text or "").split(",") if value.strip()]
        if len(values) != width * height:
            raise ValueError("Room layer tile count does not match its dimensions")
        return [values[y * width:(y + 1) * width] for y in range(height)]
    elif encoding is None:
        values = [int(tile.get("gid", "0")) for tile in data.findall("tile")]
        if len(values) != width * height:
            raise ValueError("Room layer tile count does not match its dimensions")
        return [values[y * width:(y + 1) * width] for y in range(height)]
    else:
        raise ValueError("Unsupported TMX layer encoding: " + encoding)

    expected_bytes = width * height * 4
    if len(raw) != expected_bytes:
        raise ValueError("Room layer data has an unexpected byte length")
    values = struct.unpack("<" + "I" * (width * height), raw)
    return [list(values[y * width:(y + 1) * width]) for y in range(height)]


def validate_room_object_clearance(objects, tools, connectors, blocks, faces, playable,
                                   width, height, tile_size):
    """Validate the reserved interior cells described by the new authoring previews."""
    if faces is None:
        return
    occupied = {(block["x"], height - 1 - block["y"]) for block in blocks}

    def check(col, row, label, *, check_blocks=False):
        if not (0 <= col < width and 0 <= row < height) or (playable is not None and playable[row][col] != "1"):
            raise ValueError(f"{label} reserved cell ({col}, {row}) is outside the playable room")
        if faces["collision"][row][col] != 0 or (check_blocks and (col, row) in occupied):
            raise ValueError(f"{label} reserved cell ({col}, {row}) is obstructed")

    typed_slots = {tools[int(obj.get("gid")) & GID_MASK]["slot"] for obj in objects["door"] if obj.get("gid") is not None}
    for door in connectors or []:
        slot = door["slot"]
        if slot not in typed_slots:
            continue
        col, bottom, w, h = (round(door[key] / tile_size) for key in ("x", "y", "width", "height"))
        row = height - bottom - h
        if slot[0] in "EW":
            preview = col if slot[0] == "W" else col - 1
            access = preview + (1 if slot[0] == "W" else -1)
            for cy in range(row + h - 3, row + h):
                check(preview, cy, "Door " + slot, check_blocks=True)
                check(access, cy, "Door " + slot + " access", check_blocks=True)
        else:
            for cy in range(row, row + h):
                for cx in range(col, col + w):
                    check(cx, cy, "Door " + slot, check_blocks=True)

    # Technical tile objects and rectangular objects occupy their visible authoring footprint.
    # Historical line emitters are not rectangular and retain their legacy validation.
    for kind in ("portal", "bubbleEmitter", "attractor"):
        for obj in objects[kind]:
            if obj.find("polyline") is not None:
                continue
            x, y, w, h = (float(obj.get(key, "0")) for key in ("x", "y", "width", "height"))
            if obj.get("gid") is not None:
                y -= h
            if not all(math.isfinite(v) for v in (x, y, w, h)) or w <= 0 or h <= 0:
                raise ValueError(f"Invalid {kind} object footprint: {obj.get('id')}")
            for row in range(math.floor(y / tile_size), math.ceil((y + h) / tile_size)):
                for col in range(math.floor(x / tile_size), math.ceil((x + w) / tile_size)):
                    check(col, row, f"{kind} object {obj.get('id')}", check_blocks=kind == "bubbleEmitter")


def read_room(room_id):
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_-]*(?:/[A-Za-z0-9][A-Za-z0-9_-]*)*", room_id):
        raise ValueError("Room ID must be a relative room path without traversal")
    source = DESIGN_DIR / (room_id + ".tmx")
    if not source.is_file():
        raise ValueError("Room TMX not found: " + str(source))

    root = ET.parse(source).getroot()
    if root.tag != "map" or root.get("orientation") != "orthogonal" or root.get("infinite") == "1":
        raise ValueError("Room must be a finite orthogonal Tiled map")
    width, height = int(root.get("width")), int(root.get("height"))
    tile_width, tile_height = int(root.get("tilewidth")), int(root.get("tileheight"))
    if tile_width != tile_height:
        raise ValueError("Room tiles must be square")
    tile_meters = float(read_properties(root).get("tileMeters", "1"))
    if tile_meters not in (0.5, 1):
        raise ValueError("Room tileMeters must be 0.5, or 1 for legacy authoring")
    footprint = read_footprint(root, source)

    visual = read_visual_layers(root, source, width, height)
    faces = read_face_layers(root, source, width, height)
    if faces is not None:
        if tile_meters != 0.5:
            raise ValueError("Directional rooms require 0.5 m cells")
        # Structural validators receive physical occupancy, never decorative terrain.
        rows = ["".join("s" if mask else "." for mask in row) for row in faces["collision"]]
    else:
        layers = [layer for layer in root.findall("layer") if layer.get("name") == "room"]
        if len(layers) != 1:
            raise ValueError("Room TMX must contain exactly one tile layer named 'room'")
        tileset_materials = read_tileset_materials(root, source)
        tile_data = read_layer(layers[0], width, height)

        rows = []
        for y, row in enumerate(tile_data):
            encoded_row = []
            for x, gid in enumerate(row):
                gid &= GID_MASK
                if not gid:
                    encoded_row.append(".")
                    continue
                material = tileset_materials.get(gid)
                # Archived authoring maps use the old name; compile it as solid, not a third material.
                if material == "floor":
                    material = "solid"
                code = MATERIAL_CODES.get(material)
                if code is None:
                    raise ValueError("Unsupported material at ({}, {}): {}".format(x, y, material or "<missing>"))
                encoded_row.append(code)
            rows.append("".join(encoded_row))
    playable_cells = read_playable_cells(root, footprint, width, height, tile_width, rows) if footprint is not None else None
    objects = read_room_objects(root, source)
    tools = read_tool_tiles(root, source)
    connectors = read_connectors(root, footprint, width, height, tile_width, rows, playable_cells,
                                 objects["door"], tools) if footprint is not None else None

    if footprint is None and (width in STANDALONE_ROOM_MODULE_HEIGHTS
                              or (width == AREA_ROOM_WIDTH and tile_meters == 0.5)):
        connectors = read_connectors(root, None, width, height, tile_width, rows, None, objects["door"], tools)
    if footprint is None and (width, height) in ((18, 11), (18, 23)):
        connectors = read_connectors(root, [{"x": 0, "y": 0}], width, height, tile_width,
                                     rows, ["1" * width] * height, objects["door"], tools, area_piece=True)
        if height == 11 and any(item["slot"] not in ("W0", "E0") for item in connectors):
            raise ValueError("Small area currently supports lateral connectors only")

    if objects["door"] and connectors is None:
        raise ValueError("Door objects require a room footprint or supported area dimensions")
    result = {
        "format": "nyam-room",
        "version": 1,
        "width": width,
        "height": height,
        "tileSize": tile_width,
        "tileMeters": tile_meters,
        "materials": {code: material.upper() for material, code in MATERIAL_CODES.items() if any(code in row for row in rows)},
        "cells": rows,
        "layoutDefinitions": read_content_layouts(root, width, height, tile_width, tile_height, source),
        "attractors": read_attractors(objects["attractor"], root, width, height, tile_width, tile_height, source),
        "portals": read_portals(objects["portal"], width, height, tile_width, tile_meters, tools),
        "bubbleEmitters": read_bubble_emitters(objects["bubbleEmitter"], width, height, tile_width, tile_meters, tools),
    }
    blocks = read_cell_objects("breakable_block", objects["breakable_block"], tools, width, height,
                               tile_width, tile_meters, faces, playable_cells)
    if faces is not None:
        for block in faces.pop("brokenCells"):
            if playable_cells is not None and playable_cells[height - 1 - block["y"]][block["x"]] != "1":
                raise ValueError(f"Breakable block needs an empty playable cell: {block['id']}")
            blocks.append(block)
    fires = read_cell_objects("fire", objects["fire"], tools, width, height,
                              tile_width, tile_meters, faces, playable_cells)
    glass = read_cell_objects("glass", objects["glass"], tools, width, height,
                              tile_width, tile_meters, faces, playable_cells)
    electric_panels = read_cell_objects("electric_panel", objects["electric_panel"], tools, width, height,
                                        tile_width, tile_meters, faces, playable_cells)
    occupied_ids, occupied_cells = set(), set()
    for item in blocks + fires + glass + electric_panels:
        cell = (item["x"], item["y"])
        if item["id"] in occupied_ids or cell in occupied_cells:
            raise ValueError("Cell objects must have unique IDs and cells")
        occupied_ids.add(item["id"])
        occupied_cells.add(cell)
    if fires:
        result["fires"] = fires
    if glass:
        result["glass"] = glass
    if electric_panels:
        result["electricPanels"] = electric_panels
    validate_room_object_clearance(objects, tools, connectors, blocks, faces,
                                   playable_cells, width, height, tile_width)
    if blocks:
        result["breakableBlocks"] = blocks
    if faces is not None:
        result["version"] = 2
        result["terrainTheme"] = read_properties(root).get("terrainTheme", "rd")
        if not re.fullmatch(r"[a-z][a-z0-9_]*", result["terrainTheme"]):
            raise ValueError("Invalid terrain theme ID")
        result.update(faces)
        if playable_cells is not None:
            for y in range(height):
                for x in range(width):
                    if playable_cells[y][x] == "0" and (faces["terrain"][y][x] >= 0 or faces["collision"][y][x]):
                        raise ValueError("Terrain/collision outside playable area")
    if visual is not None:
        result["version"] = 4 if "bgProps" in visual else 3
        if "backgroundKey" in visual:
            result["version"] = 5
        result["visual"] = visual
    if footprint is None and connectors:
        result["connectors"] = connectors
    if footprint is not None:
        result["footprint"] = footprint
        result["connectors"] = connectors
        result["playableCells"] = playable_cells

    return result


def package_visual_images(rooms):
    """Resolve referenced art to stable runtime paths after room validation."""
    images = {}
    for room in rooms:
        visual = room.get("visual")
        if visual is None:
            continue
        background = visual.pop("backgroundSource", None)
        if background is not None:
            source = ROOT / background
            path = "data/game/backgrounds/" + visual["backgroundKey"] + ".png"
            data = source.read_bytes()
            if path in images and images[path] != data:
                raise ValueError("Duplicate room background key: " + visual["backgroundKey"])
            images[path] = data
        for index, source in enumerate(visual["images"]):
            source_path = ROOT / source
            data = source_path.read_bytes()
            relative = source_path.relative_to(EXPORT / "tilesets")
            path = "data/areas/tilesets/" + relative.as_posix()
            images[path] = data
            visual["images"][index] = path
    return images


def prune_visual_images():
    """Remove generated PNGs only after checking every runtime data package."""
    data_dir = ROOT / "assets" / "data"
    image_dir = data_dir / "areas" / "tilesets"
    referenced = set()

    def collect(value):
        if isinstance(value, str):
            referenced.add(value)
        elif isinstance(value, dict):
            for child in value.values():
                collect(child)
        elif isinstance(value, list):
            for child in value:
                collect(child)

    # Parse everything before deleting anything; malformed packages abort cleanup.
    for source in sorted(data_dir.rglob("*.json")):
        collect(json.loads(source.read_text(encoding="utf-8")))
    removed = 0
    for image in sorted(image_dir.rglob("*.png")):
        if image.relative_to(ROOT / "assets").as_posix() not in referenced:
            image.unlink()
            removed += 1
    if removed:
        print(f"Removed {removed} unused tileset PNGs")


def compile_room(room_id, force=False):
    if len(room_id.split("/")) >= 3 and room_id.split("/")[1] in ("1x1", "1x2"):
        raise ValueError("Areas are bundled; use make compile-area AREA=" + room_id.split("/")[0] + " FORCE=1")
    result = read_room(room_id)
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    target = OUTPUT_DIR / (room_id + ".json")
    if target.exists() and not force:
        raise ValueError("Room JSON already exists; pass --force to replace it: " + str(target))
    images = package_visual_images([result])
    for path, data in images.items():
        image_target = ROOT / "assets" / path
        image_target.parent.mkdir(parents=True, exist_ok=True)
        image_target.write_bytes(data)
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(result, separators=(",", ":")) + "\n", encoding="utf-8")
    prune_visual_images()
    print("Compiled room " + room_id + " to " + str(target.relative_to(ROOT)))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("room", help="Piece path, for example the_lobby/common/1x1/shelves or prototype_v1/room_01")
    parser.add_argument("--force", action="store_true", help="Replace an existing room JSON")
    args = parser.parse_args()
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_-]*(?:/[A-Za-z0-9][A-Za-z0-9_-]*)*", args.room):
        parser.error("Room path segments must contain only letters, digits, _ or -")
    compile_room(args.room, args.force)


if __name__ == "__main__":
    main()
