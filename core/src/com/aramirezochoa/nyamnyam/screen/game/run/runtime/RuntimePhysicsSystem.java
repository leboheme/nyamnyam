package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IdentityMap;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.FREE_CONTACT_SEPARATION_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_PHYSICS_MAX_MOVEMENT_STEP;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_TERMINAL_FALL_SPEED;

/** Integrates runtime actors against room terrain independently of their behavior or role. */
public final class RuntimePhysicsSystem {
    private final RoomCollisionWorld collisionWorld;
    private final RuntimeContainment containment;
    private final RuntimePortalSystem portals;
    private final RuntimeWorld world;
    private final Rectangle tileBounds = new Rectangle();
    private final Rectangle nextBounds = new Rectangle();
    private final Rectangle contactBounds = new Rectangle();
    private final Rectangle otherContactBefore = new Rectangle();
    private final Rectangle otherContactNow = new Rectangle();
    private final IdentityMap<RuntimeActor, RuntimeActor> reboundSupports = new IdentityMap<>();

    public RuntimePhysicsSystem(RoomCollisionWorld collisionWorld, RuntimeContainment containment,
                                RuntimeWorld world) {
        this.collisionWorld = collisionWorld;
        this.containment = containment;
        this.world = world;
        portals = new RuntimePortalSystem(this);
    }

    public RuntimePortalSystem getPortals() { return portals; }

    RoomInstance room() { return collisionWorld.getRoom(); }

