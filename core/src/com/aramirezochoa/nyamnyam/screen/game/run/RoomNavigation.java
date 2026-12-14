package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.PortalSystem;
import com.badlogic.gdx.math.Rectangle;

/** Resolves linked doors after the current room combat has cleared. */
final class RoomNavigation {
    private static final float EDGE_TOLERANCE = 0.046875f;

    private final PlacedRoom placement;
    private final float tileSize;

    RoomNavigation(PlacedRoom placement) {
        this.placement = placement;
        this.tileSize = placement.getRoom().getTileSize();
    }

    RoomLink findLateralTransition(Rectangle player, float previousCenterX, float intendedX) {
        if (!placement.getRoom().isCombatCleared()) return null;
        for (RoomConnector door : placement.getRoom().getConnectors()) {
            RoomLink link = placement.getLink(door.getSlot());
            if (link == null) continue;
            char side = door.getSlot().charAt(0);
            if ((side == 'W' && intendedX < 0 && crossesLateralDoor(player, previousCenterX, door, true))
                    || (side == 'E' && intendedX > 0 && crossesLateralDoor(player, previousCenterX, door, false))) {
                return link;
            }
        }
        return null;
    }

    private boolean crossesLateralDoor(Rectangle player, float previousCenterX, RoomConnector door, boolean west) {
        float lineX = door.getX() + tileSize;
        float centerX = player.x + player.width / 2f;
        boolean reached = west
                ? previousCenterX >= lineX - EDGE_TOLERANCE && centerX <= lineX + EDGE_TOLERANCE
                : previousCenterX <= lineX + EDGE_TOLERANCE && centerX >= lineX - EDGE_TOLERANCE;
        float bottom = door.getY() + tileSize;
        return reached
                && player.y >= bottom
                && player.y + player.height <= bottom + door.getHeight() - tileSize / 2f;
    }

    RoomLink findFrontTransition(Rectangle player) {
        if (!placement.getRoom().isCombatCleared()) return null;
        for (RoomConnector door : placement.getRoom().getConnectors()) {
            RoomLink link = placement.getLink(door.getSlot());
            if (link != null && door.getWidth() > 0
                    && PortalSystem.overlapsMostOfBody(player, door.getX() + tileSize * 1.5f,
                            door.getY() + tileSize, door.getWidth() - tileSize, door.getHeight() - tileSize / 2f)) return link;
        }
        return null;
    }
}
