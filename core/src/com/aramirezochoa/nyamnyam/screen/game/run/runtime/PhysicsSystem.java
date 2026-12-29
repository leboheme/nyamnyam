package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.aramirezochoa.nyamnyam.screen.game.room.TileType;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IdentityMap;

import java.util.EnumMap;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.FREE_CONTACT_SEPARATION_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_PHYSICS_MAX_MOVEMENT_STEP;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_TERMINAL_FALL_SPEED;

/** Integrates runtime actors against room terrain independently of their behavior or role. */
public final class PhysicsSystem {
    private final RoomCollisionWorld collisionWorld;
    private final EnumMap<TerrainCollisionProfile, CollisionWorld> terrainViews = new EnumMap<>(TerrainCollisionProfile.class);
    private final ActorContainment containment;
    private final PortalSystem portals;
    private final ActorWorld world;
    private final Rectangle tileBounds = new Rectangle();
    private final Rectangle nextBounds = new Rectangle();
    private final Rectangle contactBounds = new Rectangle();
    private final Rectangle otherContactBefore = new Rectangle();
    private final Rectangle otherContactNow = new Rectangle();
    private final IdentityMap<Actor, Actor> reboundSupports = new IdentityMap<>();

    public PhysicsSystem(RoomCollisionWorld collisionWorld, ActorContainment containment,
                                ActorWorld world) {
        this.collisionWorld = collisionWorld;
        for (TerrainCollisionProfile profile : TerrainCollisionProfile.values()) {
            terrainViews.put(profile, profile.view(collisionWorld));
        }
        this.containment = containment;
        this.world = world;
        portals = new PortalSystem(this);
    }

    public PortalSystem getPortals() { return portals; }

    RoomInstance room() { return collisionWorld.getRoom(); }

    private CollisionWorld terrainFor(Actor actor) {
        return terrainViews.get(actor.getCollision().movementTerrainProfile());
    }

