package com.aramirezochoa.nyamnyam.screen.game.core.entity.state.avatar.main;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityStateFactory;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLedge;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** One attached resting pose, with quick vertical exits above or below the anchor tile. */
public class LedgeTraversalState extends EntityState {
    private enum Phase { ALIGN, ATTACHED, TOP_OUT, DROP }
    private MainAvatar player;
    private RoomInstance room;
    private int col, row;
    private boolean left, up, down;
    private float attachedX, restY, releaseY, standingY;
    private Phase phase;

    public static boolean tryGrab(MainAvatar player) {
        if (!player.canPerformAction() || player.grounded || player.isInPortalTransit()
                || !(player.getParent().getCollisionWorld() instanceof RoomCollisionWorld)) return false;
        CollisionWorld world = player.getParent().getCollisionWorld();
        RoomInstance room = ((RoomCollisionWorld) world).getRoom();
        int tile = room.getTileSize();
        Rectangle grab = player.getLedgeGrabBounds();
        boolean left = player.getLookingAt() == DirectionType.RIGHT;
        int firstCol = Math.max(0, (int) Math.floor((grab.x - tile / 2f) / tile) - 1);
        int lastCol = Math.min(room.getWidth() - 1, (int) Math.floor((grab.x + grab.width + tile / 2f) / tile));
        int firstY = (int) Math.floor(grab.y / tile) - 1;
        int lastY = (int) Math.floor((grab.y + grab.height) / tile);
        RoomLedge best = null;
        int bestCol = -1, bestRow = -1;
        float bestX = 0, bestY = 0, bestDistance = Float.POSITIVE_INFINITY;
        for (int gridY = firstY; gridY <= lastY; gridY++) {
            int row = room.getHeight() - gridY;
            if (row < 0 || row >= room.getHeight()) continue;
            for (int col = firstCol; col <= lastCol; col++) {
                RoomLedge ledge = room.getLedgeAt(col, row);
                if (ledge == null) continue;
                Rectangle outer = ledge.getOuterZone(left), inner = ledge.getInnerZone(left);
                if (outer == null || !touchesOuter(grab, outer) || inner.overlaps(grab)) continue;
                // Align the logical terrain body, independently of the inset entity hitbox.
                float x = left ? ledge.getLeftX() + tile / 2f - player.dimension.x
                        : ledge.getRightX() - tile / 2f;
                float lower = ledge.getTopY() - tile - player.dimension.y;
                float y = ledge.getTopY() - player.dimension.y;
                float distance = Math.abs(x - player.position.x) + Math.abs(y - player.position.y);
                if (distance >= bestDistance || !canTravel(world, player.position.x, player.position.y, x, y,
                        player.dimension.x, player.dimension.y, col + 1, room.getHeight() - row)) continue;
                // Do not attach inside a pocket from which neither ordinary-physics exit fits.
                boolean canDrop = TerrainQueries.isAreaClear(world, x, lower, player.dimension.x, player.dimension.y)
                        && canTravel(world, x, y, x, lower, player.dimension.x, player.dimension.y,
                        col + 1, room.getHeight() - row);
                boolean canTopOut = TerrainQueries.isAreaClear(world, x, ledge.getTopY(),
                        player.dimension.x, player.dimension.y)
                        && canTravel(world, x, y, x, ledge.getTopY(), player.dimension.x, player.dimension.y,
                        col + 1, room.getHeight() - row);
                if (!canDrop && !canTopOut) continue;
                best = ledge;
                bestCol = col;
                bestRow = row;
                bestX = x;
                bestY = y;
                bestDistance = distance;
            }
        }
        if (best == null) return false;
        LedgeTraversalState state = EntityStateFactory.state(LedgeTraversalState.class);
        state.player = player;
        state.room = room;
        state.col = bestCol;
        state.row = bestRow;
        state.left = left;
        state.attachedX = bestX;
        state.restY = bestY;
        state.standingY = best.getTopY();
        state.releaseY = state.standingY - tile - player.dimension.y;
        state.phase = Phase.ALIGN;
        player.getMotion().reset();
        player.velocity.setZero();
        player.acceleration.setZero();
        player.grounded = false;
        player.setCurrentState(state);
        return true;
    }

