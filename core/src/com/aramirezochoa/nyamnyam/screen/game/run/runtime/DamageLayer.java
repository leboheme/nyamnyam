package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Combat affiliation, independent of physical collision layers. */
public enum DamageLayer implements ActorComponent {
    PLAYER,
    CREATURE,
    TRAP
}
