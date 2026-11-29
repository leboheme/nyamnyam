package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionBody;
import com.aramirezochoa.nyamnyam.screen.game.core.BodyMotion;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.Entity;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomPortal;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.Viewport;

/** Owns a single body's passage into one mouth and out of its paired destination. */
public final class RoomPortalService {
    private static final float EPSILON = 0.01f;
    private static final class Transit {
        CollisionBody body;
        RoomPortal mouth;
        float width, height;
        boolean exiting;
        float remainingExit;
        final Vector2 exitVelocity = new Vector2();
    }

    private final RoomInstance room;
    private final BubbleTerrain terrain;
    private final Array<Transit> transits = new Array<Transit>();
    private final Rectangle footprint = new Rectangle();
    private final Rectangle clip = new Rectangle();
    private final Rectangle scissors = new Rectangle();
    private final Matrix4 identity = new Matrix4();
    private final Viewport viewport;
    private boolean playerTeleported;

    RoomPortalService(RoomInstance room, BubbleTerrain terrain, Viewport viewport) {
        this.room = room;
        this.terrain = terrain;
        this.viewport = viewport;
    }

    public boolean isInTransit(CollisionBody body) { return find(body) != null; }

    public boolean isExiting(CollisionBody body) {
        Transit transit = find(body);
        return transit != null && transit.exiting;
    }

    /** Only emergence is protected; entry continues using ordinary control and physics. */
    void update(float deltaTime) {
        for (int i = transits.size - 1; i >= 0; i--) {
            Transit transit = transits.get(i);
            if (!transit.exiting) continue;
            int nx = transit.mouth.getDirection().x, ny = transit.mouth.getDirection().y;
            float speed = transit.exitVelocity.dot(nx, ny);
            float time = Math.min(Math.max(0, deltaTime), transit.remainingExit / speed);
            bounds(transit.body);
            float x = footprint.x, y = footprint.y;
            place(transit, x + transit.exitVelocity.x * time, y + transit.exitVelocity.y * time, false);
            transit.body.getCollisionVelocity().set(transit.exitVelocity);
            transit.remainingExit = Math.max(0, transit.remainingExit - speed * time);
            if (transit.remainingExit <= EPSILON) transits.removeIndex(i);
        }
    }

    private Transit find(CollisionBody body) {
        for (Transit transit : transits) if (transit.body == body) return transit;
        return null;
    }

    public void cancel(CollisionBody body) {
        Transit transit = find(body);
        if (transit != null) transits.removeValue(transit, true);
    }

    private void bounds(CollisionBody body) {
        if (body instanceof Entity) {
            Entity entity = (Entity) body;
            footprint.set(entity.position.x, entity.position.y, entity.dimension.x, entity.dimension.y);
        } else footprint.set(body.getCollisionBounds());
    }

    /** Uses this frame's physical movement: the portal never supplies a speed or captures input. */
    public boolean tryMove(CollisionBody body, float dx, float dy) {
        Transit transit = find(body);
        if (transit != null) {
            if (transit.exiting) return true;
            move(transit, dx, dy);
            return true;
        }
        if (!body.isCollisionActive() || (dx == 0 && dy == 0)) return false;
        bounds(body);
        float x = footprint.x, y = footprint.y, width = footprint.width, height = footprint.height;
        RoomPortal entrance = null;
        float firstTime = Float.POSITIVE_INFINITY;
        for (RoomPortal portal : room.getPortals()) {
            int nx = portal.getEntryX(), ny = portal.getEntryY();
            float travel = dx * nx + dy * ny;
            if (travel <= 0) continue;
            float distance = (portal.getX() - x - width / 2) * nx
                    + (portal.getY() - y - height / 2) * ny
                    - (portal.isVertical() ? width : height) / 2;
            if (distance < -EPSILON || distance > travel + EPSILON) continue;
            float time = Math.max(0, Math.min(1, distance / travel));
            if (time >= firstTime) continue;
            float along = portal.isVertical() ? y + dy * time : x + dx * time;
            float start = portal.isVertical() ? portal.getY() : portal.getX();
            float span = portal.isVertical() ? height : width;
            // Use the same support inset as ordinary avatar floor collisions.
            float inset = portal.isVertical() ? 0 : supportInset(body);
            if (span > portal.getLength() || along + inset < start - EPSILON
                    || along + span - inset > start + portal.getLength() + EPSILON) continue;
            if (!terrain.canTravel(x, y, width, height, dx * time, dy * time)) continue;
            if (!canExit(portal, along, width, height)) continue;
            entrance = portal;
            firstTime = time;
        }
        if (entrance == null) return false;
        transit = new Transit();
        transit.body = body;
        transit.mouth = entrance;
        transit.width = width;
        transit.height = height;
        transits.add(transit);
        place(transit, x + dx * firstTime, y + dy * firstTime, false);
        move(transit, dx * (1 - firstTime), dy * (1 - firstTime));
        return true;
    }

