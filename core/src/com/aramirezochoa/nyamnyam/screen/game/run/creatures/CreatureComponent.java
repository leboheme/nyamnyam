package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.CaptureHandler;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ANGRY_DAMAGE_MULTIPLIER;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_ANGER_SECONDS;

/** Creature identity, temporary mood and behavior. */
public final class CreatureComponent implements CaptureHandler {
    public enum Mood { NEUTRAL, ANGRY, SCARED }

    private final CreatureType type;
    private final int layoutSpawnIndex;
    private CreatureStrategy strategy;
    private Mood mood = Mood.NEUTRAL;
    private float moodRemaining;

    CreatureComponent(CreatureType type, int layoutSpawnIndex) {
        if (type == null) throw new IllegalArgumentException("Creature type is required");
        this.type = type;
        this.layoutSpawnIndex = layoutSpawnIndex;
    }

    public float getWalkSpeed() { return type.getWalkSpeed(); }
    public Mood getMood() { return mood; }

    public float attackDamage(float baseDamage) {
        return mood == Mood.ANGRY ? baseDamage * ANGRY_DAMAGE_MULTIPLIER : baseDamage;
    }

    void bindStrategy(CreatureStrategy strategy) {
        this.strategy = strategy;
    }

    public CreatureAction currentAction() { return strategy.currentAction(); }

    @Override public void onCaptured(Actor owner) {
        if (mood == Mood.ANGRY) clearMood();
        strategy.onCaptured(owner);
    }

    @Override public void onReleased(Actor owner) {
        mood = Mood.ANGRY;
        moodRemaining = CREATURE_ANGER_SECONDS;
        strategy.onReleased(owner);
    }

    private void clearMood() {
        mood = Mood.NEUTRAL;
        moodRemaining = 0;
    }

    @Override public void update(float deltaTime, Actor actor) {
        if (mood != Mood.NEUTRAL) {
            moodRemaining -= deltaTime;
            if (moodRemaining <= 0) clearMood();
        }
        strategy.update(deltaTime, actor);
    }

    public int getLayoutSpawnIndex() { return layoutSpawnIndex; }
    public CreatureType getType() { return type; }
    public CreatureSize getSize() { return type.getSize(); }
    public RoomRole getRoomRole() { return type.getRoomRole(); }
    public EnemyDropConfig.Profile getDropProfile() { return type.getDropProfile(); }
}