    public void update(float deltaTime) {
        if (deltaTime <= 0) return;
        // An impact can register another actor. Integrate it starting next frame.
        Array<Actor> actors = world.getActors();
        int count = actors.size;
        for (int index = 0; index < count; index++) {
            Actor actor = actors.get(index);
            if (!canMove(actor) || actor.getComponent(TerrainOccupancy.class) != null) continue;
            actor.capturePreviousCollisionBounds();
            Motion motion = actor.getMotion();
            motion.beginStep();
            if (motion.affectedByGravity) {
                motion.accelerateVertical(-ROOM_RUNTIME_GRAVITY * deltaTime);
                motion.velocity.y = Math.max(-ROOM_TERMINAL_FALL_SPEED + motion.inertia.y,
                        motion.velocity.y);
            }
            motion.velocity.mulAdd(motion.acceleration, deltaTime);
            motion.grounded = false;
            MovementHandler handler = actor.getComponent(MovementHandler.class);
            float duration = handler == null ? deltaTime
                    : Math.max(0, Math.min(deltaTime, handler.limitMovementTime(actor, deltaTime)));
            float speed = handler == null ? Math.max(Math.abs(motion.velocity.x), Math.abs(motion.velocity.y))
                    : motion.velocity.len();
            int steps = Math.max(1, (int) Math.ceil(speed * duration / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
            float stepTime = duration / steps;
            actor.syncCollisionBounds();
            for (int i = 0; i < steps && duration > 0 && canMove(actor); i++) {
                integrateStep(actor, handler, stepTime);
            }
            if (motion.grounded || actor.getCollision().bounds.y < motion.droppedPlatformTop - COLLISION_EPSILON) {
                motion.droppedPlatformTop = Float.NaN;
            }
            motion.finishStep(deltaTime);
        }
        resolveActorContacts(world.getActors(), deltaTime);
        portals.updateInteractions(deltaTime);
    }

    private boolean canMove(Actor actor) {
        return actor.getLifecycle().isActive() && actor.getCollision().active;
    }

    private void integrateStep(Actor actor, MovementHandler handler, float stepTime) {
        Rectangle bounds = actor.getCollision().bounds;
        float startX = bounds.x, startY = bounds.y;
        Motion motion = actor.getMotion();
        float dx = motion.velocity.x * stepTime;
        boolean blockedX = moveHorizontal(actor, dx);
        float remainingTime = stepTime;
        if (handler != null && blockedX) {
            float elapsed = stepTime * Math.min(1, Math.abs((bounds.x - startX) / dx));
            remainingTime -= elapsed;
            handler.onMovementStep(actor, bounds.x - startX, 0, elapsed);
            if (!canMove(actor)) return;
            handler.onTerrainContact(actor, -Math.signum(dx), 0);
            if (!canMove(actor)) return;
            startX = bounds.x;
        }
        float dy = motion.velocity.y * stepTime;
        boolean blockedY = moveVertical(actor, dy);
        if (handler == null) return;
        if (blockedY) remainingTime *= Math.min(1, Math.abs((bounds.y - startY) / dy));
        if (!blockedX || dy != 0) {
            handler.onMovementStep(actor, bounds.x - startX, bounds.y - startY, remainingTime);
        }
        if (blockedY && canMove(actor)) handler.onTerrainContact(actor, 0, -Math.signum(dy));
    }

    private void resolveActorContacts(Array<Actor> actors, float deltaTime) {
        for (int i = 0; i < actors.size; i++) {
            Actor actor = actors.get(i);
            if (canContact(actor)) resolveRebound(actor, actors);
        }
        for (int i = 0; i < actors.size; i++) {
            Actor first = actors.get(i);
            if (!canContact(first)) continue;
            ContactHandler firstHandler = first.getComponent(ContactHandler.class);
            for (int j = i + 1; j < actors.size && canContact(first); j++) {
                Actor second = actors.get(j);
                if (!canContact(second)) continue;
                ContactHandler secondHandler = second.getComponent(ContactHandler.class);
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

    private void resolveDisplaceableContact(Actor first, Actor second, float deltaTime) {
        ActorCollision a = first.getCollision(), b = second.getCollision();
        if (!a.bounds.overlaps(b.bounds)) return;
        if (a.displaceable && b.displaceable) {
            separateDisplaceableActors(first, second);
        } else if (a.layer == CollisionLayer.PLAYER && b.displaceable) {
            pushDisplaceableActor(first, second, deltaTime);
        } else if (b.layer == CollisionLayer.PLAYER && a.displaceable) {
            pushDisplaceableActor(second, first, deltaTime);
        }
    }

    private void pushDisplaceableActor(Actor player, Actor item, float deltaTime) {
        Rectangle source = player.getCollision().bounds;
        Rectangle body = item.getCollision().bounds;
        float offset = body.x + body.width / 2 - (source.x + source.width / 2);
        float speed = player.getMotion().velocity.x;
        Motion motion = item.getMotion();
        float direction = Math.abs(offset) > COLLISION_EPSILON ? Math.signum(offset) : speed < 0 ? -1 : 1;
        float overlap = direction > 0 ? source.x + source.width - body.x : body.x + body.width - source.x;
        float distance = Math.min(overlap + COLLISION_EPSILON, FREE_CONTACT_SEPARATION_SPEED * deltaTime);
        int steps = Math.max(1, (int) Math.ceil(distance / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
        float dx = direction * distance / steps;
        for (int i = 0; i < steps; i++) {
            float fraction = movementFraction(item, body, dx, 0);
            move(item, dx * fraction, 0);
            if (fraction < 1) {
                if (motion.pushVelocityFactor > 0) {
                    motion.velocity.x = 0;
                    motion.contactTiles(true, false);
                }
                return;
            }
        }
        // A slower push during braking must not cancel the impulse already given to the item.
        if (motion.pushVelocityFactor > 0 && speed * direction > 0) {
            float pushSpeed = Math.min(Math.abs(speed) * motion.pushVelocityFactor, FREE_CONTACT_SEPARATION_SPEED);
            motion.inertia.x = direction * Math.max(pushSpeed, motion.inertia.x * direction);
            motion.velocity.x = motion.inertia.x;
        }
    }

    private void separateDisplaceableActors(Actor first, Actor second) {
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
        Motion firstMotion = first.getMotion(), secondMotion = second.getMotion();
        if (horizontal) {
            firstMotion.velocity.x = firstMotion.inertia.x;
            secondMotion.velocity.x = secondMotion.inertia.x;
        } else {
            firstMotion.velocity.y = firstMotion.inertia.y;
            secondMotion.velocity.y = secondMotion.inertia.y;
        }
    }

    private void resolveRebound(Actor actor, Array<Actor> actors) {
        IntentComponent input = actor.getIntentComponent();
        if (input == null || !input.getIntent().jump || actor.getMotion().velocity.y > 0) return;
        Rebound rebound = actor.getComponent(Rebound.class);
        if (rebound == null || !rebound.canRebound(actor)) return;

        Rectangle before = actor.getPreviousCollisionBounds();
        Rectangle now = actor.getCollision().bounds;
        float firstCrossing = Float.POSITIVE_INFINITY;
        float supportTop = 0;
        Actor support = null;
        for (int i = 0; i < actors.size; i++) {
            Actor candidate = actors.get(i);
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

    public static float topCrossing(Rectangle before, Rectangle now,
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

    private boolean canContact(Actor actor) {
        return actor.getLifecycle().isActive() && actor.getCollision().participatesInActorContacts();
    }

    private void reportContact(ContactHandler handler, Actor actor, Actor other,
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

    private boolean moveHorizontal(Actor actor, float dx) {
        Rectangle bounds = actor.getCollision().bounds;
        if (dx == 0) return false;
        float allowed = movementFraction(actor, bounds, dx, 0);
        move(actor, dx * allowed, 0);
        if (allowed < 1) {
            actor.getMotion().velocity.x = 0;
            actor.getMotion().contactTiles(true, false);
            return true;
        }
        return false;
    }

    private boolean moveVertical(Actor actor, float dy) {
        if (dy == 0) return false;
        Rectangle bounds = actor.getCollision().bounds;
        if (dy < 0) {
            float floor = findCrossedFloor(actor, bounds, dy);
            if (!Float.isNaN(floor)) {
                move(actor, 0, floor - bounds.y);
                actor.getMotion().velocity.y = 0;
                actor.getMotion().contactTiles(false, true);
                actor.getMotion().grounded = true;
                return true;
            }
        }
        float displacement = dy;
        float allowed = movementFraction(actor, bounds, 0, displacement);
        move(actor, 0, displacement * allowed);
        if (allowed < 1 || displacement != dy) {
            if (dy < 0) {
                actor.getMotion().grounded = true;
                actor.getMotion().groundedOnPlatform = false;
            }
            actor.getMotion().velocity.y = 0;
            actor.getMotion().contactTiles(false, true);
            return true;
        }
        return false;
    }

    private void move(Actor actor, float dx, float dy) {
        actor.getTransform().position.add(dx, dy);
        actor.syncCollisionBounds();
    }

    /** A supporting top is hit only when crossed downwards from above. */
    private float findCrossedFloor(Actor actor, Rectangle bounds, float dy) {
        Motion motion = actor.getMotion();
        CollisionWorld terrain = terrainFor(actor);
        float tile = terrain.getTileSize();
        float nextBottom = bounds.y + dy;
        float right = bounds.x + bounds.width;
        int firstColumn = (int) Math.floor(bounds.x / tile);
        int lastColumn = (int) Math.floor(right / tile);
        int firstRow = Math.max(0, (int) Math.floor(nextBottom / tile) - 1);
        int lastRow = (int) Math.floor(bounds.y / tile);
        float floor = nextBottom < tile ? tile : Float.NaN;
        boolean platformSupport = false;
        nextBounds.set(bounds.x, nextBottom, bounds.width, bounds.height);
        for (int row = firstRow; row <= lastRow; row++) {
            float top = (row + 1) * tile;
            if (!Float.isNaN(floor) && top <= floor) continue;
            for (int column = firstColumn; column <= lastColumn; column++) {
                // A lateral contact within tolerance must not support the actor at a tile seam.
                float tileLeft = column * tile;
                if (right <= tileLeft + COLLISION_EPSILON || bounds.x >= tileLeft + tile - COLLISION_EPSILON) {
                    continue;
                }

                TileType type = terrain.getTileType(column, row);
                boolean platform = type.supportsTop() && !type.blocksFromBelow();
                if (!type.supportsTop() || (platform && motion.droppedPlatformTop == top)
                        || (!type.blocksFromBelow() && containment.allowsBlockingCellOverlap(actor, bounds.x, top, bounds.width, bounds.height, column, row))) {
                    continue;
                }
                tileBounds.set(tileLeft, row * tile, tile, tile);
                if (topCrossing(bounds, nextBounds, tileBounds, tileBounds) < Float.POSITIVE_INFINITY) {
                    floor = top;
                    platformSupport = platform;
                    if (!platform) break;
                }
            }
        }
        Array<Actor> actors = world.getActors();
        for (int i = 0; !actor.getCollision().terrainOnly && i < actors.size; i++) {
            Actor candidate = actors.get(i);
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
        if (!Float.isNaN(floor)) motion.groundedOnPlatform = platformSupport;
        return floor;
    }

    private float movementFraction(Actor actor, Rectangle bounds, float dx, float dy) {
        float limit = dx == 0 ? 1 : horizontalContactFraction(actor, bounds, dx);
        if (canOccupy(actor, bounds, dx * limit, dy)) return limit;
        float allowed = 0;
        float blocked = limit;
        for (int i = 0; i < 16; i++) {
            float middle = (allowed + blocked) / 2;
            if (canOccupy(actor, bounds, dx * middle, dy * middle)) allowed = middle;
            else blocked = middle;
        }
        return allowed;
    }

    /** Lateral contact stops both a walking creature and a sliding bomb at the other body's edge. */
    private float horizontalContactFraction(Actor actor, Rectangle bounds, float dx) {
        boolean bomb = isDisplaceableBomb(actor);
        if (!bomb && !isGroundCreature(actor)) return 1;

        float distance = Math.abs(dx);
        Array<Actor> actors = world.getActors();
        for (int i = 0; i < actors.size; i++) {
            Actor other = actors.get(i);
            if (!canContact(other) || !(bomb ? isGroundCreature(other) : isDisplaceableBomb(other))) continue;
            Rectangle obstacle = other.getCollision().bounds;
            if (bounds.y + bounds.height <= obstacle.y + COLLISION_EPSILON
                    || obstacle.y + obstacle.height <= bounds.y + COLLISION_EPSILON) continue;

            // A can placed inside an enemy must still allow the two bodies to separate.
            float offset = obstacle.x + obstacle.width / 2 - (bounds.x + bounds.width / 2);
            if (offset * dx <= 0) continue;
            float gap = dx > 0 ? obstacle.x - (bounds.x + bounds.width)
                    : bounds.x - (obstacle.x + obstacle.width);
            distance = Math.min(distance, Math.max(0, gap));
        }
        return distance / Math.abs(dx);
    }

    private boolean isDisplaceableBomb(Actor actor) {
        return actor.getCollision().layer == CollisionLayer.BOMB && actor.getCollision().displaceable;
    }

    private boolean isGroundCreature(Actor actor) {
        return actor.getCollision().layer == CollisionLayer.ENEMY && actor.getMotion().affectedByGravity;
    }

    private boolean canOccupy(Actor actor, Rectangle bounds, float dx, float dy) {
        float x = bounds.x + dx, y = bounds.y + dy;
        if (!containment.contains(actor, x, y, bounds.width, bounds.height)) return false;
        CollisionWorld terrain = terrainFor(actor);
        float tile = terrain.getTileSize();
        int left = (int) Math.floor((Math.min(bounds.x,x) - COLLISION_EPSILON) / tile);
        int right = (int) Math.floor((Math.max(bounds.x,x) + bounds.width + COLLISION_EPSILON) / tile);
        int bottom = (int) Math.floor((Math.min(bounds.y,y) + COLLISION_EPSILON) / tile);
        int top = (int) Math.floor((Math.max(bounds.y,y) + bounds.height - COLLISION_EPSILON) / tile);
        // TOP is resolved by findCrossedFloor (including deliberate drop-through).
        for (int row = bottom; row <= top; row++) for (int col = left; col <= right; col++) {
            TileType type = terrain.getTileType(col,row);
            TileType sides = type.blocksFromBelow() ? type : TileType.fromMask(type.getMask() & 6);
            // The swept edge and the final bounds can round differently at a wall or ceiling.
            if ((dx != 0 || dy > 0) && type.blocksFromBelow()
                    && type.overlaps(x, y, bounds.width, bounds.height, col * tile, row * tile, tile)) {
                return false;
            }
            if (sides.crosses(bounds.x,bounds.y,bounds.width,bounds.height,dx,dy,col*tile,row*tile,tile)
                    && (type.blocksFromBelow() || !containment.allowsBlockingCellOverlap(actor,x,y,bounds.width,bounds.height,col,row))) return false;
        }
        return actorsAllowOccupancy(actor,x,y,bounds.width,bounds.height);
    }

    boolean canOccupy(Actor actor, float x, float y, float width, float height) {
        if (!containment.contains(actor, x, y, width, height)) return false;
        if (!TerrainQueries.isAreaClear(terrainViews.get(actor.getCollision().terrainProfile),x,y,width,height)) return false;
        return actorsAllowOccupancy(actor,x,y,width,height);
    }

    private boolean actorsAllowOccupancy(Actor actor, float x, float y, float width, float height) {
        Array<Actor> actors = world.getActors();
        for (int i = 0; i < actors.size; i++) {
            Actor candidate = actors.get(i);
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
