package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Marks the single player actor in a JSON area. */
public final class RuntimePlayerComponent implements RuntimeComponent {
    private float invulnerability;
    private boolean defeated;

    @Override public void update(float deltaTime, RuntimeActor actor) {
        invulnerability = Math.max(0, invulnerability - deltaTime);
    }

    public boolean canReceiveHit() { return !defeated && invulnerability <= 0; }
    public void protect(float seconds) { invulnerability = seconds; }
    public boolean isDefeated() { return defeated; }
    public void defeat() { defeated = true; }
}
