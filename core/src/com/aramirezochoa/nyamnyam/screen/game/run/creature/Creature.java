package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayContext;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityStateFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionTrait;
import com.aramirezochoa.nyamnyam.screen.game.run.CombatResident;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.badlogic.gdx.graphics.Color;

/** One runtime body for all JSON species; abilities and decisions are composed. */
public final class Creature extends Avatar implements CombatResident {
    private CreatureBehavior behavior;
    private boolean soulless, frightened;
    private int layoutSpawnIndex = -1;

    public void init(CreatureType type, float x, float y, DirectionType facing, GameplayContext context) {
        behavior = type.newBehavior();
        super.init(type, x, y, facing, context);
        setCollisionLayer(CollisionLayer.ENEMY); // Physical contact category, not room role.
        layoutSpawnIndex = -1;
        soulless = frightened = false;
        behavior.init(this);
    }

    public CreatureType getCreatureType() { return (CreatureType) type; }
    public CreatureBehavior getBehavior() { return behavior; }
    public RoomRole getRoomRole() { return getCreatureType().getRoomRole(); }
    public void setLayoutSpawnIndex(int index) { layoutSpawnIndex = index; }
    @Override public int getLayoutSpawnIndex() { return layoutSpawnIndex; }
    @Override public Avatar getBody() { return this; }
    @Override public EnemyDropConfig.Profile getDropProfile() { return getCreatureType().getDropProfile(); }
    public void setFrightened(boolean frightened) { this.frightened = frightened; }
    @Override public VisionTrait getVisionTrait() {
        return behavior instanceof VisionTrait ? (VisionTrait) behavior : null;
    }

    @Override protected EntityState getInitialState() {
        CreatureState state = EntityStateFactory.state(CreatureState.class);
        state.setAvatar(this);
        return state;
    }

    @Override protected float getBoxOffset() { return 0; }
    @Override protected boolean isLoopAnimation() {
        String code = currentState.getCode();
        return "WALK".equals(code) || "STAND".equals(code);
    }
    @Override protected DirectionType getFacingOverride() {
        return behavior == null ? null : behavior.getFacingOverride(this);
    }
    @Override public float getVelocity() { return getCreatureType().getWalkSpeed(); }
    @Override protected void checkCollisions() { }
    @Override public void dampVelocity() { velocity.x *= Constant.DAMPING; }

    @Override public void update(float deltaTime) {
        if (!soulless) { super.update(deltaTime); return; }
        previousPosition.set(position);
        setMovementX(0);
        GameWrapperAssistant.updateEntity(this, deltaTime, false);
        updateBoxes();
    }

    @Override public void notifyWall() {
        if (!soulless && behavior != null) behavior.onWallContact();
    }

    public void receiveCreatureAttack(Creature attacker) {
        if (isCollisionActive()) behavior.onCreatureAttack(attacker);
    }

    @Override public void separateSoul() {
        soulless = true;
        setMovementX(0);
        acceleration.setZero();
    }

    @Override public void restoreSoul() { soulless = false; }

    @Override public void beginDefeatedFlight() {
        parent.getEntityWorld().removeCreature(this);
        setEnabled(false);
        velocity.setZero();
        if (getMotion() != null) getMotion().reset();
        acceleration.setZero();
        grounded = false;
    }

    @Override public void remove() {
        parent.getEntityWorld().removeCreature(this);
        super.remove();
    }

    @Override protected Color getColor() {
        return frightened ? Constant.ENEMY_SCARED_COLOR : super.getColor();
    }

    @Override public void reset() {
        behavior = null;
        soulless = frightened = false;
        layoutSpawnIndex = -1;
    }
}
