package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.Constant;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Random;

/**
 * Loads a compiled room config and creates a mutable runtime instance.
 */
public class RoomLoader {

    private final Json json;

    public RoomLoader() {
        json = new Json();
        json.setIgnoreUnknownFields(true);
    }

    public RoomInstance load(String internalPath) {
        return load(internalPath, null);
    }

    public RoomInstance load(String internalPath, String layoutName) {
        RoomConfig config = json.fromJson(RoomConfig.class, Gdx.files.internal(internalPath));
        return create(config, internalPath, layoutName);
    }

    /** Select once at placement creation; revisiting keeps the chosen instance and layout. */
    public RoomInstance createRandom(RoomConfig config, String internalPath, Random random) {
        String layout = null;
        if (config.layoutDefinitions != null && config.layoutDefinitions.length > 0) {
            Set<String> names = new HashSet<String>();
            for (RoomLayoutDefinition definition : config.layoutDefinitions) {
                if (definition == null || definition.name == null || !names.add(definition.name)) {
                    throw new IllegalArgumentException("Random layouts require unique names: " + internalPath);
                }
            }
            layout = config.layoutDefinitions[random.nextInt(config.layoutDefinitions.length)].name;
        }
        return create(config, internalPath, layout);
    }

    public RoomInstance create(RoomConfig config, String internalPath, String layoutName) {
        if (!"nyam-room".equals(config.format) || (config.version < 1 || config.version > 5)) {
            throw new IllegalArgumentException("Unsupported room format in " + internalPath);
        }
        if (config.width <= 0 || config.height <= 0 || config.tileSize <= 0
                || (config.tileMeters != 1f && config.tileMeters != Constant.TILE_SIZE)) {
            throw new IllegalArgumentException("Room dimensions and tile size must be positive: " + internalPath);
        }
        if (config.materials == null || config.cells == null || config.cells.length != config.height) {
            throw new IllegalArgumentException("Room cells or materials are invalid: " + internalPath);
        }

        Map<Character, RoomMaterial> materialCodes = new HashMap<Character, RoomMaterial>();
        for (Map.Entry<String, RoomMaterial> material : config.materials.entrySet()) {
            String code = material.getKey();
            if (code == null || code.length() != 1 || ".".equals(code) || material.getValue() == null) {
                throw new IllegalArgumentException("Invalid material code in " + internalPath);
            }
            materialCodes.put(code.charAt(0), material.getValue());
        }

        RoomMaterial[][] materials = new RoomMaterial[config.height][config.width];
        for (int y = 0; y < config.height; y++) {
            String row = config.cells[y];
            if (row == null || row.length() != config.width) {
                throw new IllegalArgumentException("Room row " + y + " does not match its width: " + internalPath);
            }
            for (int x = 0; x < config.width; x++) {
                char code = row.charAt(x);
                if (code == '.') {
                    continue;
                }
                RoomMaterial material = materialCodes.get(code);
                if (material == null) {
                    throw new IllegalArgumentException("Unknown material code at " + x + "," + y + " in " + internalPath);
                }
                if (material == RoomMaterial.UPPER_HALF && config.tileMeters != 1f) {
                    throw new IllegalArgumentException("Half tiles are only supported in legacy catalogs: " + internalPath);
                }
                // Older catalogs may still contain the retired rebound tile.
                if (material != RoomMaterial.REBOUND) materials[y][x] = material;
            }
        }

        if (config.version >= 2) {
            if (config.tileMeters != Constant.TILE_SIZE || config.terrain == null || config.collision == null
                    || config.terrain.length != config.height || config.collision.length != config.height)
                throw new IllegalArgumentException("Invalid directional room grids: " + internalPath);
            for (int y = 0; y < config.height; y++) {
                if (config.terrain[y] == null || config.collision[y] == null
                        || config.terrain[y].length != config.width || config.collision[y].length != config.width)
                    throw new IllegalArgumentException("Invalid directional room row: " + internalPath);
                for (int x = 0; x < config.width; x++) {
                    if (config.terrain[y][x] < -1 || config.terrain[y][x] > 15)
                        throw new IllegalArgumentException("Invalid terrain border mask");
                    TileType.fromMask(config.collision[y][x]);
                    materials[y][x] = config.terrain[y][x] < 0 ? null : RoomMaterial.DEFAULT;
                }
            }
        }

        if (config.version >= 3) {
            if (config.visual == null) throw new IllegalArgumentException("Missing authored room visuals: " + internalPath);
            if (config.version == 3) {
                config.visual.bgProps = new int[][][] {config.visual.tiles, config.visual.props};
                config.visual.fgProps = new int[0][][];
            }
            config.visual.validate(config.width, config.height);
        } else if (config.visual != null) {
            throw new IllegalArgumentException("Authored visuals require room version 3 to 5");
        }

        RoomLayout layout = loadLayout(config, internalPath, layoutName);
        Array<RoomAttractor> attractors = new Array<RoomAttractor>();
        if (config.attractors != null) {
            for (RoomAttractorConfig attractor : config.attractors) {
                if (attractor == null || attractor.x < 0 || attractor.x > config.width
                        || attractor.y < 0 || attractor.y > config.height) {
                    throw new IllegalArgumentException("Invalid bubble attractor in " + internalPath);
                }
                attractors.add(new RoomAttractor(attractor.x * config.tileMeters + Constant.TILE_SIZE,
                        attractor.y * config.tileMeters + Constant.TILE_SIZE,
                        config.tileMeters == Constant.TILE_SIZE ? 4 * config.tileMeters : 64f / config.tileSize,
                        config.tileMeters == Constant.TILE_SIZE ? 4 * config.tileMeters : 64f / config.tileSize));
            }
        }
        Array<RoomModule> footprint = loadFootprint(config, internalPath);
        Array<RoomConnector> connectors = loadConnectors(config, footprint, internalPath);
        boolean[][] playableCells = loadPlayableCells(config, materials, footprint, internalPath);
        if (config.version >= 2) {
            for (int y = 0; y < config.height; y++) for (int x = 0; x < config.width; x++) {
                if (!playableCells[y][x] && config.collision[y][x] != 0)
                    throw new IllegalArgumentException("Collision outside playable room");
            }
        }
        int subdivisions = Math.round(config.tileMeters / Constant.TILE_SIZE);
        if (subdivisions > 1) {
            RoomMaterial[][] expanded = new RoomMaterial[config.height * subdivisions][config.width * subdivisions];
            boolean[][] expandedPlayable = new boolean[config.height * subdivisions][config.width * subdivisions];
            for (int y = 0; y < config.height; y++) {
                for (int x = 0; x < config.width; x++) {
                    RoomMaterial material = materials[y][x];
                    for (int dy = 0; dy < subdivisions; dy++) {
                        for (int dx = 0; dx < subdivisions; dx++) {
                            RoomMaterial cell = material;
                            if (material == RoomMaterial.UPPER_HALF) cell = dy == 0 ? RoomMaterial.SOLID : null;
                            if ((material == RoomMaterial.PLATFORM || material == RoomMaterial.SLAB) && dy > 0) cell = null;
                            expanded[y * subdivisions + dy][x * subdivisions + dx] = cell;
                            expandedPlayable[y * subdivisions + dy][x * subdivisions + dx] = playableCells[y][x];
                        }
                    }
                }
            }
            materials = expanded;
            playableCells = expandedPlayable;
        }
        RoomInstance room = new RoomInstance(config.width * subdivisions, config.height * subdivisions, Constant.TILE_SIZE, materials, layout, attractors,
                footprint, connectors, playableCells, loadPortals(config, internalPath), loadBubbleEmitters(config, internalPath), config.version >= 2 ? config.terrain : null,
                config.version >= 2 ? config.collision : null, config.terrainTheme, config.visual);
        Set<Integer> ids = new HashSet<>();
        Set<Integer> cells = new HashSet<>();
        if (config.breakableBlocks != null) {
            for (BreakableBlockConfig block : config.breakableBlocks) {
                if (block == null) throw new IllegalArgumentException("Invalid breakable block: " + internalPath);
                validateCellObject(room, config.tileMeters, block.id, block.x, block.y, ids, cells, "Breakable block", internalPath);
                room.getBreakableBlocks().add(new BreakableBlockSpawn(block.id, block.x, block.y));
            }
        }
        if (config.electricPanels != null) {
            for (ElectricPanelConfig panel : config.electricPanels) {
                if (panel == null || panel.pattern == null) throw new IllegalArgumentException("Invalid electric panel: " + internalPath);
                validateCellObject(room, config.tileMeters, panel.id, panel.x, panel.y, ids, cells, "Electric panel", internalPath);
                room.getElectricPanels().add(new ElectricPanelSpawn(panel.id, panel.x, panel.y, panel.pattern));
            }
        }
        if (config.glass != null) {
            for (GlassConfig glass : config.glass) {
                if (glass == null) throw new IllegalArgumentException("Invalid glass: " + internalPath);
                validateCellObject(room, config.tileMeters, glass.id, glass.x, glass.y, ids, cells, "Glass", internalPath);
                room.getGlass().add(new GlassSpawn(glass.id, glass.x, glass.y));
            }
        }
        if (config.fires != null) {
            for (FireConfig fire : config.fires) {
                if (fire == null || fire.initialState == null) throw new IllegalArgumentException("Invalid fire: " + internalPath);
                validateCellObject(room, config.tileMeters, fire.id, fire.x, fire.y, ids, cells, "Fire", internalPath);
                room.getFires().add(new FireSpawn(fire.id, fire.x, fire.y, fire.initialState));
            }
        }
        return room;
    }

