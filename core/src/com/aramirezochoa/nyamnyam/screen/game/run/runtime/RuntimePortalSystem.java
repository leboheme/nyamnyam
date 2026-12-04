package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomPortal;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.Viewport;

/** Moves a runtime actor through an oriented mouth using the same body throughout transit. */
public final class RuntimePortalSystem {
    private static final float EPSILON = 0.01f;

    private static final class Transit {
        RuntimeActor actor;
        RoomPortal mouth;
        boolean pendingTransfer;
        float transferSpeed;
    }

    private final RuntimePhysicsSystem physics;
    private final Array<Transit> transits = new Array<Transit>();
    private final Vector2 exitPosition = new Vector2();
    private final Rectangle clip = new Rectangle();
    private final Rectangle scissors = new Rectangle();
    private final Matrix4 renderOffset = new Matrix4();
    private RuntimePortalSystem areaDestination;
    private Viewport viewport;
    private boolean playerTeleported;

    RuntimePortalSystem(RuntimePhysicsSystem physics) {
        this.physics = physics;
    }

    public void setRenderContext(Viewport viewport, float offsetY) {
        this.viewport = viewport;
        renderOffset.setToTranslation(0, offsetY, 0);
    }

    /** Clips the body's single representation to the visible side of its current mouth. */
    public void renderActor(RuntimeActor actor, SpriteBatch batch) {
        Transit transit = find(actor);
        if (transit == null || viewport == null) {
            actor.render(batch);
            return;
        }
        RoomPortal mouth = transit.mouth;
        RoomInstance room = physics.room();
        float width = (room.getWidth() + 2) * room.getTileSize();
        float height = (room.getHeight() + 2) * room.getTileSize();
        clip.set(0, 0, width, height);
        if (mouth.getDirection().x > 0) { clip.x = mouth.getX(); clip.width = width - clip.x; }
        if (mouth.getDirection().x < 0) clip.width = mouth.getX();
        if (mouth.getDirection().y > 0) { clip.y = mouth.getY(); clip.height = height - clip.y; }
        if (mouth.getDirection().y < 0) clip.height = mouth.getY();
        batch.flush();
        ScissorStack.calculateScissors(viewport.getCamera(), viewport.getScreenX(), viewport.getScreenY(),
                viewport.getScreenWidth(), viewport.getScreenHeight(), renderOffset, clip, scissors);
        if (ScissorStack.pushScissors(scissors)) {
            actor.render(batch);
            batch.flush();
            ScissorStack.popScissors();
        }
    }

    /** Only the player may cross an inter-area pair; local pairs accept every fitting actor. */
    public void connectPlayerDestination(RuntimePortalSystem other) {
        RoomInstance room = physics.room();
        RoomInstance destination = other.physics.room();
        if (room.getPortals().size != 1 || destination.getPortals().size != 1) {
            throw new IllegalArgumentException("Inter-area connection requires one mouth in each area");
        }
        room.getPortals().first().connect(destination.getPortals().first());
        areaDestination = other;
    }

    public boolean consumePlayerTeleport() {
        boolean result = playerTeleported;
        playerTeleported = false;
        return result;
    }

    public boolean isInTransit(RuntimeActor actor) { return find(actor) != null; }

    private Transit find(RuntimeActor actor) {
        for (int i = 0; i < transits.size; i++) {
            Transit transit = transits.get(i);
            if (transit.actor == actor) return transit;
        }
        return null;
    }

