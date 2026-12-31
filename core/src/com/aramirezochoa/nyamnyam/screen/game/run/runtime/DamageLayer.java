package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Combat affiliation, independent of physical collision layers. */
public enum DamageLayer implements ActorComponent {
    PLAYER(0b110),
    CREATURE(0b001),
    TRAP(0b011);

    private final int targetMask;

    DamageLayer(int targetMask) {
        this.targetMask = targetMask;
    }

    public boolean canDamage(DamageLayer target) {
        return target != null && (targetMask & (1 << target.ordinal())) != 0;
    }
}
