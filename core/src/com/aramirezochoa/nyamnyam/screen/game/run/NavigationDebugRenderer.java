package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.core.EntityWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionTrait;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.Creature;
import com.aramirezochoa.nyamnyam.screen.game.run.enemy.ChaserEnemy;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.math.Rectangle;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLedge;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomPortal;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;

/** Temporary world overlay for reviewing room boundaries and available portals. */
final class NavigationDebugRenderer {
    private final ShapeRenderer renderer = new ShapeRenderer();

    void render(PlacedArea placement, Matrix4 projection) {
        RoomInstance room = placement.getRoom();
        int tile = room.getTileSize();
        renderer.setProjectionMatrix(projection);
        renderer.begin(ShapeRenderer.ShapeType.Line);
        renderer.setColor(0.2f, 0.5f, 0.75f, 1f);
        for (int row = 0; row < room.getHeight(); row++) {
            for (int col = 0; col < room.getWidth(); col++) {
                if (!room.isPlayableAt(col, row)) continue;
                float x = (col + 1) * tile;
                float y = (room.getHeight() - row) * tile;
                if (col == 0 || !room.isPlayableAt(col - 1, row)) renderer.line(x, y, x, y + tile);
                if (col == room.getWidth() - 1 || !room.isPlayableAt(col + 1, row)) {
                    renderer.line(x + tile, y, x + tile, y + tile);
                }
                if (row == 0 || !room.isPlayableAt(col, row - 1)) renderer.line(x, y + tile, x + tile, y + tile);
                if (row == room.getHeight() - 1 || !room.isPlayableAt(col, row + 1)) renderer.line(x, y, x + tile, y);
            }
        }
        for (RoomConnector door : room.getConnectors()) {
            if (placement.getLink(door.getSlot()) == null) renderer.setColor(0.5f, 0.5f, 0.5f, 1f);
            else if (!room.isCombatCleared()) renderer.setColor(1f, 0.25f, 0.2f, 1f);
            else renderer.setColor(0.35f, 1f, 0.35f, 1f);
            float x = door.getX() + tile;
            float y = door.getY() + tile;
            if (door.getWidth() == 0) renderer.line(x, y, x, y + door.getHeight());
            else {
                renderer.rect(x, y, door.getWidth(), door.getHeight());
                renderer.line(x + door.getWidth() / 2f, y,
                        x + door.getWidth() / 2f, y + door.getHeight());
            }
        }
        renderer.end();
        if (room.getWidth() == 18 && (room.getHeight() == 11 || room.getHeight() == 23)) {
            renderer.begin(ShapeRenderer.ShapeType.Filled);
            for (RoomConnector door : room.getConnectors()) {
                if (placement.getLink(door.getSlot()) != null && room.isCombatCleared()) continue;
                char side = door.getSlot().charAt(0);
                if (side != 'W' && side != 'E') continue;
                if (placement.getLink(door.getSlot()) == null) renderer.setColor(0.4f, 0.4f, 0.4f, 1);
                else renderer.setColor(0.8f, 0.15f, 0.12f, 1);
                renderer.rect(door.getX() + (side == 'E' ? tile : 0), door.getY() + tile, tile, door.getHeight());
            }
            renderer.end();
        }
    }

    void renderPortals(RoomInstance room, Matrix4 projection) {
        if (room.getPortals().size == 0 && room.getBubbleEmitters().size == 0) return;
        renderer.setProjectionMatrix(projection);
        renderer.begin(ShapeRenderer.ShapeType.Line);
        renderer.setColor(0.15f, 0.4f, 1f, 1f);
        for (RoomBubbleEmitter emitter : room.getBubbleEmitters()) {
            boolean vertical = emitter.direction.x != 0;
            renderer.line(emitter.x, emitter.y, emitter.x + (vertical ? 0 : emitter.length),
                    emitter.y + (vertical ? emitter.length : 0));
            float cx = emitter.x + (vertical ? 0 : emitter.length / 2);
            float cy = emitter.y + (vertical ? emitter.length / 2 : 0);
            int dx = emitter.direction.x, dy = emitter.direction.y;
            renderer.line(cx, cy, cx + dx * 8, cy + dy * 8);
            renderer.line(cx + dx * 8, cy + dy * 8, cx + dx * 4 + dy * 3, cy + dy * 4 - dx * 3);
            renderer.line(cx + dx * 8, cy + dy * 8, cx + dx * 4 - dy * 3, cy + dy * 4 + dx * 3);
        }
        for (RoomPortal portal : room.getPortals()) {
            if (portal.getDestination() == null) continue;
            if (room.getPortals().indexOf(portal, true) % 2 == 0) renderer.setColor(1f, 0.55f, 0.15f, 1f);
            else renderer.setColor(0.2f, 0.85f, 1f, 1f);
            float x = portal.getX(), y = portal.getY();
            renderer.line(x, y, x + (portal.isVertical() ? 0 : portal.getLength()),
                    y + (portal.isVertical() ? portal.getLength() : 0));
            float cx = x + (portal.isVertical() ? 0 : portal.getLength() / 2);
            float cy = y + (portal.isVertical() ? portal.getLength() / 2 : 0);
            int dx = portal.getDirection().x, dy = portal.getDirection().y;
            renderer.line(cx - dx * 5, cy - dy * 5, cx + dx * 5, cy + dy * 5);
            renderer.line(cx + dx * 5, cy + dy * 5, cx + dy * 3, cy - dx * 3);
            renderer.line(cx + dx * 5, cy + dy * 5, cx - dy * 3, cy + dx * 3);
        }
        renderer.end();
    }