    private float supportInset(CollisionBody body) {
        return body instanceof Entity ? GameWrapperAssistant.FLOOR_SUPPORT_INSET : 0;
    }

    /** A mouth is an opening, with ordinary collision along its rim and on its visible side. */
    private void move(Transit transit, float dx, float dy) {
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / (room.getTileSize() / 4f)));
        for (int i = 0; i < steps; i++) {
            moveAxis(transit, dx / steps, true);
            moveAxis(transit, dy / steps, false);
        }
        bounds(transit.body);
        RoomPortal mouth = transit.mouth;
        float center = (footprint.x + footprint.width / 2 - mouth.getX()) * mouth.getDirection().x
                + (footprint.y + footprint.height / 2 - mouth.getY()) * mouth.getDirection().y;
        float radius = (mouth.isVertical() ? transit.width : transit.height) / 2;
        if (center - radius >= -EPSILON) {
            transits.removeValue(transit, true); // The body backed out, or finished emerging naturally.
        } else if (center + radius <= EPSILON
                && transit.body.getCollisionVelocity().dot(mouth.getEntryX(), mouth.getEntryY()) > 0) {
            transfer(transit);
        }
    }

    private void moveAxis(Transit transit, float distance, boolean horizontal) {
        if (distance == 0) return;
        bounds(transit.body);
        float x = footprint.x, y = footprint.y;
        float dx = horizontal ? distance : 0, dy = horizontal ? 0 : distance;
        boolean blockedByRim = false;
        RoomPortal mouth = transit.mouth;
        if (horizontal != mouth.isVertical()) {
            // The rim is an exact support surface. Do not let occupancy epsilon
            // leave the body slightly below it when ordinary terrain resumes.
            float start = horizontal ? mouth.getX() : mouth.getY();
            float span = horizontal ? transit.width : transit.height;
            float inset = horizontal ? supportInset(transit.body) : 0;
            float along = horizontal ? x : y;
            float target = Math.max(start - inset,
                    Math.min(start + mouth.getLength() - span + inset, along + distance));
            float allowed = target - along;
            blockedByRim = allowed != distance;
            if (horizontal) dx = allowed;
            else dy = allowed;
        }
        float fraction = 1;
        if (!canOccupy(transit, x + dx, y + dy)) {
            float low = 0, high = 1;
            for (int i = 0; i < 12; i++) {
                float middle = (low + high) / 2;
                if (canOccupy(transit, x + dx * middle, y + dy * middle)) low = middle;
                else high = middle;
            }
            fraction = low;
        }
        if (blockedByRim || fraction < 1) {
            BodyMotion motion = transit.body.getMotion();
            if (motion != null) motion.contactTiles(horizontal, !horizontal);
            if (horizontal) transit.body.getCollisionVelocity().x = 0;
            else {
                transit.body.getCollisionVelocity().y = 0;
            }
        }
        place(transit, x + dx * fraction, y + dy * fraction, false);
        if (!horizontal && distance < 0 && (blockedByRim || fraction < 1) && transit.body instanceof Entity) {
            ((Entity) transit.body).grounded = true;
        }
    }

    private boolean canOccupy(Transit transit, float x, float y) {
        RoomPortal mouth = transit.mouth;
        float along = mouth.isVertical() ? y : x;
        float start = mouth.isVertical() ? mouth.getY() : mouth.getX();
        float span = mouth.isVertical() ? transit.height : transit.width;
        float inset = mouth.isVertical() ? 0 : supportInset(transit.body);
        if (along + inset < start - EPSILON || along + span - inset > start + mouth.getLength() + EPSILON) return false;
        float right = x + transit.width, top = y + transit.height;
        // Only the visible portion occupies the room; the rest is inside the portal.
        if (mouth.getDirection().x > 0) x = Math.max(x, mouth.getX());
        if (mouth.getDirection().x < 0) right = Math.min(right, mouth.getX());
        if (mouth.getDirection().y > 0) y = Math.max(y, mouth.getY());
        if (mouth.getDirection().y < 0) top = Math.min(top, mouth.getY());
        if (right - x <= EPSILON || top - y <= EPSILON) {
            return canExit(mouth, along, transit.width, transit.height);
        }
        return terrain.canOccupy(x, y, right - x, top - y);
    }

    private boolean canExit(RoomPortal entrance, float along, float width, float height) {
        return exitPosition(entrance, along, width, height)
                && terrain.canOccupy(exitPosition.x, exitPosition.y, width, height);
    }

    private final Vector2 exitPosition = new Vector2();

    private boolean exitPosition(RoomPortal entrance, float along, float width, float height) {
        RoomPortal exit = entrance.getDestination();
        float entrySpan = entrance.isVertical() ? height : width;
        float exitSpan = exit.isVertical() ? height : width;
        if (exitSpan > exit.getLength()) return false;
        float start = entrance.isVertical() ? entrance.getY() : entrance.getX();
        float available = entrance.getLength() - entrySpan;
        float offset = available == 0 ? 0.5f : Math.max(0, Math.min(1, (along - start) / available));
        int inX = entrance.getEntryX(), inY = entrance.getEntryY();
        int outX = exit.getDirection().x, outY = exit.getDirection().y;
        if ((entrance.isVertical() ? inX : -inY) != (exit.isVertical() ? outX : -outY)) offset = 1 - offset;
        float x = exit.getX(), y = exit.getY();
        if (exit.isVertical()) {
            x += outX > 0 ? EPSILON : -width - EPSILON;
            y += offset * (exit.getLength() - height);
        } else {
            y += outY > 0 ? EPSILON : -height - EPSILON;
            x += offset * (exit.getLength() - width);
        }
        exitPosition.set(x, y);
        return true;
    }

    private void transfer(Transit transit) {
        bounds(transit.body);
        float along = transit.mouth.isVertical() ? footprint.y : footprint.x;
        if (!canExit(transit.mouth, along, transit.width, transit.height)) return;
        RoomPortal entrance = transit.mouth, exit = entrance.getDestination();
        int inX = entrance.getEntryX(), inY = entrance.getEntryY();
        int outX = exit.getDirection().x, outY = exit.getDirection().y;
        Vector2 velocity = transit.body.getCollisionVelocity();
        float normal = velocity.x * inX + velocity.y * inY;
        // Only motion through the mouth transfers; parallel motion is discarded.
        velocity.set(normal * outX, normal * outY);
        BodyMotion motion = transit.body.getMotion();
        if (motion != null) motion.inheritVelocity(velocity);
        transit.mouth = exit;
        transit.exiting = true;
        transit.exitVelocity.set(velocity);
        float depth = exit.isVertical() ? transit.width : transit.height;
        transit.remainingExit = depth;
        // Anchor the end of emergence at the validated clear footprint,
        // moving only along the exit normal.
        float duration = depth / transit.exitVelocity.dot(outX, outY);
        place(transit, exitPosition.x - transit.exitVelocity.x * duration,
                exitPosition.y - transit.exitVelocity.y * duration, true);
        if (transit.body instanceof MainAvatar) playerTeleported = true;
    }

    private void place(Transit transit, float x, float y, boolean teleported) {
        bounds(transit.body);
        transit.body.moveByCollision(x - footprint.x, y - footprint.y);
        if (transit.body instanceof Entity) {
            Entity entity = (Entity) transit.body;
            if (teleported) entity.previousPosition.set(entity.position);
            entity.grounded = false;
        }
    }

    /** Persist residents on the accessible side of their current mouth, never outside the room. */
    void finishForSave() {
        for (Transit transit : transits) {
            bounds(transit.body);
            float x = footprint.x, y = footprint.y;
            RoomPortal mouth = transit.mouth;
            if (mouth.getDirection().x > 0) x = mouth.getX() + EPSILON;
            if (mouth.getDirection().x < 0) x = mouth.getX() - transit.width - EPSILON;
            if (mouth.getDirection().y > 0) y = mouth.getY() + EPSILON;
            if (mouth.getDirection().y < 0) y = mouth.getY() - transit.height - EPSILON;
            place(transit, x, y, true);
        }
        transits.clear();
    }

    public void renderEntity(Entity entity, Batch batch) {
        if (!pushClip(entity)) return;
        entity.render(batch);
        popClip(entity);
    }

    /** Call with batches/renderers flushed. Clip the one representation to the mouth's accessible side. */
    boolean pushClip(CollisionBody body) {
        Transit transit = find(body);
        if (transit == null) return true;
        RoomPortal mouth = transit.mouth;
        float width = (room.getWidth() + 2) * room.getTileSize();
        float height = (room.getHeight() + 2) * room.getTileSize();
        clip.set(0, 0, width, height);
        if (mouth.getDirection().x > 0) { clip.x = mouth.getX(); clip.width = width - clip.x; }
        if (mouth.getDirection().x < 0) clip.width = mouth.getX();
        if (mouth.getDirection().y > 0) { clip.y = mouth.getY(); clip.height = height - clip.y; }
        if (mouth.getDirection().y < 0) clip.height = mouth.getY();
        if (transit.exiting) {
            if (mouth.isVertical()) { clip.y = mouth.getY(); clip.height = mouth.getLength(); }
            else { clip.x = mouth.getX(); clip.width = mouth.getLength(); }
        }
        ScissorStack.calculateScissors(viewport.getCamera(), viewport.getScreenX(), viewport.getScreenY(),
                viewport.getScreenWidth(), viewport.getScreenHeight(), identity, clip, scissors);
        return ScissorStack.pushScissors(scissors);
    }

    void popClip(CollisionBody body) { if (isInTransit(body)) ScissorStack.popScissors(); }

    boolean consumePlayerTeleport() {
        boolean result = playerTeleported;
        playerTeleported = false;
        return result;
    }
}
