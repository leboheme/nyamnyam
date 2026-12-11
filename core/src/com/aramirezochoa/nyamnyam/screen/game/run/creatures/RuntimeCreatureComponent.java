package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeComponent;

/** Creature identity, authored properties and temporary mood attached to a runtime actor. */
public final class RuntimeCreatureComponent implements RuntimeComponent {
    public enum Mood { NEUTRAL, ANGRY, SCARED }

    private final CreatureType type;
    private final int layoutSpawnIndex;
    private final float walkSpeed;
    private Mood mood = Mood.NEUTRAL;
    private float moodRemaining;

    public RuntimeCreatureComponent(CreatureType type, int layoutSpawnIndex) {
        if (type == null) throw new IllegalArgumentException("Creature type is required");
        this.type = type;
        this.layoutSpawnIndex = layoutSpawnIndex;
        this.walkSpeed = type.getWalkSpeed();
    }

    public float getWalkSpeed() { return walkSpeed; }
    public Mood getMood() { return mood; }

    /** Applies a temporary mood; NEUTRAL clears it immediately. */
    public void setMood(Mood mood, float duration) {
        if (mood == null) throw new IllegalArgumentException("Creature mood is required");
        if (duration < 0) throw new IllegalArgumentException("Mood duration cannot be negative");
        this.mood = mood;
        moodRemaining = mood == Mood.NEUTRAL ? 0 : duration;
        if (moodRemaining == 0) this.mood = Mood.NEUTRAL;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        if (mood == Mood.NEUTRAL) return;
        moodRemaining -= deltaTime;
        if (moodRemaining <= 0) setMood(Mood.NEUTRAL, 0);
    }

    public int getLayoutSpawnIndex() { return layoutSpawnIndex; }
    public CreatureType getType() { return type; }
    public CreatureSize getSize() { return type.getSize(); }
    public RoomRole getRoomRole() { return type.getRoomRole(); }
    public EnemyDropConfig.Profile getDropProfile() { return type.getDropProfile(); }
}