    /** Returns true when the portal owns this substep, including a partial entry. */
    public boolean tryMove(RuntimeActor actor, float dx, float dy) {
        Transit transit = find(actor);
        if (transit != null) {
            if (!transit.pendingTransfer) move(transit, dx, dy);
            return true;
        }
        if ((dx == 0 && dy == 0) || !actor.getCollision().active) return false;
        Rectangle body = actor.getCollision().bounds;
        RoomPortal entrance = null;
        float firstTime = Float.POSITIVE_INFINITY;
        float entranceX = body.x, entranceY = body.y;
        for (RoomPortal portal : physics.room().getPortals()) {
            if (portal.getDestination() == null
                    || areaDestination != null && actor.getComponent(RuntimePlayerComponent.class) == null) continue;
            float travel = dx * portal.getEntryX() + dy * portal.getEntryY();
            if (travel <= 0) continue;
            float distance = (portal.getX() - body.x - body.width / 2) * portal.getEntryX()
                    + (portal.getY() - body.y - body.height / 2) * portal.getEntryY()
                    - (portal.isVertical() ? body.width : body.height) / 2;
            if (distance < -EPSILON || distance > travel + EPSILON) continue;
            float time = Math.max(0, Math.min(1, distance / travel));
            if (time >= firstTime) continue;
            float along = portal.isVertical() ? body.y + dy * time : body.x + dx * time;
            float start = portal.isVertical() ? portal.getY() : portal.getX();
            float span = portal.isVertical() ? body.height : body.width;
            if (span > portal.getLength() || along < start - EPSILON
                    || along + span > start + portal.getLength() + EPSILON) continue;
            float approachX = portal.isVertical() ? body.x + dx * time : along;
            float approachY = portal.isVertical() ? along : body.y + dy * time;
            if (!physics.canOccupy(actor, approachX, approachY, body.width, body.height)
                    || !canExit(actor, portal, along)) continue;
            entrance = portal;
            entranceX = approachX;
            entranceY = approachY;
            firstTime = time;
        }
        if (entrance == null) return false;
        transit = new Transit();
        transit.actor = actor;
        transit.mouth = entrance;
        transits.add(transit);
        place(actor, entranceX, entranceY);
        move(transit, dx * (1 - firstTime), dy * (1 - firstTime));
        return true;
    }

