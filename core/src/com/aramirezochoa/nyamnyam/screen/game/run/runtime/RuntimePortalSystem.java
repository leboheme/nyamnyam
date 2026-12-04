package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomPortal;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/** Handles an explicit, delayed player transit between two mouths in the current room. */
public final class RuntimePortalSystem {
    private static final float EPSILON = 0.01f;
    private static final float INTERACTION_DELAY_SECONDS = 0.18f;

    private final RuntimePhysicsSystem physics;
    private final Vector2 exitPosition = new Vector2();
    private RuntimeActor player;
    private RoomPortal exit;
    private float remaining;
    private boolean playerTeleported;

    RuntimePortalSystem(RuntimePhysicsSystem physics) { this.physics = physics; }

    public boolean consumePlayerTeleport() {
        boolean teleported = playerTeleported;
        playerTeleported = false;
        return teleported;
    }

    public boolean isInTransit(RuntimeActor actor) { return actor == player; }

    public static boolean overlapsMostOfBody(Rectangle body, float x, float y, float width, float height) {
        float overlapWidth = Math.max(0, Math.min(body.x + body.width, x + width) - Math.max(body.x, x));
        float overlapHeight = Math.max(0, Math.min(body.y + body.height, y + height) - Math.max(body.y, y));
        return overlapWidth * overlapHeight > body.width * body.height / 2f;
    }

    /** Starts a local square-portal transit on a fresh player interaction. */
    public boolean tryInteract(RuntimeActor actor) {
        if (actor.getComponent(RuntimePlayerComponent.class) == null
                || !actor.getCollision().active || player != null) return false;
        Rectangle body = actor.getCollision().bounds;
        var mouths = physics.room().getPortals();
        for (int i = 0; i < mouths.size; i++) {
            RoomPortal portal = mouths.get(i);
            float size = portal.getLength();
            if (!overlapsMostOfBody(body, portal.getX(), portal.getY(), size, size)
                    || !findExit(actor, portal.getDestination())) continue;
            player = actor;
            exit = portal.getDestination();
            remaining = INTERACTION_DELAY_SECONDS;
            actor.getCollision().active = false;
            actor.getMotion().inheritVelocity(0, 0);
            return true;
        }
        return false;
    }

    void updateInteractions(float deltaTime) {
        if (player == null) return;
        remaining -= deltaTime;
        if (remaining > 0) return;
        if (findExit(player, exit)) {
            player.getTransform().position.set(exitPosition);
            player.syncCollisionBounds();
            player.getMotion().grounded = false;
            playerTeleported = true;
        }
        finishForSave();
    }

    private boolean findExit(RuntimeActor actor, RoomPortal exit) {
        Rectangle body = actor.getCollision().bounds;
        RoomPortal.Direction direction = exit.getDirection();
        float size = exit.getLength();
        float x = exit.getX() + (size - body.width) / 2f;
        float y = exit.getY() + (size - body.height) / 2f;
        x += direction.x * ((size + body.width) / 2f + EPSILON);
        y += direction.y * ((size + body.height) / 2f + EPSILON);
        exitPosition.set(x, y);
        return physics.canOccupy(actor, x, y, body.width, body.height);
    }

    public void finishForSave() {
        if (player == null) return;
        player.getCollision().active = true;
        player.capturePreviousCollisionBounds();
        player = null;
        exit = null;
    }
}
