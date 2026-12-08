package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAngerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeResistanceComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.math.Rectangle;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLedge;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomPortal;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeHurtboxes;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;

/** Temporary world overlay for reviewing room boundaries and available portals. */
final class NavigationDebugRenderer {
    private final ShapeRenderer renderer = new ShapeRenderer();
    private final Rectangle combatBounds = new Rectangle();

    void render(PlacedRoom placement, Matrix4 projection) {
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
            else renderer.rect(x, y, door.getWidth(), door.getHeight());
        }
        renderer.end();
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
            renderer.line(cx, cy, cx + dx * 0.5f, cy + dy * 0.5f);
            renderer.line(cx + dx * 0.5f, cy + dy * 0.5f, cx + dx * 0.25f + dy * 0.1875f, cy + dy * 0.25f - dx * 0.1875f);
            renderer.line(cx + dx * 0.5f, cy + dy * 0.5f, cx + dx * 0.25f - dy * 0.1875f, cy + dy * 0.25f + dx * 0.1875f);
        }
        for (RoomPortal portal : room.getPortals()) {
            if (portal.getDestination() == null) continue;
            if (room.getPortals().indexOf(portal, true) % 2 == 0) renderer.setColor(1f, 0.55f, 0.15f, 1f);
            else renderer.setColor(0.2f, 0.85f, 1f, 1f);
            float x = portal.getX(), y = portal.getY();
            float size = portal.getLength();
            renderer.rect(x, y, size, size);
            float cx = x + size / 2f, cy = y + size / 2f;
            int dx = portal.getDirection().x, dy = portal.getDirection().y;
            renderer.line(cx - dx * 0.3125f, cy - dy * 0.3125f, cx + dx * 0.3125f, cy + dy * 0.3125f);
            renderer.line(cx + dx * 0.3125f, cy + dy * 0.3125f, cx + dy * 0.1875f, cy - dx * 0.1875f);
            renderer.line(cx + dx * 0.3125f, cy + dy * 0.3125f, cx - dy * 0.1875f, cy + dx * 0.1875f);
        }
        renderer.end();
    }

    void renderPlatformSpans(RoomPlatformMap map, RoomPlatformMap.Profile profile,
                             Matrix4 projection, SpriteBatch batch, BitmapFont font) {
        renderer.setProjectionMatrix(projection);
        renderer.begin(ShapeRenderer.ShapeType.Line);
        for (RoomPlatformMap.Span span : map.spans(profile)) {
            float y = span.footY() + 0.0625f;
            renderer.setColor(0.25f, 0.95f, 1f, 1f);
            renderer.line(span.left(), y, span.right(), y);
            renderSpanEnd(span.left(), y, span.leftEnd());
            renderSpanEnd(span.right(), y, span.rightEnd());
        }
        renderer.setColor(0.75f, 0.45f, 1f, 1f);
        for (RoomPlatformMap.PlatformRise rise : map.platformRises(profile)) {
            float x = (rise.left() + rise.right()) / 2;
            float base = rise.from().footY() + 0.25f;
            float top = rise.to().footY() - 0.125f;
            renderer.line(rise.left(), base, rise.right(), base);
            renderer.line(x, base, x, top);
            renderer.line(x - 0.1875f, top - 0.25f, x, top);
            renderer.line(x + 0.1875f, top - 0.25f, x, top);
        }
        renderer.end();

        batch.begin();
        for (RoomPlatformMap.Span span : map.spans(profile)) {
            font.draw(batch, Integer.toString(profile.height), span.left(), span.footY() + font.getLineHeight() + 0.125f,
                    span.right() - span.left(), Align.center, false);
        }
        for (RoomPlatformMap.PlatformRise rise : map.platformRises(profile)) {
            float x = (rise.left() + rise.right()) / 2;
            float y = (rise.from().footY() + rise.to().footY() + font.getLineHeight()) / 2;
            font.draw(batch, Integer.toString((int) rise.height()), x + 0.3125f, y);
        }
        batch.end();
    }

    private void renderSpanEnd(float x, float y, RoomPlatformMap.End end) {
        if (end == RoomPlatformMap.End.WALL) renderer.setColor(1f, 0.35f, 0.3f, 1f);
        else renderer.setColor(1f, 0.8f, 0.25f, 1f);
        renderer.line(x, y, x, y + 0.25f);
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

    void renderRuntimeActors(RuntimeWorld world, Matrix4 projection) {
        renderer.setProjectionMatrix(projection);
        renderer.begin(ShapeRenderer.ShapeType.Line);
        for (RuntimeActor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive() || !actor.getCollision().active) continue;
            Rectangle body = actor.getCollision().bounds;
            if (body.width > 0 && body.height > 0) {
                switch (actor.getCollision().layer) {
                    case PLAYER -> renderer.setColor(0.35f, 1f, 0.4f, 1f);
                    case ENEMY -> renderer.setColor(0.3f, 0.6f, 1f, 1f);
                    default -> renderer.setColor(0.95f, 0.85f, 0.35f, 1f);
                }
                renderer.rect(body.x, body.y, body.width, body.height);
            }
            RuntimeHurtboxes hurtboxes = actor.getComponent(RuntimeHurtboxes.class);
            if (hurtboxes != null) {
                renderer.setColor(1f, 0.45f, 0.85f, hurtboxes.isEnabled(actor) ? 1f : 0.3f);
                for (int i = 0; i < hurtboxes.size(); i++) {
                    hurtboxes.copyWorldBounds(actor, i, combatBounds);
                    renderer.rect(combatBounds.x, combatBounds.y, combatBounds.width, combatBounds.height);
                }
            }
            RuntimeAttackComponent attack = actor.getComponent(RuntimeAttackComponent.class);
            if (attack != null && attack.copyActiveBounds(actor, combatBounds)) {
                renderer.setColor(1f, 0.25f, 0.15f, 1f);
                renderer.rect(combatBounds.x, combatBounds.y, combatBounds.width, combatBounds.height);
            }
            RuntimeAngerComponent anger = actor.getComponent(RuntimeAngerComponent.class);
            if (anger != null && anger.copyAttackBounds(actor, combatBounds)) {
                renderer.setColor(1f, 0.25f, 0.15f, 1f);
                renderer.rect(combatBounds.x, combatBounds.y, combatBounds.width, combatBounds.height);
            }
            RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
            if (vision == null) continue;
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

    void renderResistance(RuntimeWorld world, SpriteBatch batch, BitmapFont font) {
        batch.begin();
        for (RuntimeActor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive() || !actor.getCollision().active) continue;
            RuntimeResistanceComponent resistance = actor.getComponent(RuntimeResistanceComponent.class);
            if (resistance == null) continue;
            String label = Integer.toString(resistance.getRemaining());
            Rectangle body = actor.getCollision().bounds;
            font.draw(batch, label, body.x, body.y + body.height + font.getLineHeight(), body.width,
                    Align.center, false);
        }
        batch.end();
    }

    void dispose() { renderer.dispose(); }
}