    private void validateCellObject(RoomInstance room, float tileMeters, int id, int x, int y,
                                    Set<Integer> ids, Set<Integer> cells, String label, String path) {
        if (tileMeters != Constant.TILE_SIZE || id <= 0 || x < 0 || x >= room.getWidth()
                || y < 0 || y >= room.getHeight() || !ids.add(id) || !cells.add(y * room.getWidth() + x))
            throw new IllegalArgumentException("Invalid " + label + ": " + path);
        int row = room.getHeight() - 1 - y;
        if (!room.isPlayableAt(x, row) || room.getCollisionTypeAt(x, row) != TileType.NO_BLOCK)
            throw new IllegalArgumentException(label + " needs an empty playable cell: " + path);
    }

    private Array<RoomBubbleEmitter> loadBubbleEmitters(RoomConfig config, String path) {
        Array<RoomBubbleEmitter> result = new Array<RoomBubbleEmitter>();
        if (config.bubbleEmitters == null) return result;
        int minimumLength = Math.max(32, Math.round(config.tileSize / config.tileMeters));
        for (RoomBubbleEmitterConfig emitter : config.bubbleEmitters) {
            if (emitter == null || emitter.type == null || emitter.direction == null
                    || !Float.isFinite(emitter.x) || !Float.isFinite(emitter.y) || !Float.isFinite(emitter.length)
                    || (emitter.intervalSeconds != null
                            && (!Float.isFinite(emitter.intervalSeconds) || emitter.intervalSeconds <= 0))
                    || emitter.x < 0 || emitter.y < 0 || emitter.length < minimumLength
                    || emitter.x % config.tileSize != 0 || emitter.y % config.tileSize != 0
                    || emitter.length % config.tileSize != 0
                    || emitter.x + (emitter.direction.x == 0 ? emitter.length : 0) > config.width * config.tileSize
                    || emitter.y + (emitter.direction.x != 0 ? emitter.length : 0) > config.height * config.tileSize) {
                throw new IllegalArgumentException("Invalid bubble emitter: " + path);
            }
            result.add(new RoomBubbleEmitter(emitter, config.tileSize / config.tileMeters));
        }
        return result;
    }

