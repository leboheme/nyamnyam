package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;

/** Open lateral doors admit half the player while other bodies stay inside the room. */
final class NavigationCollisionWorld extends RoomCollisionWorld {
    private final PlacedRoom placement;
    private RoomConnector arrivalDoor;

    NavigationCollisionWorld(PlacedRoom placement, float spawnX, float spawnY) {
        super(placement.getRoom());
        this.placement = placement;
        float tile = getTileSize();
        for (RoomConnector door : placement.getRoom().getConnectors()) {
            if (placement.getLink(door.getSlot()) == null) continue;
            float plane = door.getX() + tile;
            float bottom = door.getY() + tile;
            boolean lateral = door.getWidth() == 0;
            if (spawnY >= bottom && spawnY < bottom + door.getHeight() - tile / 2f
                    && (lateral ? Math.abs(spawnX - plane) < PrototypeBalance.NYAM_LOGICAL_WIDTH + tile / 2f
                    : spawnX >= plane + tile / 2f && spawnX < plane + door.getWidth() - tile / 2f)) {
                arrivalDoor = door;
                break;
            }
        }
    }

    boolean containsRuntimePlayerBounds(float x, float y, float width, float height) {
        if (arrivalDoor != null) {
            float tile = getTileSize();
            float plane = arrivalDoor.getX() + tile;
            float bottom = arrivalDoor.getY() + tile;
            boolean lateral = arrivalDoor.getWidth() == 0;
            if (y + height < bottom || y > bottom + arrivalDoor.getHeight() - tile / 2f
                    || (lateral ? x > plane + width + tile / 2f || x + width < plane - width - tile / 2f
                    : x > plane + arrivalDoor.getWidth() || x + width < plane)) arrivalDoor = null;
        }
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
        float tile = getTileSize();
        for (RoomConnector door : placement.getRoom().getConnectors()) {
            if (placement.getLink(door.getSlot()) == null
                    || (!placement.getRoom().isCombatCleared() && door != arrivalDoor)) continue;
            float bottom = door.getY() + tile;
            float top = bottom + door.getHeight() - tile / 2f;
            if (y < bottom || y + height > top) continue;
            float plane = door.getX() + tile;
            char side = door.getSlot().charAt(0);
            float left = side == 'W' ? plane - width / 2f
                    : side == 'E' ? plane - width - tile / 2f : plane + tile / 2f;
            float right = side == 'W' ? plane + width + tile / 2f
                    : side == 'E' ? plane + width / 2f : plane + door.getWidth() - tile / 2f;
            if (x >= left && x + width <= right
                    && (column + 1) * tile > left && column * tile < right
                    && (row + 1) * tile > bottom && row * tile < top) return true;
        }
        return false;
    }

    private boolean admitsHalfBody(RoomConnector door, float x, float y, float width, float height) {
        if (placement.getLink(door.getSlot()) == null) return false;
        float bottom = door.getY() + getTileSize();
        if (y < bottom || y + height > bottom + door.getHeight() - getTileSize() / 2f) return false;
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