    /** Exposed faces that support an air jump. */
    void renderLedges(RoomInstance room, Matrix4 projection) {
        renderer.setProjectionMatrix(projection);
        renderer.begin(ShapeRenderer.ShapeType.Line);
        renderer.setColor(1f, 0.2f, 0.25f, 1f);
        for (int row = 0; row < room.getHeight(); row++) {
            for (int col = 0; col < room.getWidth(); col++) {
                RoomLedge ledge = room.getLedgeAt(col, row);
                if (ledge == null) continue;
                int tile = room.getTileSize(), x = (col + 1) * tile, y = (room.getHeight() - row) * tile;
                if (ledge.hasLeft()) renderer.line(x, y, x, y + tile);
                if (ledge.hasRight()) renderer.line(x + tile, y, x + tile, y + tile);
            }
        }
        renderer.end();
    }

    void renderPerception(EntityWorld world, Matrix4 projection) {
        renderer.setProjectionMatrix(projection);
        renderer.begin(ShapeRenderer.ShapeType.Line);
        if (world.getMainAvatar() != null) {
            renderer.setColor(1f, 0.7f, 0.1f, 1f);
            Rectangle bounds = world.getMainAvatar().getCollisionBounds();
            renderer.rect(bounds.x, bounds.y, bounds.width, bounds.height);
            renderVision(world.getMainAvatar());
        }
        for (Enemy enemy : world.getEnemies()) {
            renderer.setColor(0.3f, 0.6f, 1f, 1f);
            Rectangle bounds = enemy.getCollisionBounds();
            renderer.rect(bounds.x, bounds.y, bounds.width, bounds.height);
            renderVision(enemy);
            if (enemy instanceof ChaserEnemy) ((ChaserEnemy) enemy).renderMemoryDebug(renderer);
        }
        for (Creature creature : world.getCreatures()) {
            renderer.setColor(0.3f, 0.6f, 1f, 1f);
            Rectangle bounds = creature.getCollisionBounds();
            renderer.rect(bounds.x, bounds.y, bounds.width, bounds.height);
            renderVision(creature);
        }
        for (Avatar pet : world.getPets()) {
            renderVision(pet);
        }
        Enemy dark = world.getDark();
        if (dark != null && !world.getEnemies().contains(dark, true)) {
            renderVision(dark);
        }
        renderer.end();
    }

    void renderRuntimePerception(RuntimeWorld world, Matrix4 projection) {
        renderer.setProjectionMatrix(projection);
        renderer.begin(ShapeRenderer.ShapeType.Line);
        for (RuntimeActor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive()) continue;
            RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
            if (vision == null || !actor.getCollision().active) continue;
            Rectangle body = actor.getCollision().bounds;
            renderer.setColor(0.3f, 0.6f, 1f, 1f);
            renderer.rect(body.x, body.y, body.width, body.height);
            float x = body.x + body.width / 2;
            float y = body.y + body.height * vision.getEyeHeightFraction();
            VisionField field = vision.getField();
            float farX = x + (vision.getDirection() == DirectionType.RIGHT ? 1 : -1) * field.range;
            float extent = field.range * field.slope;
            renderer.setColor(0.75f, 0.4f, 1f, 0.65f);
            renderer.line(x, y, farX, y + extent);
            renderer.line(x, y, farX, y - extent);
            renderer.line(farX, y - extent, farX, y + extent);
        }
        renderer.end();
    }

    private void renderVision(Avatar avatar) {
        VisionTrait trait = avatar.getVisionTrait();
        if (trait == null || trait.getVisionField() == null) return;
        Rectangle body = avatar.getCollisionBounds();
        VisionField field = trait.getVisionField();
        float x = body.x + body.width / 2;
        float y = body.y + body.height * trait.getVisionEyeHeightFraction();
        float farX = x + (trait.getVisionDirection(avatar) == DirectionType.RIGHT ? 1 : -1) * field.range;
        float extent = field.range * field.slope;
        renderer.setColor(0.75f, 0.4f, 1f, 0.65f);
        renderer.line(x, y, farX, y + extent);
        renderer.line(x, y, farX, y - extent);
        renderer.line(farX, y - extent, farX, y + extent);
    }

    void dispose() { renderer.dispose(); }
}