    private Array<RoomPortal> loadPortals(RoomConfig config, String path) {
        Array<RoomPortal> result = new Array<RoomPortal>();
        Map<String, Array<RoomPortal>> pairs = new HashMap<String, Array<RoomPortal>>();
        if (config.portals == null) return result;
        int portalSize = Math.max(32, Math.round(config.tileSize / config.tileMeters));
        for (RoomPortalConfig portal : config.portals) {
            if (portal == null || portal.pair == null || portal.pair.trim().isEmpty()
                    || portal.direction == null
                    || !Float.isFinite(portal.x) || !Float.isFinite(portal.y)
                    || !Float.isFinite(portal.length) || portal.length <= 0
                    || portal.x < 0 || portal.y < 0
                    || !portal.square || portal.length != portalSize
                    || portal.x + portal.length > config.width * config.tileSize
                    || portal.y + portal.length > config.height * config.tileSize
                    || portal.x % config.tileSize != 0 || portal.y % config.tileSize != 0
                    || portal.length % config.tileSize != 0) {
                throw new IllegalArgumentException("Invalid room portal: " + path);
            }
            RoomPortal endpoint = new RoomPortal(portal, config.tileSize / config.tileMeters);
            result.add(endpoint);
            Array<RoomPortal> pair = pairs.get(portal.pair);
            if (pair == null) {
                pair = new Array<RoomPortal>();
                pairs.put(portal.pair, pair);
            }
            pair.add(endpoint);
        }
        for (Array<RoomPortal> pair : pairs.values()) {
            if (pair.size != 2 || pair.first().getLength() != pair.peek().getLength()) {
                throw new IllegalArgumentException("Portal pair requires two matching mouths: " + path);
            }
            pair.first().connect(pair.peek());
            pair.peek().connect(pair.first());
        }
        return result;
    }