    private static boolean touchesOuter(Rectangle grab, Rectangle outer) {
        // A solid wall stops the body at its face. Contact at that face must count without
        // requiring the ordinary collision solver to let the character penetrate the tile.
        float epsilon = 0.01f;
        return grab.x <= outer.x + outer.width + epsilon && grab.x + grab.width >= outer.x - epsilon
                && grab.y < outer.y + outer.height && grab.y + grab.height > outer.y;
    }

    public void control(boolean up, boolean down) {
        this.up = up;
        this.down = down;
    }

    @Override public boolean update(float deltaTime) {
        RoomLedge ledge = room.getLedgeAt(col, row);
        if (ledge == null || ledge.getOuterZone(left) == null) {
            // Removing the anchor normally frees the body without any special collision rule.
            if (TerrainQueries.isAreaClear(player.getParent().getCollisionWorld(), player.position.x, player.position.y,
                    player.dimension.x, player.dimension.y)) player.leaveLedge(false);
            return false;
        }
        player.getMotion().reset();
        player.velocity.setZero();
        if (phase == Phase.ALIGN) {
            float dx = attachedX - player.position.x, dy = restY - player.position.y;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            float fraction = distance == 0 ? 1 : Math.min(1, LEDGE_ALIGN_SPEED * deltaTime / distance);
            if (moveTo(player.position.x + dx * fraction, player.position.y + dy * fraction) && fraction == 1) {
                phase = Phase.ATTACHED;
            }
        } else if (phase == Phase.ATTACHED) {
            if (up != down) {
                float destination = up ? standingY : releaseY;
                CollisionWorld world = player.getParent().getCollisionWorld();
                if (canTravel(world, attachedX, player.position.y, attachedX, destination,
                        player.dimension.x, player.dimension.y, col + 1, room.getHeight() - row)
                        && TerrainQueries.isAreaClear(world, attachedX, destination,
                        player.dimension.x, player.dimension.y)) {
                    phase = up ? Phase.TOP_OUT : Phase.DROP;
                }
            }
        } else {
            boolean topOut = phase == Phase.TOP_OUT;
            float y = topOut ? Math.min(standingY, player.position.y + LEDGE_EXIT_SPEED * deltaTime)
                    : Math.max(releaseY, player.position.y - LEDGE_EXIT_SPEED * deltaTime);
            float destination = topOut ? standingY : releaseY;
            if (moveTo(attachedX, y) && y == destination
                    && TerrainQueries.isAreaClear(player.getParent().getCollisionWorld(), attachedX, y,
                    player.dimension.x, player.dimension.y)) {
                player.leaveLedge(topOut);
                return false; // leaveLedge frees this pooled state.
            }
        }
        return false;
    }

    private boolean moveTo(float x, float y) {
        if (!canTravel(player.getParent().getCollisionWorld(), player.position.x, player.position.y, x, y,
                player.dimension.x, player.dimension.y, col + 1, room.getHeight() - row)) return false;
        player.setPosition(x, y);
        return true;
    }

    private static boolean canTravel(CollisionWorld world, float x0, float y0, float x1, float y1,
                                     float width, float height, int anchorCol, int anchorRow) {
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) / 2f));
        for (int i = 0; i <= steps; i++) {
            float fraction = i / (float) steps;
            if (!TerrainQueries.isAreaClearExceptTile(world, x0 + (x1 - x0) * fraction,
                    y0 + (y1 - y0) * fraction, width, height, anchorCol, anchorRow)) return false;
        }
        return true;
    }

    @Override public String getCode() { return "JUMP"; }
    @Override public void reset() {
        player = null;
        room = null;
        col = row = 0;
        left = up = down = false;
        attachedX = restY = releaseY = standingY = 0;
        phase = null;
    }
}
