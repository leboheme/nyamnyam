package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.badlogic.gdx.math.Rectangle;

/** Detects linked portal crossings after the current room's combat has resolved. */
final class RoomNavigation {
    private static final float EDGE_TOLERANCE = 1.5f;

    private final PlacedArea placement;
    private final float tileSize;

    RoomNavigation(PlacedArea placement) {
        this.placement = placement;
        this.tileSize = placement.getRoom().getTileSize();
    }

    RoomLink findTransition(Rectangle player, float previousCenterX, float intendedX) {
        if (!placement.getRoom().isCombatCleared()) return null;
        for (RoomConnector door : placement.getRoom().getConnectors()) {
            RoomLink link = placement.getLink(door.getSlot());
            if (link == null) continue;
            char side = door.getSlot().charAt(0);
            if ((side == 'W' && intendedX < 0 && atLateralEdge(player, door, true))
                    || (side == 'E' && intendedX > 0 && atLateralEdge(player, door, false))
                    || ((side == 'N' || side == 'S')
                            && touchesFrontPortal(player, previousCenterX, door))) {
                return link;
            }
        }
        return null;
    }

    private boolean atLateralEdge(Rectangle player, RoomConnector door, boolean west) {
        float lineX = door.getX() + tileSize;
        float centerX = player.x + player.width / 2f;
        float bottom = door.getY() + tileSize;
        return (west ? centerX <= lineX + EDGE_TOLERANCE : centerX >= lineX - EDGE_TOLERANCE)
                && player.y >= bottom
                && player.y + player.height <= bottom + door.getHeight();
    }

    private boolean touchesFrontPortal(Rectangle player, float previousCenterX, RoomConnector door) {
        float centerX = door.getX() + tileSize + door.getWidth() / 2f;
        float playerCenter = player.x + player.width / 2f;
        float bottom = door.getY() + tileSize;
        boolean crossed = (previousCenterX < centerX && playerCenter >= centerX)
                || (previousCenterX > centerX && playerCenter <= centerX);
        return crossed && player.y >= bottom
                && player.y + player.height <= bottom + door.getHeight();
    }
}