    private boolean[][] loadPlayableCells(RoomConfig config, RoomMaterial[][] materials,
                                          Array<RoomModule> footprint, String path) {
        boolean[][] result = new boolean[config.height][config.width];
        if (config.playableCells == null) {
            if (config.footprint != null) {
                throw new IllegalArgumentException("Modular room requires a playable area: " + path);
            }
            for (int y = 0; y < config.height; y++) {
                for (int x = 0; x < config.width; x++) result[y][x] = true;
            }
            return result;
        }
        if (config.playableCells.length != config.height) {
            throw new IllegalArgumentException("Invalid playable area rows: " + path);
        }
        Set<String> occupied = new HashSet<String>();
        for (RoomModule module : footprint) occupied.add(module.getX() + "," + module.getY());
        for (int y = 0; y < config.height; y++) {
            String row = config.playableCells[y];
            if (row == null || row.length() != config.width) {
                throw new IllegalArgumentException("Invalid playable area row width: " + path);
            }
            for (int x = 0; x < config.width; x++) {
                char code = row.charAt(x);
                if (code != '0' && code != '1') {
                    throw new IllegalArgumentException("Invalid playable area cell: " + path);
                }
                if (code == '0' && materials[y][x] != null) {
                    throw new IllegalArgumentException("Excluded area contains material: " + path);
                }
                int moduleX = (x + 1) / RoomModule.WIDTH_TILES;
                int moduleY = (config.height - y) / RoomModule.HEIGHT_TILES;
                if (code == '1' && !occupied.contains(moduleX + "," + moduleY)) {
                    throw new IllegalArgumentException("Playable area extends outside the footprint: " + path);
                }
                result[y][x] = code == '1';
            }
        }
        return result;
    }