    public void update(float deltaTime) {
        if (deltaTime <= 0) return;
        for (RuntimeActor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive() || !actor.getCollision().active) continue;
            actor.capturePreviousCollisionBounds();
            RuntimeMotion motion = actor.getMotion();
            motion.beginStep();
            if (motion.affectedByGravity) {
                motion.accelerateVertical(-ROOM_RUNTIME_GRAVITY * deltaTime);
                motion.velocity.y = Math.max(-ROOM_TERMINAL_FALL_SPEED + motion.inertia.y,
                        motion.velocity.y);
            }
            motion.velocity.mulAdd(motion.acceleration, deltaTime);
            motion.grounded = false;
            int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(motion.velocity.x),
                    Math.abs(motion.velocity.y))
                    * deltaTime / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
            float stepTime = deltaTime / steps;
            actor.syncCollisionBounds();
            for (int i = 0; i < steps; i++) {
                moveHorizontal(actor, motion.velocity.x * stepTime);
                moveVertical(actor, motion.velocity.y * stepTime);
            }
            motion.finishStep(deltaTime);
        }
        resolveActorContacts(world.getActors(), deltaTime);
        portals.updateInteractions(deltaTime);
    }

    private void resolveActorContacts(Array<RuntimeActor> actors, float deltaTime) {
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor actor = actors.get(i);
            if (canContact(actor)) resolveRebound(actor, actors);
        }
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor first = actors.get(i);
            if (!canContact(first)) continue;
            RuntimeContactHandler firstHandler = first.getComponent(RuntimeContactHandler.class);
            for (int j = i + 1; j < actors.size && canContact(first); j++) {
                RuntimeActor second = actors.get(j);
                if (!canContact(second)) continue;
                RuntimeContactHandler secondHandler = second.getComponent(RuntimeContactHandler.class);
                boolean canDisplace = first.getCollision().displaceable || second.getCollision().displaceable;
                if (firstHandler == null && secondHandler == null && !canDisplace) continue;
                boolean firstRebounded = second == reboundSupports.get(first);
                boolean secondRebounded = first == reboundSupports.get(second);
                reportContact(firstHandler, first, second, secondRebounded);
                reportContact(secondHandler, second, first, firstRebounded);
                if (canDisplace && canContact(first) && canContact(second))
                    resolveDisplaceableContact(first, second, deltaTime);
            }
        }
        reboundSupports.clear();
    }

    private void resolveDisplaceableContact(RuntimeActor first, RuntimeActor second, float deltaTime) {
        RuntimeCollision a = first.getCollision(), b = second.getCollision();
        if (!a.bounds.overlaps(b.bounds)) return;
        if (a.displaceable && b.displaceable) {
            separateDisplaceableActors(first, second);
        } else if (a.layer == CollisionLayer.PLAYER && b.displaceable) {
            pushDisplaceableActor(first, second, deltaTime);
        } else if (b.layer == CollisionLayer.PLAYER && a.displaceable) {
            pushDisplaceableActor(second, first, deltaTime);
        }
    }

    private void pushDisplaceableActor(RuntimeActor player, RuntimeActor item, float deltaTime) {
        Rectangle source = player.getCollision().bounds;
        Rectangle body = item.getCollision().bounds;
        float offset = body.x + body.width / 2 - (source.x + source.width / 2);
        float speed = player.getMotion().velocity.x;
        float direction = Math.abs(offset) > COLLISION_EPSILON ? Math.signum(offset) : speed < 0 ? -1 : 1;
        float overlap = direction > 0 ? source.x + source.width - body.x : body.x + body.width - source.x;
        float distance = Math.min(overlap + COLLISION_EPSILON, FREE_CONTACT_SEPARATION_SPEED * deltaTime);
        int steps = Math.max(1, (int) Math.ceil(distance / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
        float dx = direction * distance / steps;
        for (int i = 0; i < steps; i++) {
            float fraction = movementFraction(item, body, dx, 0);
            move(item, dx * fraction, 0);
            if (fraction < 1) break;
        }
    }

    private void separateDisplaceableActors(RuntimeActor first, RuntimeActor second) {
        Rectangle a = first.getCollision().bounds, b = second.getCollision().bounds;
        boolean left = a.x + a.width / 2 <= b.x + b.width / 2;
        boolean below = a.y + a.height / 2 <= b.y + b.height / 2;
        float overlapX = left ? a.x + a.width - b.x : b.x + b.width - a.x;
        float overlapY = below ? a.y + a.height - b.y : b.y + b.height - a.y;
        boolean horizontal = overlapX <= overlapY;
        float dx = horizontal ? (left ? -1 : 1) * (overlapX + COLLISION_EPSILON) : 0;
        float dy = horizontal ? 0 : (below ? -1 : 1) * (overlapY + COLLISION_EPSILON);
        if (canOccupy(first, a, dx / 2, dy / 2) && canOccupy(second, b, -dx / 2, -dy / 2)) {
            move(first, dx / 2, dy / 2);
            move(second, -dx / 2, -dy / 2);
        } else if (canOccupy(first, a, dx, dy)) {
            move(first, dx, dy);
        } else if (canOccupy(second, b, -dx, -dy)) {
            move(second, -dx, -dy);
        }
        RuntimeMotion firstMotion = first.getMotion(), secondMotion = second.getMotion();
        if (horizontal) {
            firstMotion.velocity.x = firstMotion.inertia.x;
            secondMotion.velocity.x = secondMotion.inertia.x;
        } else {
            firstMotion.velocity.y = firstMotion.inertia.y;
            secondMotion.velocity.y = secondMotion.inertia.y;
        }
    }

    private void resolveRebound(RuntimeActor actor, Array<RuntimeActor> actors) {
        RuntimeIntentComponent input = actor.getIntentComponent();
        if (input == null || !input.getIntent().jump || actor.getMotion().velocity.y > 0) return;
        RuntimeRebound rebound = actor.getComponent(RuntimeRebound.class);
        if (rebound == null || !rebound.canRebound(actor)) return;

        Rectangle before = actor.getPreviousCollisionBounds();
        Rectangle now = actor.getCollision().bounds;
        float firstCrossing = Float.POSITIVE_INFINITY;
        float supportTop = 0;
        RuntimeActor support = null;
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor candidate = actors.get(i);
            if (candidate == actor || candidate.getCollision().material != RoomMaterial.REBOUND
                    || !canContact(candidate)) continue;
            Rectangle bounds = candidate.getCollision().bounds;
            float crossing = topCrossing(before, now, candidate.getPreviousCollisionBounds(), bounds);
            float top = bounds.y + bounds.height;
            if ((crossing < firstCrossing || (crossing == firstCrossing
                    && crossing != Float.POSITIVE_INFINITY && top > supportTop))
                    && canOccupy(actor, now, 0, top - now.y)) {
                support = candidate;
                firstCrossing = crossing;
                supportTop = top;
            }
        }
        if (support == null) return;
        move(actor, 0, supportTop - now.y);
        rebound.rebound(actor);
        reboundSupports.put(actor, support);
    }

    static float topCrossing(Rectangle before, Rectangle now,
                             Rectangle supportBefore, Rectangle supportNow) {
        float oldGap = before.y - (supportBefore.y + supportBefore.height);
        float newGap = now.y - (supportNow.y + supportNow.height);
        if (oldGap < -COLLISION_EPSILON || newGap > COLLISION_EPSILON || newGap >= oldGap)
            return Float.POSITIVE_INFINITY;

        float time = Math.max(0, Math.min(1, oldGap / (oldGap - newGap)));
        float x = before.x + (now.x - before.x) * time;
        float supportX = supportBefore.x + (supportNow.x - supportBefore.x) * time;
        return x < supportX + supportNow.width && x + now.width > supportX
                ? time : Float.POSITIVE_INFINITY;
    }

    private boolean canContact(RuntimeActor actor) {
        return actor.getLifecycle().isActive() && actor.getCollision().participatesInActorContacts();
    }

    private void reportContact(RuntimeContactHandler handler, RuntimeActor actor, RuntimeActor other,
                               boolean otherRebounded) {
        if (handler == null) return;
        if (otherRebounded || (handler.copyOtherContactBounds(other, otherContactBefore, otherContactNow)
                && touchDuringStep(actor.getPreviousCollisionBounds(), actor.getCollision().bounds,
                        otherContactBefore, otherContactNow))) {
            handler.onContact(actor, other, otherRebounded);
        }
    }

    private boolean touchDuringStep(Rectangle firstBefore, Rectangle firstNow,
                                    Rectangle secondBefore, Rectangle secondNow) {
        // Sweep the first box's origin in the second box's frame of reference.
        contactBounds.set(-firstNow.width, -firstNow.height,
                firstNow.width + secondNow.width, firstNow.height + secondNow.height);
        return Intersector.intersectSegmentRectangle(firstBefore.x - secondBefore.x,
                firstBefore.y - secondBefore.y, firstNow.x - secondNow.x,
                firstNow.y - secondNow.y, contactBounds);
    }

    private void moveHorizontal(RuntimeActor actor, float dx) {
        Rectangle bounds = actor.getCollision().bounds;
        if (actor.getCollision().layer == CollisionLayer.PLAYER) {
            RuntimePlayerMotor motor = actor.getComponent(RuntimePlayerMotor.class);
            if (motor != null) dx = motor.limitSlabReboundX(bounds, dx, actor.getMotion().velocity.y);
        }
        if (dx == 0) return;
        float allowed = movementFraction(actor, bounds, dx, 0);
        move(actor, dx * allowed, 0);
        if (allowed < 1) {
            actor.getMotion().velocity.x = 0;
            actor.getMotion().contactTiles(true, false);
        }
    }

    private void moveVertical(RuntimeActor actor, float dy) {
        if (dy == 0) return;
        Rectangle bounds = actor.getCollision().bounds;
        RuntimePlayerMotor motor = actor.getCollision().layer == CollisionLayer.PLAYER
                ? actor.getComponent(RuntimePlayerMotor.class) : null;
        if (dy < 0) {
            float floor = findCrossedFloor(actor, bounds, dy, motor);
            if (!Float.isNaN(floor)) {
                move(actor, 0, floor - bounds.y);
                actor.getMotion().velocity.y = 0;
                actor.getMotion().contactTiles(false, true);
                actor.getMotion().grounded = true;
                return;
            }
        }
        float displacement = dy > 0 ? limitAtSlab(bounds, dy) : dy;
        float allowed = movementFraction(actor, bounds, 0, displacement);
        move(actor, 0, displacement * allowed);
        if (allowed < 1 || displacement != dy) {
            if (dy < 0) {
                actor.getMotion().grounded = true;
                if (motor != null) motor.setGroundedOnPlatform(false);
            }
            actor.getMotion().velocity.y = 0;
            actor.getMotion().contactTiles(false, true);
        }
    }

    private void move(RuntimeActor actor, float dx, float dy) {
        actor.getTransform().position.add(dx, dy);
        actor.syncCollisionBounds();
    }

    /** SLAB is a horizontal segment, so only a rising top can hit its underside. */
    private float limitAtSlab(Rectangle bounds, float dy) {
        int tile = collisionWorld.getTileSize();
        float top = bounds.y + bounds.height;
        int left = (int) Math.floor((bounds.x + COLLISION_EPSILON) / tile);
        int right = (int) Math.floor((bounds.x + bounds.width - COLLISION_EPSILON) / tile);
        int first = (int) Math.ceil((top - COLLISION_EPSILON) / tile);
        int last = (int) Math.floor((top + dy) / tile);
        for (int line = first; line <= last; line++) {
            for (int col = left; col <= right; col++) {
                if (materialAt(col, line - 1) == RoomMaterial.SLAB) {
                    return Math.max(0, line * tile - top);
                }
            }
        }
        return dy;
    }

    /** A supporting top is hit only when crossed downwards from above. */
    private float findCrossedFloor(RuntimeActor actor, Rectangle bounds, float dy, RuntimePlayerMotor motor) {
        int tile = collisionWorld.getTileSize();
        float nextBottom = bounds.y + dy;
        int firstColumn = (int) Math.floor((bounds.x + COLLISION_EPSILON) / tile);
        int lastColumn = (int) Math.floor((bounds.x + bounds.width - COLLISION_EPSILON) / tile);
        int firstRow = Math.max(0, (int) Math.floor(nextBottom / tile) - 1);
        int lastRow = (int) Math.floor(bounds.y / tile);
        float floor = nextBottom < tile ? tile : Float.NaN;
        boolean platformSupport = false;
        nextBounds.set(bounds.x, nextBottom, bounds.width, bounds.height);
        for (int row = firstRow; row <= lastRow; row++) {
            float top = (row + 1) * tile;
            if (!Float.isNaN(floor) && top <= floor) continue;
            for (int column = firstColumn; column <= lastColumn; column++) {
                RoomMaterial material = materialAt(column, row);
                boolean platform = material == RoomMaterial.PLATFORM;
                if (!material.supportsTop() || (platform && motor != null && motor.ignoresPlatformTop(top))) {
                    continue;
                }
                tileBounds.set(column * tile, row * tile, tile, tile);
                if (topCrossing(bounds, nextBounds, tileBounds, tileBounds) < Float.POSITIVE_INFINITY) {
                    floor = top;
                    platformSupport = platform;
                    if (motor == null || !platform) break;
                }
            }
        }
        Array<RuntimeActor> actors = world.getActors();
        for (int i = 0; !actor.getCollision().terrainOnly && i < actors.size; i++) {
            RuntimeActor candidate = actors.get(i);
            if (candidate == actor || !candidate.getCollision().material.supportsTop()
                    || !canContact(candidate)) continue;
            Rectangle support = candidate.getCollision().bounds;
            float top = support.y + support.height;
            if ((Float.isNaN(floor) || top > floor || (platformSupport && top == floor))
                    && topCrossing(bounds, nextBounds, support, support) < Float.POSITIVE_INFINITY) {
                floor = top;
                platformSupport = false;
            }
        }
        if (motor != null && !Float.isNaN(floor)) motor.setGroundedOnPlatform(platformSupport);
        return floor;
    }

    private RoomMaterial materialAt(int column, int row) {
        RoomInstance room = room();
        if (column < 1 || column > room.getWidth() || row < 1 || row > room.getHeight())
            return RoomMaterial.DEFAULT;
        RoomMaterial material = room.getMaterialAt(column - 1, room.getHeight() - row);
        return material == null ? RoomMaterial.DEFAULT : material;
    }

    private float movementFraction(RuntimeActor actor, Rectangle bounds, float dx, float dy) {
        if (canOccupy(actor, bounds, dx, dy)) return 1;
        float allowed = 0;
        float blocked = 1;
        for (int i = 0; i < 16; i++) {
            float middle = (allowed + blocked) / 2;
            if (canOccupy(actor, bounds, dx * middle, dy * middle)) allowed = middle;
            else blocked = middle;
        }
        return allowed;
    }

    private boolean canOccupy(RuntimeActor actor, Rectangle bounds, float dx, float dy) {
        return canOccupy(actor, bounds.x + dx, bounds.y + dy, bounds.width, bounds.height);
    }

    boolean canOccupy(RuntimeActor actor, float x, float y, float width, float height) {
        if (!containment.contains(actor, x, y, width, height)) return false;
        int tile = collisionWorld.getTileSize();
        int firstColumn = (int) Math.floor((x + COLLISION_EPSILON) / tile);
        int lastColumn = (int) Math.floor((x + width - COLLISION_EPSILON) / tile);
        int firstRow = (int) Math.floor((y + COLLISION_EPSILON) / tile);
        int lastRow = (int) Math.floor((y + height - COLLISION_EPSILON) / tile);
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                if (materialAt(column, row).blocksOccupancy()
                        && !containment.allowsBlockingCellOverlap(actor, x, y, width, height, column, row)) return false;
            }
        }
        Array<RuntimeActor> actors = world.getActors();
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor candidate = actors.get(i);
            if (candidate == actor || !candidate.getCollision().material.blocksOccupancy()
                    || !canContact(candidate)) continue;
            Rectangle bounds = candidate.getCollision().bounds;
            if (x + COLLISION_EPSILON < bounds.x + bounds.width && x + width - COLLISION_EPSILON > bounds.x
                    && y + COLLISION_EPSILON < bounds.y + bounds.height && y + height - COLLISION_EPSILON > bounds.y)
                return false;
        }
        return true;
    }
}
