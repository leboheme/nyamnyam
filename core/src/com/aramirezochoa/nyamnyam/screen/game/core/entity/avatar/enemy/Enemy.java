package com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy;

import com.badlogic.gdx.graphics.Color;
import com.aramirezochoa.nyamnyam.screen.game.run.enemy.EnemyBehavior;
import com.aramirezochoa.nyamnyam.screen.game.run.CombatResident;
import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.Creature;
import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayContext;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.meal.MealType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionTrait;

/**
 * Created by boheme on 14/01/15.
 */
public abstract class Enemy extends Avatar implements CombatResident {

    private boolean angry, scared, soulless;
    private int layoutSpawnIndex = -1;

    /** Stable within the selected authored layout; -1 denotes a runtime-created enemy. */
    public int getLayoutSpawnIndex() { return layoutSpawnIndex; }
    @Override public Avatar getBody() { return this; }
    @Override public EnemyDropConfig.Profile getDropProfile() {
        return EnemyDropConfig.resolve((EnemyType) getType());
    }
    @Override public RoomRole getRoomRole() { return RoomRole.ENEMY; }
    @Override public VisionTrait getVisionTrait() {
        return currentState instanceof VisionTrait ? (VisionTrait) currentState : null;
    }
    public void setLayoutSpawnIndex(int index) { layoutSpawnIndex = index; }

    @Override
    public void init(EntityType type, float x, float y, DirectionType lookingAt, GameplayContext gameWrapper) {
        super.init(type, x, y, lookingAt, gameWrapper);
        setCollisionLayer(CollisionLayer.ENEMY);
        layoutSpawnIndex = -1;
        angry = false;
        scared = false;
        soulless = false;
    }

    @Override
    public void remove() {
        super.remove();
        parent.getEntityWorld().removeEnemy(this);
    }

    @Override
    protected EntityState getDefaultIdleState() {
        return getInitialState();
    }

    /**
     * @return true if the enemy is dead, otherwise (eg: boss), it'll return false
     */
    public boolean hit(boolean transformToCandy) {
        if (transformToCandy) {
            parent.addMeal(EntityFactory.candy(this));
        } else {
            getParent().getMediaManager().playSound(MediaManager.SOUND_HIT_PROJECTILE);
            awardLegacyScore();
            getParent().addMeal(EntityFactory.fruit(position.x + dimension.x / 2, position.y, MealType.randomFruit(), getParent()));
        }
        remove();
        return true;
    }

    /** Soul separation suspends decisions, not the body's shared movement/terrain physics. */
    public void separateSoul() {
        soulless = true;
        setMovementX(0);
        acceleration.setZero();
    }

    public void restoreSoul() { soulless = false; }

    @Override
    public void update(float deltaTime) {
        if (!soulless) {
            super.update(deltaTime);
            return;
        }
        previousPosition.set(position);
        setMovementX(0);
        GameWrapperAssistant.updateEntity(this, deltaTime, false);
        updateBoxes();
    }

    public void captureInBubble() {
        parent.getEntityWorld().removeEnemy(this);
        setEnabled(false);
        velocity.setZero();
        if (getMotion() != null) getMotion().reset();
        acceleration.setZero();
        grounded = false;
    }

    /** Combat owns this enemy until its defeated flight lands; it cannot hit or block anything. */
    public void beginDefeatedFlight() {
        parent.getEntityWorld().removeEnemy(this);
        setEnabled(false);
        velocity.setZero();
        if (getMotion() != null) getMotion().reset();
        acceleration.setZero();
        grounded = false;
    }

    public void escapeBubble(float x, float y, DirectionType facing) {
        setPosition(x, y);
        setLookingAt(facing);
        velocity.setZero();
        if (getMotion() != null) getMotion().reset();
        acceleration.setZero();
        grounded = false;
        setEnabled(true);
        parent.addEnemy(this);
    }

    @Override
    protected void checkCollisions() {
        // nothing
    }

    @Override
    protected boolean isLoopAnimation() {
        return currentState.getCode().equals("WALK") || currentState.getCode().equals("STAND") || currentState.getCode().equals("THINK");
    }

    public void anger(boolean anger) {
        this.angry = anger;
    }

    @Override
    protected Color getColor() {
        if (scared) {
            return Constant.ENEMY_SCARED_COLOR;
        } else if (angry) {
            return Constant.ENEMY_ANGRY_COLOR;
        } else {
            return super.getColor();
        }
    }

    @Override
    public float getVelocity() {
        return getWalkVelocity() * (angry ? 1.5f : 1f);
    }

    protected float getWalkVelocity() {
        return Constant.ENEMY_WALK_VELOCITY;
    }

    public void setScared(boolean scared) {
        this.scared = scared;
    }

    @Override
    protected int getEatenScore() {
        return Constant.SCORE_ENEMY;
    }

    public boolean canFire() {
        return !scared;
    }

    public boolean isEdible() {
        return isEnabled() && scared;
    }

    public boolean isBoss() {
        return false;
    }

    @Override
    public void notifyWall() {
        if (soulless) return;
        super.notifyWall();
        if (currentState instanceof EnemyBehavior) {
            ((EnemyBehavior) currentState).onWallContact();
        } else {
            lookingAt = lookingAt.flip();
        }
    }

    public void receiveCreatureAttack(Creature attacker) {
        if (parent.getCombatService() != null && isCollisionActive() && currentState instanceof EnemyBehavior) {
            ((EnemyBehavior) currentState).onCreatureAttack(attacker);
        }
    }
}
