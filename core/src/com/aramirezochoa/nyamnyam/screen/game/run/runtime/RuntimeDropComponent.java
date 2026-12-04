package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Persistent identity and flight state for an actor-runtime drop. */
public final class RuntimeDropComponent implements RuntimeComponent {
    public enum Kind { FOOD, TOOTH }

    private final Kind kind;
    private final int typeId;
    private boolean landed;

    public RuntimeDropComponent(Kind kind, int typeId) {
        if (kind == null) throw new IllegalArgumentException("Drop kind is required");
        this.kind = kind;
        this.typeId = typeId;
    }

    public Kind getKind() { return kind; }
    public int getTypeId() { return typeId; }
    public boolean isLanded() { return landed; }
    public void setLanded(boolean landed) { this.landed = landed; }
}
