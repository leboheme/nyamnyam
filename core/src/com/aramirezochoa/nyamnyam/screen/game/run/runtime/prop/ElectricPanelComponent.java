package com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop;

import com.aramirezochoa.nyamnyam.screen.game.room.ElectricPanelSpawn.Pattern;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;

/** Runs the authored pulse pattern and renders its indicator and discharge. */
final class ElectricPanelComponent implements ActorComponent, Renderer {
    private static final float PULSE_SECONDS = 0.6f;
    private static final float OFF_SECONDS = 0.1f;
    private static final float SPARK_FRAME_SECONDS = 0.1f;
    private enum State { GREEN, RED, OFF }
    private final State[] pulses;
    private final AtlasRegion panel, green, red;
    private final AtlasRegion[] sparks = new AtlasRegion[3];
    private float elapsed;

    ElectricPanelComponent(TextureAtlas atlas, Pattern pattern) {
        pulses = switch (pattern) {
            case ALTERNATING -> new State[] {State.GREEN, State.RED};
            case TWO_SAFE -> new State[] {State.GREEN, State.GREEN, State.RED};
            case DOUBLE_DISCHARGE -> new State[] {State.GREEN, State.GREEN, State.RED, State.RED};
        };
        panel = atlas.findRegion("ELECTRIC_PANEL_PANEL");
        green = atlas.findRegion("ELECTRIC_PANEL_LED_GREEN");
        red = atlas.findRegion("ELECTRIC_PANEL_LED_RED");
        for (int i = 0; i < sparks.length; i++) {
            sparks[i] = atlas.findRegion("ELECTRIC_PANEL_ELECTRICITY_" + (i + 1));
            if (sparks[i] == null) throw new IllegalStateException("Missing electric panel spark " + (i + 1));
        }
        if (panel == null || green == null || red == null) {
            throw new IllegalStateException("Missing electric panel artwork");
        }
    }

    private State state() {
        if (elapsed % PULSE_SECONDS >= PULSE_SECONDS - OFF_SECONDS) return State.OFF;
        return pulses[(int) (elapsed / PULSE_SECONDS)];
    }

    boolean isRed() { return state() == State.RED; }

    @Override public void update(float deltaTime, Actor actor) {
        elapsed = (elapsed + deltaTime) % (PULSE_SECONDS * pulses.length);
    }

    @Override public void render(Actor actor, SpriteBatch batch) {
        Rectangle bounds = actor.getCollision().bounds;
        float size = panel.getRegionWidth() / (float) WORLD_PIXELS_PER_METER;
        float x = bounds.x + (bounds.width - size) / 2;
        float y = bounds.y + (bounds.height - size) / 2;
        batch.draw(panel, x, y, size, size);
        switch (state()) {
            case GREEN -> batch.draw(green, x, y, size, size);
            case RED -> {
                batch.draw(red, x, y, size, size);
                int frame = (int) ((elapsed % PULSE_SECONDS) / SPARK_FRAME_SECONDS) % sparks.length;
                batch.draw(sparks[frame], x, y, size, size);
            }
            case OFF -> { }
        }
    }
}
