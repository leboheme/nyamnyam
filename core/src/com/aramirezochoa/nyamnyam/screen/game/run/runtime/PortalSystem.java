package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomPortal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.PORTAL_CAMERA_TRAVEL_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.PORTAL_REAPPEAR_DELAY_SECONDS;

/** Handles an explicit, delayed player transit between two mouths in the current room. */
public final class PortalSystem {
    private final PhysicsSystem physics;
    private final Vector2 exitPosition = new Vector2();
    private Actor player;
    private RoomPortal exit;
    private float remaining;
    private boolean playerTeleported;

    PortalSystem(PhysicsSystem physics) { this.physics = physics; }

    public boolean consumePlayerTeleport() {
        boolean teleported = playerTeleported;
        playerTeleported = false;
        return teleported;
    }

    public boolean isInTransit(Actor actor) { return actor == player; }

    /** Copies the exit center and returns camera progress, or -1 outside transit. */
    public float readPlayerTransit(Vector2 destination) {
        if (player == null) return -1f;
        Vector2 size = player.getTransform().size;
        destination.set(exitPosition).add(size.x / 2f, size.y / 2f);
        return 1f - Math.max(0f, remaining - PORTAL_REAPPEAR_DELAY_SECONDS) / PORTAL_CAMERA_TRAVEL_SECONDS;
    }

    public static boolean overlapsMostOfBody(Rectangle body, float x, float y, float width, float height) {
        float overlapWidth = Math.max(0, Math.min(body.x + body.width, x + width) - Math.max(body.x, x));
        float overlapHeight = Math.max(0, Math.min(body.y + body.height, y + height) - Math.max(body.y, y));
        return overlapWidth * overlapHeight > body.width * body.height / 2f;
    }

    /** Starts a local square-portal transit on a fresh player interaction. */
    public boolean tryInteract(Actor actor) {
        if (actor.getComponent(PlayerComponent.class) == null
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
            remaining = PORTAL_CAMERA_TRAVEL_SECONDS + PORTAL_REAPPEAR_DELAY_SECONDS;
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

    private boolean findExit(Actor actor, RoomPortal exit) {
        Rectangle body = actor.getCollision().bounds;
        float size = exit.getLength();
        float x = exit.getX() + (size - body.width) / 2f;
        float y = exit.getY() + (size - body.height) / 2f;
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