    private Array<RoomModule> loadFootprint(RoomConfig config, String path) {
        Array<RoomModule> result = new Array<RoomModule>();
        if (config.footprint == null) {
            if ((config.connectors != null && !((config.width == 18 && (config.height == 11 || config.height == 23))
                    || config.width == 26 || config.width == 30 || config.width * config.tileMeters == Constant.AREA_ROOM_TILES_WIDTH * Constant.TILE_SIZE)) || config.playableCells != null) {
                throw new IllegalArgumentException("Connectors and playable area require a footprint: " + path);
            }
            int modules = 1;
            if (config.width * config.tileMeters == Constant.AREA_ROOM_TILES_WIDTH * Constant.TILE_SIZE) {
                modules = Math.round(config.height * config.tileMeters / (Constant.AREA_ROOM_TILES_HEIGHT * Constant.TILE_SIZE));
            } else if (config.width == 26) {
                modules = config.height / 11;
            } else if (config.width == 30) {
                modules = config.height / 16;
            }
            for (int y = 0; y < modules; y++) result.add(new RoomModule(0, y));
            return result;
        }
        Set<String> cells = new HashSet<String>();
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = 0;
        int maxY = 0;
        for (RoomModuleConfig module : config.footprint) {
            if (module == null || module.x < 0 || module.y < 0
                    || !cells.add(module.x + "," + module.y)) {
                throw new IllegalArgumentException("Invalid or duplicate footprint cell: " + path);
            }
            minX = Math.min(minX, module.x);
            minY = Math.min(minY, module.y);
            maxX = Math.max(maxX, module.x);
            maxY = Math.max(maxY, module.y);
            result.add(new RoomModule(module.x, module.y));
        }
        if (minX != 0 || minY != 0) {
            throw new IllegalArgumentException("Footprint must start at 0,0: " + path);
        }
        if (config.width != (maxX + 1) * RoomModule.WIDTH_TILES - 2
                || config.height != (maxY + 1) * RoomModule.HEIGHT_TILES - 2) {
            throw new IllegalArgumentException("Room size does not match its footprint: " + path);
        }
        Set<String> reached = new HashSet<String>();
        reached.add(result.first().getX() + "," + result.first().getY());
        boolean changed;
        do {
            changed = false;
            for (RoomModule module : result) {
                String key = module.getX() + "," + module.getY();
                if (!reached.contains(key) && (reached.contains((module.getX() - 1) + "," + module.getY())
                        || reached.contains((module.getX() + 1) + "," + module.getY())
                        || reached.contains(module.getX() + "," + (module.getY() - 1))
                        || reached.contains(module.getX() + "," + (module.getY() + 1)))) {
                    reached.add(key);
                    changed = true;
                }
            }
        } while (changed);
        if (reached.size() != cells.size()) {
            throw new IllegalArgumentException("Disconnected footprint: " + path);
        }
        return result;
    }

