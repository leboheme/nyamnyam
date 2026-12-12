package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;

/** Open lateral doors admit half the player while other bodies stay inside the room. */
final class NavigationCollisionWorld extends RoomCollisionWorld {
    private final PlacedRoom placement;

    NavigationCollisionWorld(PlacedRoom placement) {
        super(placement.getRoom());
        this.placement = placement;
    }

    boolean containsRuntimePlayerBounds(float x, float y, float width, float height) {
        return super.containsBounds(x, y, width, height)
                || containsPlayerDoorBounds(x, y, width, height);
    }

    private boolean containsPlayerDoorBounds(float x, float y, float width, float height) {
        if (!placement.getRoom().isCombatCleared()) return false;
        for (RoomConnector door : placement.getRoom().getConnectors()) {
            if (admitsHalfBody(door, x, y, width, height)) return true;
        }
        return false;
    }

    boolean allowsPlayerDoorCellOverlap(float x, float y, float width, float height, int column, int row) {
        if (!placement.getRoom().isCombatCleared()) return false;
        float tile = getTileSize();
        for (RoomConnector door : placement.getRoom().getConnectors()) {
            float plane = door.getX() + tile;
            float bottom = door.getY() + tile;
            if (row * tile < bottom || (row + 1) * tile > bottom + door.getHeight()) continue;
            char side = door.getSlot().charAt(0);
            boolean beyondPlane = side == 'W' && (column + 1) * tile <= plane
                    || side == 'E' && column * tile >= plane;
            if (beyondPlane && admitsHalfBody(door, x, y, width, height)) return true;
        }
        return false;
    }

    private boolean admitsHalfBody(RoomConnector door, float x, float y, float width, float height) {
        if (placement.getLink(door.getSlot()) == null) return false;
        float bottom = door.getY() + getTileSize();
        if (y < bottom || y + height > bottom + door.getHeight()) return false;
        float plane = door.getX() + getTileSize();
        char side = door.getSlot().charAt(0);
        if (side == 'W' && x < plane && x >= plane - width / 2f && x + width > plane) {
            return super.containsBounds(plane, y, x + width - plane, height);
        }
        if (side == 'E' && x + width > plane && x + width <= plane + width / 2f && x < plane) {
            return super.containsBounds(x, y, plane - x, height);
        }
        return false;
    }
}
