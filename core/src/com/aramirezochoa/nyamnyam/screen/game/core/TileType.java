package com.aramirezochoa.nyamnyam.screen.game.core;

import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/** Directional terrain faces shared by collision resolution and read-only queries. */
public enum TileType {
    SOLID("SOLID", true, true, true),
    PLATFORM("PLATFORM", true, false, false),
    NO_BLOCK("NB", false, false, false),
    TOP("TOP", true, false, false),
    TOP_LEFT("TOPL", true, true, false),
    TOP_RIGHT("TOPR", true, false, true),
    TOP_BOTH("TOPRL", true, true, true),
    LEFT("LEFT", false, true, false),
    RIGHT("RIGHT", false, false, true),
    RIGHT_LEFT("RL", false, true, true);

    private static Vector2 ZERO_UNO = new Vector2(0, 1);
    private static Vector2 UNO_UNO = new Vector2(1, 1);

    private final String code;
    private final boolean top, left, right;

    TileType(String code, boolean top, boolean left, boolean right) {
        this.code = code;
        this.top = top;
        this.left = left;
        this.right = right;
    }

    public boolean blocksFromBelow() { return this == SOLID; }

    public boolean supportsTop() { return top; }
    public boolean blocksFromLeft() { return left; }
    public boolean blocksFromRight() { return right; }

    public String getCode() {
        return code;
    }

    public boolean checkCollisionX(float x0, float y0, float x1, float y1, Rectangle tile) {
        return (x0 < x1 && left || x0 > x1 && right) && tile.contains(x1, y1);
    }

    public Vector2 checkCollisionY(float x0, float y0, float x1, float y1, Rectangle tile) {
        return top ? checkCollisionTOP(x0, y0, x1, y1, tile, ZERO_UNO, UNO_UNO) : null;
    }

    protected Vector2 checkCollisionTOP(float x0, float y0, float x1, float y1, Rectangle tile, Vector2 origin, Vector2 end) {
        Vector2 result = new Vector2();
        if (Intersector.intersectLines(x0, y0, x1, y1,
                tile.x + origin.x * tile.getWidth(), tile.y + origin.y * tile.getHeight(),
                tile.x + end.x * tile.getWidth(), tile.y + end.y * tile.getHeight(),
                result) && y0 >= result.y && result.y >= y1) {
            return result;
        }
        return null;
    }

    public static TileType getTileType(TiledMapTileLayer.Cell cell) {
        if (cell == null || cell.getTile() == null || cell.getTile().getProperties().get("type") == null) {
            return NO_BLOCK;
        }
        return parseHillType((String) cell.getTile().getProperties().get("type"));
    }

    private static TileType parseHillType(String hill) {
        for (TileType tileType : TileType.values()) {
            if (tileType.code.equals(hill)) {
                return tileType;
            }
        }
        return NO_BLOCK;
    }

}