    private Array<RoomConnector> loadConnectors(RoomConfig config, Array<RoomModule> footprint, String path) {
        Array<RoomConnector> result = new Array<RoomConnector>();
        if (config.connectors == null) return result;
        Set<String> slots = new HashSet<String>();
        Set<String> cells = new HashSet<String>();
        for (RoomModule module : footprint) cells.add(module.getX() + "," + module.getY());
        for (RoomConnectorConfig connector : config.connectors) {
            if (connector == null || connector.slot == null || !connector.slot.matches("[WESN][01]")
                    || !slots.add(connector.slot)) {
                throw new IllegalArgumentException("Invalid or duplicate connector slot: " + path);
            }
            char side = connector.slot.charAt(0);
            if (config.width == 18 && config.height == 11 && side != 'W' && side != 'E') {
                throw new IllegalArgumentException("Small area supports lateral connectors only: " + path);
            }
            int x = connector.moduleX, y = connector.moduleY;
            int dx = side == 'W' ? -1 : side == 'E' ? 1 : 0;
            int dy = side == 'S' ? -1 : side == 'N' ? 1 : 0;
            if (!cells.contains(x + "," + y) || cells.contains((x + dx) + "," + (y + dy))) {
                throw new IllegalArgumentException("Connector is not on an exterior module edge: " + path);
            }
            int index = 0;
            for (RoomModule module : footprint) {
                int mx = module.getX(), my = module.getY();
                if (!cells.contains((mx + dx) + "," + (my + dy))
                        && (side == 'W' || side == 'E' ? my < y : mx < x)) index++;
            }
            boolean localFullArea = config.footprint == null && config.width == 18 && config.height == 23;
            if (localFullArea && (side == 'N' || side == 'S') && connector.slot.charAt(1) != '0') {
                throw new IllegalArgumentException("Full area has a single north/south slot: " + path);
            }
            if (!(localFullArea && (side == 'W' || side == 'E')) && index != connector.slot.charAt(1) - '0') {
                throw new IllegalArgumentException("Connector slot index does not match footprint: " + path);
            }
            float limitX = config.width * config.tileSize;
            float limitY = config.height * config.tileSize;
            boolean lateral = side == 'W' || side == 'E';
            boolean areaRoom = config.width * config.tileMeters == Constant.AREA_ROOM_TILES_WIDTH * Constant.TILE_SIZE
                    && config.tileSize / config.tileMeters == Constant.WORLD_PIXELS_PER_METER;
            boolean compactFrontDoor = config.width == 26 || config.width == 30;
            float expectedWidth = (lateral ? 0 : areaRoom ? 1 : 2) * config.tileSize / config.tileMeters;
            float expectedHeight = (areaRoom ? (lateral ? 2 : 1)
                    : !lateral && compactFrontDoor ? 2 : 3) * config.tileSize / config.tileMeters;
            if (!Float.isFinite(connector.x) || !Float.isFinite(connector.y)
                    || !Float.isFinite(connector.width) || !Float.isFinite(connector.height)
                    || connector.width != expectedWidth || connector.height != expectedHeight
                    || Math.abs(connector.x / config.tileSize - Math.round(connector.x / config.tileSize)) > 0.001f
                    || Math.abs(connector.y / config.tileSize - Math.round(connector.y / config.tileSize)) > 0.001f
                    || connector.x < 0 || connector.y < 0
                    || connector.x + connector.width > limitX
                    || connector.y + connector.height > limitY + (lateral && areaRoom ? config.tileSize : 0)) {
                throw new IllegalArgumentException("Invalid physical connector coordinates: " + path);
            }
            result.add(new RoomConnector(connector, config.tileSize / config.tileMeters));
        }
        if (config.footprint == null && config.width == 18 && config.height == 23) {
            for (RoomConnector lower : result) {
                for (int i = 0; i < result.size; i++) {
                    RoomConnector upper = result.get(i);
                    if ((lower.getSlot().equals("W0") && upper.getSlot().equals("W1")
                            || lower.getSlot().equals("E0") && upper.getSlot().equals("E1"))
                            && lower.getY() + lower.getHeight() > upper.getY()) {
                        throw new IllegalArgumentException("Area lateral slots must be ordered bottom to top: " + path);
                    }
                }
            }
        }
        return result;
    }

    private RoomLayout loadLayout(RoomConfig config, String internalPath, String layoutName) {
        RoomLayout layout = new RoomLayout(null);
        if (config.layoutDefinitions == null || config.layoutDefinitions.length == 0) {
            if (layoutName != null) throw new IllegalArgumentException("Missing layout " + layoutName + " in " + internalPath);
            return layout;
        }
        RoomLayoutDefinition source = config.layoutDefinitions[0];
        if (layoutName != null) {
            source = null;
            for (RoomLayoutDefinition candidate : config.layoutDefinitions) {
                if (candidate != null && layoutName.equals(candidate.name)) {
                    if (source != null) throw new IllegalArgumentException("Duplicate layout " + layoutName + " in " + internalPath);
                    source = candidate;
                }
            }
            if (source == null) throw new IllegalArgumentException("Missing layout " + layoutName + " in " + internalPath);
        }
        if (source == null) {
            return layout;
        }
        layout = new RoomLayout(source.name);
        if (source.enemies != null) {
            for (EnemySpawnConfig enemy : source.enemies) {
                if (enemy == null || enemy.type == null || enemy.facing == null
                        || enemy.x < 0 || enemy.x >= config.width
                        || enemy.y < 0 || enemy.y >= config.height) {
                    throw new IllegalArgumentException("Invalid enemy spawn in " + internalPath);
                }
                layout.addEnemy(new RoomEnemySpawn(enemy.type, Math.round(enemy.x * config.tileMeters / Constant.TILE_SIZE),
                        Math.round(enemy.y * config.tileMeters / Constant.TILE_SIZE), enemy.facing));
            }
        }
        return layout;
    }
}
