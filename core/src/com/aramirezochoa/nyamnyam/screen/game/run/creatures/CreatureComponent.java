package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.CaptureHandler;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ANGRY_DAMAGE_MULTIPLIER;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_ANGER_SECONDS;

/** Creature identity, temporary anger and behavior. */
public final class CreatureComponent implements CaptureHandler {
    private final CreatureType type;
    private final int layoutSpawnIndex;
    private CreatureStrategy strategy;
    private float angerRemaining;

    CreatureComponent(CreatureType type, int layoutSpawnIndex) {
        if (type == null) throw new IllegalArgumentException("Creature type is required");
        this.type = type;
        this.layoutSpawnIndex = layoutSpawnIndex;
    }

    public float getWalkSpeed() { return type.getWalkSpeed(); }
    public boolean isAngry() { return angerRemaining > 0; }

    public float attackDamage(float baseDamage) {
        return isAngry() ? baseDamage * ANGRY_DAMAGE_MULTIPLIER : baseDamage;
    }

    void bindStrategy(CreatureStrategy strategy) {
        this.strategy = strategy;
    }

    public CreatureAction currentAction() { return strategy.currentAction(); }

    @Override public void onCaptured(Actor owner) {
        angerRemaining = 0;
        strategy.onCaptured(owner);
    }

    @Override public void onReleased(Actor owner) {
        angerRemaining = CREATURE_ANGER_SECONDS;
        strategy.onReleased(owner);
    }

    @Override public void update(float deltaTime, Actor actor) {
        angerRemaining = Math.max(0, angerRemaining - deltaTime);
        strategy.update(deltaTime, actor);
    }

    public int getLayoutSpawnIndex() { return layoutSpawnIndex; }
    public CreatureType getType() { return type; }
    public CreatureSize getSize() { return type.getSize(); }
    public RoomRole getRoomRole() { return type.getRoomRole(); }
    public EnemyDropConfig.Profile getDropProfile() { return type.getDropProfile(); }
}
