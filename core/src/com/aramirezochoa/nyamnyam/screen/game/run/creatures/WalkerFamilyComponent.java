package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ContactHandler;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.WALKER_ALARM_COOLDOWN_SECONDS;

/** Spreads alarm between running and patrolling Walkers and routes charge contacts with Nyam. */
final class WalkerFamilyComponent implements ContactHandler {
    private final ActorStateMachine<Actor, CreatureAction> states;
    private final CreatureAction alarmAction;
    private final float towardPlayerChance;
    private final Runnable onChargeContact;
    private final Vector2 playerPosition = new Vector2();
    private float alarmCooldown;

    WalkerFamilyComponent(ActorStateMachine<Actor, CreatureAction> states, CreatureAction alarmAction,
                          float towardPlayerChance, Runnable onChargeContact) {
        this.states = states;
        this.alarmAction = alarmAction;
        this.towardPlayerChance = towardPlayerChance;
        this.onChargeContact = onChargeContact;
        states.onExit(CreatureAction.PATROL, owner -> alarmCooldown = WALKER_ALARM_COOLDOWN_SECONDS);
    }

    @Override public void update(float deltaTime, Actor owner) {
        if (states.is(CreatureAction.PATROL)) {
            alarmCooldown = Math.max(0, alarmCooldown - deltaTime);
        }
    }

    private boolean canReceiveAlarm() {
        return states.is(CreatureAction.PATROL) && alarmCooldown <= 0;
    }

    @Override public boolean copyOtherContactBounds(Actor other, Rectangle before, Rectangle now) {
        boolean walkerContact = canReceiveAlarm()
                && other.getComponent(WalkerFamilyComponent.class) != null;
        boolean chargingPlayer = onChargeContact != null && states.is(CreatureAction.CHARGE)
                && other.getComponent(PlayerComponent.class) != null;
        return (walkerContact || chargingPlayer) && ContactHandler.super.copyOtherContactBounds(other, before, now);
    }

    @Override public void onContact(Actor owner, Actor other, boolean otherRebounded) {
        if (states.is(CreatureAction.CHARGE) && onChargeContact != null && owner.getMotion().grounded
                && other.getComponent(PlayerComponent.class) != null) {
            onChargeContact.run();
            return;
        }
        if (!canReceiveAlarm()) return;
        WalkerFamilyComponent walker = other.getComponent(WalkerFamilyComponent.class);
        if (walker == null || !walker.isRunning(other)) return;
        if (!states.transitionTo(alarmAction, owner)) return;

        Intent intent = owner.getIntentComponent().getIntent();
        if (!AiQueries.playerPosition(playerPosition)) return;
        Rectangle body = owner.getCollision().bounds;
        float dx = playerPosition.x - (body.x + body.width / 2);
        if (Math.abs(dx) <= COLLISION_EPSILON) return;
        DirectionType toward = dx < 0 ? DirectionType.LEFT : DirectionType.RIGHT;
        intent.facing = AiQueries.rollAgainstPlayer(owner, towardPlayerChance) ? toward : toward.flip();
    }

    private boolean isRunning(Actor owner) {
        // A newly alerted Walker starts running on its next movement update.
        return (states.is(CreatureAction.PANIC) || states.is(CreatureAction.CHARGE))
                && owner.getIntentComponent().getIntent().horizontal != 0;
    }
}
