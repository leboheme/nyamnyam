package com.aramirezochoa.nyamnyam.screen.game.gui;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomModule;
import com.aramirezochoa.nyamnyam.screen.game.run.FloorState;
import com.aramirezochoa.nyamnyam.screen.game.run.PlacedRoom;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.Viewport;

/** Draws a cropped local HUD map or a centered overview of the complete floor. */
public final class RoomMapRenderer {
    private static final float COMPACT_CELL = 16f;
    private static final float COMPACT_SPAN = 5f;
    private static final float EXPANDED_CELL = 36f;
    private static final float PADDING = 8f;

    private final Viewport viewport;
    private final ShapeRenderer shapes = new ShapeRenderer();
    private float clipX, clipY, clipWidth, clipHeight;

    public RoomMapRenderer(Viewport viewport) {
        this.viewport = viewport;
    }

    public void render(FloorState floor, boolean expanded) {
        if (floor == null || floor.getRooms().isEmpty()) return;

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (PlacedRoom room : floor.getRooms()) {
            for (RoomModule module : room.getRoom().getFootprint()) {
                int x = room.getModuleX() + module.getX();
                int y = room.getModuleY() + module.getY();
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x + 1);
                maxY = Math.max(maxY, y + 1);
            }
        }

        float cell, mapX, mapY;
        if (expanded) {
            cell = Math.min(EXPANDED_CELL, Math.min(
                    viewport.getWorldWidth() * 0.7f / (maxX - minX),
                    viewport.getWorldHeight() * 0.7f / (maxY - minY)));
            clipWidth = (maxX - minX) * cell;
            clipHeight = (maxY - minY) * cell;
            clipX = (viewport.getWorldWidth() - clipWidth) / 2f;
            clipY = (viewport.getWorldHeight() - clipHeight) / 2f;
            mapX = clipX - minX * cell;
            mapY = clipY - minY * cell;
        } else {
            cell = COMPACT_CELL;
            clipWidth = COMPACT_SPAN * cell;
            clipHeight = COMPACT_SPAN * cell;
            clipX = viewport.getWorldWidth() - clipWidth - 12f;
            clipY = viewport.getWorldHeight() - clipHeight - 12f;
            PlacedRoom current = floor.getCurrentPlacement();
            float centerX = current.getModuleX() + 0.5f;
            float centerY = current.getModuleY() + current.getRoom().getFootprint().size / 2f;
            mapX = clipX + clipWidth / 2f - centerX * cell;
            mapY = clipY + clipHeight / 2f - centerY * cell;
        }

        viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.03f, 0.03f, 0.04f, expanded ? 0.72f : 0.24f);
        shapes.rect(clipX - PADDING, clipY - PADDING,
                clipWidth + PADDING * 2f, clipHeight + PADDING * 2f);

        float gap = cell * 0.10f;
        for (int index = 0; index < floor.getRooms().size; index++) {
            PlacedRoom room = floor.getRooms().get(index);
            boolean current = index == floor.getCurrentRoomIndex();
            for (RoomModule module : room.getRoom().getFootprint()) {
                int mx = room.getModuleX() + module.getX();
                int my = room.getModuleY() + module.getY();
                boolean left = !room.occupies(mx - 1, my);
                boolean right = !room.occupies(mx + 1, my);
                boolean bottom = !room.occupies(mx, my - 1);
                boolean top = !room.occupies(mx, my + 1);
                float x = mapX + mx * cell + (left ? gap : 0f);
                float y = mapY + my * cell + (bottom ? gap : 0f);
                float width = cell - (left ? gap : 0f) - (right ? gap : 0f);
                float height = cell - (bottom ? gap : 0f) - (top ? gap : 0f);
                if (current) shapes.setColor(0.88f, 0.73f, 0.35f, 0.94f);
                else shapes.setColor(0.40f, 0.40f, 0.42f, 0.70f);
                rect(x, y, width, height);
                if (current) shapes.setColor(1f, 0.91f, 0.61f, 1f);
                else shapes.setColor(0.73f, 0.73f, 0.75f, 0.80f);
                float line = Math.min(1.5f, cell * 0.06f);
                if (left) rect(x, y, line, height);
                if (right) rect(x + width - line, y, line, height);
                if (bottom) rect(x, y, width, line);
                if (top) rect(x, y + height - line, width, line);
            }
        }

        shapes.setColor(0.73f, 0.73f, 0.75f, 0.80f);
        for (PlacedRoom room : floor.getRooms()) {
            for (RoomConnector door : room.getRoom().getConnectors()) {
                if (room.getLink(door.getSlot()) == null) continue;
                float x = mapX + (room.getModuleX() + door.getModuleX() + 0.5f) * cell;
                float y = mapY + (room.getModuleY() + door.getModuleY() + 0.5f) * cell;
                float thickness = cell * 0.16f;
                if (door.getSide() == RoomConnector.Side.EAST) {
                    rect(x + cell / 2f - gap, y - thickness / 2f, gap * 2f, thickness);
                } else if (door.getSide() == RoomConnector.Side.NORTH) {
                    rect(x - thickness / 2f, y + cell / 2f - gap, thickness, gap * 2f);
                }
            }
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    /** Clips filled shapes in HUD coordinates, including partial rooms at the map edges. */
    private void rect(float x, float y, float width, float height) {
        float left = Math.max(x, clipX);
        float bottom = Math.max(y, clipY);
        float right = Math.min(x + width, clipX + clipWidth);
        float top = Math.min(y + height, clipY + clipHeight);
        if (right > left && top > bottom) shapes.rect(left, bottom, right - left, top - bottom);
    }

    public void dispose() {
        shapes.dispose();
    }
}
