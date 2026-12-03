package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.core.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.Entity;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;

/** Open lateral doors admit half the player while other bodies stay inside the room. */
final class NavigationCollisionWorld extends RoomCollisionWorld {
    private final PlacedArea placement;

    NavigationCollisionWorld(PlacedArea placement) {
        super(placement.getRoom());
        this.placement = placement;
    }

    @Override
    public boolean containsBounds(Entity entity, float x, float y, float width, float height) {
        if (super.containsBounds(x, y, width, height)) return true;
        return entity instanceof MainAvatar && containsPlayerDoorBounds(x, y, width, height);
    }

    boolean containsRuntimePlayerBounds(float x, float y, float width, float height) {
        return super.containsBounds(x, y, width, height)
                || containsPlayerDoorBounds(x, y, width, height);
    }

    private boolean containsPlayerDoorBounds(float x, float y, float width, float height) {
        if (!placement.getRoom().isCombatCleared()) return false;
        for (RoomConnector door : placement.getRoom().getConnectors()) {
            if (placement.getLink(door.getSlot()) == null) continue;
            float bottom = door.getY() + getTileSize();
            if (y < bottom || y + height > bottom + door.getHeight()) continue;
            float plane = door.getX() + getTileSize();
            char side = door.getSlot().charAt(0);
            if (side == 'W' && x < plane && x >= plane - width / 2f
                    && x + width > plane
                    && super.containsBounds(plane, y, x + width - plane, height)) return true;
            if (side == 'E' && x + width > plane && x + width <= plane + width / 2f
                    && x < plane
                    && super.containsBounds(x, y, plane - x, height)) return true;
        }
        return false;
    }
}