    private void move(Transit transit, float dx, float dy) {
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))
                / (physics.room().getTileSize() / 4f)));
        for (int i = 0; i < steps; i++) {
            moveAxis(transit, dx / steps, true);
            moveAxis(transit, dy / steps, false);
            RuntimeActor actor = transit.actor;
            Rectangle body = actor.getCollision().bounds;
            RoomPortal mouth = transit.mouth;
            float center = (body.x + body.width / 2 - mouth.getX()) * mouth.getDirection().x
                    + (body.y + body.height / 2 - mouth.getY()) * mouth.getDirection().y;
            if (center <= 0 && actor.getMotion().velocity.dot(mouth.getEntryX(), mouth.getEntryY()) > 0) {
                transfer(transit);
                return;
            }
        }
        Rectangle body = transit.actor.getCollision().bounds;
        RoomPortal mouth = transit.mouth;
        float center = (body.x + body.width / 2 - mouth.getX()) * mouth.getDirection().x
                + (body.y + body.height / 2 - mouth.getY()) * mouth.getDirection().y;
        float radius = (mouth.isVertical() ? body.width : body.height) / 2;
        if (center - radius >= -EPSILON) transits.removeValue(transit, true);
    }

    private void moveAxis(Transit transit, float distance, boolean horizontal) {
        if (distance == 0) return;
        RuntimeActor actor = transit.actor;
        Rectangle body = actor.getCollision().bounds;
        RoomPortal mouth = transit.mouth;
        float dx = horizontal ? distance : 0, dy = horizontal ? 0 : distance;
        boolean blockedByRim = false;
        if (horizontal != mouth.isVertical()) {
            float start = horizontal ? mouth.getX() : mouth.getY();
            float span = horizontal ? body.width : body.height;
            float along = horizontal ? body.x : body.y;
            float target = Math.max(start, Math.min(start + mouth.getLength() - span, along + distance));
            blockedByRim = target != along + distance;
            if (horizontal) dx = target - along;
            else dy = target - along;
        }
        float fraction = 1;
        if (!canOccupyVisible(transit, body.x + dx, body.y + dy)) {
            float low = 0, high = 1;
            for (int i = 0; i < 12; i++) {
                float middle = (low + high) / 2;
                if (canOccupyVisible(transit, body.x + dx * middle, body.y + dy * middle)) low = middle;
                else high = middle;
            }
            fraction = low;
        }
        if (blockedByRim || fraction < 1) {
            if (horizontal) {
                actor.getMotion().velocity.x = 0;
                actor.getMotion().contactTiles(true, false);
            }
            else {
                actor.getMotion().velocity.y = 0;
                actor.getMotion().contactTiles(false, true);
                if (distance < 0) actor.getMotion().grounded = true;
            }
        }
        place(actor, body.x + dx * fraction, body.y + dy * fraction);
    }

    private boolean canOccupyVisible(Transit transit, float x, float y) {
        RuntimeActor actor = transit.actor;
        Rectangle body = actor.getCollision().bounds;
        RoomPortal mouth = transit.mouth;
        float along = mouth.isVertical() ? y : x;
        float start = mouth.isVertical() ? mouth.getY() : mouth.getX();
        float span = mouth.isVertical() ? body.height : body.width;
        if (along < start - EPSILON || along + span > start + mouth.getLength() + EPSILON) return false;
        float right = x + body.width, top = y + body.height;
        if (mouth.getDirection().x > 0) x = Math.max(x, mouth.getX());
        if (mouth.getDirection().x < 0) right = Math.min(right, mouth.getX());
        if (mouth.getDirection().y > 0) y = Math.max(y, mouth.getY());
        if (mouth.getDirection().y < 0) top = Math.min(top, mouth.getY());
        if (right - x <= EPSILON || top - y <= EPSILON) return canExit(actor, mouth, along);
        return physics.canOccupy(actor, x, y, right - x, top - y);
    }

    private boolean canExit(RuntimeActor actor, RoomPortal entrance, float along) {
        if (!exitPosition(entrance, along, actor.getCollision().bounds)) return false;
        RuntimePhysicsSystem exitPhysics = areaDestination == null ? physics : areaDestination.physics;
        Rectangle body = actor.getCollision().bounds;
        return exitPhysics.canOccupy(actor, exitPosition.x, exitPosition.y, body.width, body.height);
    }

    private boolean exitPosition(RoomPortal entrance, float along, Rectangle body) {
        RoomPortal exit = entrance.getDestination();
        float entrySpan = entrance.isVertical() ? body.height : body.width;
        float exitSpan = exit.isVertical() ? body.height : body.width;
        if (exitSpan > exit.getLength()) return false;
        float start = entrance.isVertical() ? entrance.getY() : entrance.getX();
        float available = entrance.getLength() - entrySpan;
        float offset = available == 0 ? 0.5f : Math.max(0, Math.min(1, (along - start) / available));
        int inX = entrance.getEntryX(), inY = entrance.getEntryY();
        int outX = exit.getDirection().x, outY = exit.getDirection().y;
        if ((entrance.isVertical() ? inX : -inY) != (exit.isVertical() ? outX : -outY)) offset = 1 - offset;
        float x = exit.getX(), y = exit.getY();
        if (exit.isVertical()) {
            x += outX > 0 ? EPSILON : -body.width - EPSILON;
            y += offset * (exit.getLength() - body.height);
        } else {
            y += outY > 0 ? EPSILON : -body.height - EPSILON;
            x += offset * (exit.getLength() - body.width);
        }
        exitPosition.set(x, y);
        return true;
    }

    private void transfer(Transit transit) {
        RuntimeActor actor = transit.actor;
        float normal = actor.getMotion().velocity.dot(transit.mouth.getEntryX(), transit.mouth.getEntryY());
        if (areaDestination != null) {
            transit.transferSpeed = normal;
            transit.pendingTransfer = true;
        } else transferNow(transit, normal);
    }

    private boolean transferNow(Transit transit, float normal) {
        RuntimeActor actor = transit.actor;
        Rectangle body = actor.getCollision().bounds;
        float along = transit.mouth.isVertical() ? body.y : body.x;
        if (!canExit(actor, transit.mouth, along)) return false;
        RoomPortal exit = transit.mouth.getDestination();
        actor.getMotion().inheritVelocity(normal * exit.getDirection().x,
                normal * exit.getDirection().y);
        actor.getMotion().grounded = false;
        place(actor, exitPosition.x, exitPosition.y);
        actor.capturePreviousCollisionBounds();
        transits.removeValue(transit, true);
        if (actor.getComponent(RuntimePlayerComponent.class) != null) playerTeleported = true;
        return true;
    }

    /** Called after both areas have updated, so the actor only simulates once this frame. */
    public RuntimeActor completePlayerTransfer() {
        for (Transit transit : transits) {
            if (!transit.pendingTransfer) continue;
            transit.pendingTransfer = false;
            return transferNow(transit, transit.transferSpeed) ? transit.actor : null;
        }
        return null;
    }

    private void place(RuntimeActor actor, float x, float y) {
        actor.getTransform().position.set(x, y);
        actor.syncCollisionBounds();
    }

    /** Keep saved residents on the accessible side of an unfinished transit. */
    public void finishForSave() {
        for (Transit transit : transits) {
            Rectangle body = transit.actor.getCollision().bounds;
            RoomPortal mouth = transit.mouth;
            float x = body.x, y = body.y;
            if (mouth.getDirection().x > 0) x = mouth.getX() + EPSILON;
            if (mouth.getDirection().x < 0) x = mouth.getX() - body.width - EPSILON;
            if (mouth.getDirection().y > 0) y = mouth.getY() + EPSILON;
            if (mouth.getDirection().y < 0) y = mouth.getY() - body.height - EPSILON;
            place(transit.actor, x, y);
        }
        transits.clear();
    }
}
