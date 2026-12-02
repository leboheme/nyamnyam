package com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayContext;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.AreaRuntime;
import com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance;
import com.aramirezochoa.nyamnyam.screen.game.run.RunCombatService;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.Creature;
import com.badlogic.gdx.utils.LongSet;
import com.badlogic.gdx.math.Vector2;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.Entity;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.meal.MealType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.bubble.Bubble;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.meal.common.RaiseType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.projectile.ProjectileStateFactory;

/**
 * Created by boheme on 26/01/15.
 */
public class Projectile extends Entity {


    private Avatar pitcher;
    private boolean friendly, transformToCandy;
    private int germination;
    private float elapsedLifetime;
    private final LongSet impactedEnemies = new LongSet();
    private final Vector2 spawnPosition = new Vector2();

    public void init(EntityType type, float x, float y, DirectionType lookingAt, GameplayContext gameWrapper, boolean friendly, boolean transformToCandy, Avatar pitcher) {
        impactedEnemies.clear();
        elapsedLifetime = 0;
        this.friendly = friendly;
        this.transformToCandy = transformToCandy;
        this.pitcher = pitcher;
        this.germination = -1;
        super.init(type, x, y, lookingAt, gameWrapper);
        if (type == ProjectileType.BEAM && gameWrapper instanceof AreaRuntime) {
            dimension.y = PrototypeBalance.BEAM_LOGICAL_HEIGHT;
            initBoxes();
            updateBoxes();
        }
        setCollisionLayer(type == ProjectileType.BOMB ? CollisionLayer.BOMB : CollisionLayer.NONE);
    }

    public void init(EntityType type, float x, float y, DirectionType lookingAt, GameplayContext gameWrapper, boolean friendly, boolean transformToCandy, int germination) {
        impactedEnemies.clear();
        elapsedLifetime = 0;
        this.friendly = friendly;
        this.transformToCandy = transformToCandy;
        super.init(type, x, y, lookingAt, gameWrapper);
        if (type == ProjectileType.BEAM && gameWrapper instanceof AreaRuntime) {
            dimension.y = PrototypeBalance.BEAM_LOGICAL_HEIGHT;
            initBoxes();
            updateBoxes();
        }
        setCollisionLayer(type == ProjectileType.BOMB ? CollisionLayer.BOMB : CollisionLayer.NONE);
        this.germination = germination;
    }

    /** Keep the advancing face in a nearby vertical opening, without steering through a wall. */
    public void placeBeamOrigin(float x, float y) {
        if (getType() == ProjectileType.BEAM && parent instanceof AreaRuntime) {
            float front = lookingAt == DirectionType.RIGHT ? x + dimension.x - 1 : x;
            AreaRuntime runtime = (AreaRuntime) parent;
            if (runtime.getBubbleTerrain().findFreePosition(front, y, 1, dimension.y, 0,
                    PrototypeBalance.BEAM_ORIGIN_VERTICAL_ADJUSTMENT, spawnPosition)) y = spawnPosition.y;
        }
        setPosition(x, y);
    }

    @Override protected float getRenderOffsetY(float frameHeight) {
        return getType() == ProjectileType.BEAM && parent instanceof AreaRuntime
                ? (dimension.y - frameHeight) / 2f : 0;
    }

    @Override
    public void update(float deltaTime) {
        if (parent.getCollisionWorld().isEnclosed()
                && (getType() == ProjectileType.SPIKE_BALL || getType() == ProjectileType.SPIKE)) {
            // Safety lifetime includes protected portal emergence, which skips Entity.update.
            elapsedLifetime += deltaTime;
            if (elapsedLifetime >= PrototypeBalance.SPIKE_MAX_LIFETIME_SECONDS) {
                setEnabled(false);
                remove(); // Also cancels portal transit and frees the pooled states/body.
                return;
            }
        }
        super.update(deltaTime);
    }

    @Override
    protected EntityState getInitialState() {
        return ((ProjectileType) type).getDefaultState(this, transformToCandy);
    }

    @Override
    protected void checkCollisions() {
        if (enabled) {
            if (friendly) {
                if (getParent().getCombatService() != null) {
                    for (int i = 0; i < getParent().getEntityWorld().getCreatures().size; i++) {
                        Creature creature =
                                getParent().getEntityWorld().getCreatures().get(i);
                        if (creature.box.overlaps(box) && getParent().getCombatService().hit(this, creature)) return;
                    }
                }
                for (int i = 0; i < getParent().getEntityWorld().getEnemies().size; i++) {
                    Enemy enemy = getParent().getEntityWorld().getEnemies().get(i);
                    if (enemy.box.overlaps(box)) {
                        RunCombatService combat = getParent().getCombatService();
                        if (combat != null) {
                            if (combat.hit(this, enemy)) return;
                            continue;
                        }
                        enemy.hit(transformToCandy);
                        if (!ProjectileType.SPIKE.equals(getType())) {
                            setCurrentState(ProjectileStateFactory.explode(this, false));
                        }

                    }
                }
            } else {
                if (!getParent().getEntityWorld().getMainAvatar().isInPortalTransit()
                        && box.overlaps(getParent().getEntityWorld().getMainAvatar().box)) {
                    getParent().getEntityWorld().getMainAvatar().hit();
                }
            }
        }
    }

    @Override
    public ProjectileType getType() {
        return (ProjectileType) type;
    }

    @Override
    public void remove() {
        super.remove();
        parent.getEntityWorld().removeProjectile(this);
    }

    @Override
    protected boolean isLoopAnimation() {
        if (ProjectileType.SPIKE.equals(getType())) {
            return false;
        } else {
            return true;
        }
    }

    @Override
    public void dampVelocity() {
        velocity.x *= getType().getDampingFactor();
    }

    @Override
    protected String getStatusCode() {
        return type.name();
    }

    public float getVelocity() {
        return ((ProjectileType) type).getVelocity();
    }

    public Avatar getPitcher() {
        return pitcher;
    }

    public boolean registerImpact(long enemyId) { return impactedEnemies.add(enemyId); }

    public int getGermination() {
        return germination;
    }

    @Override
    public void reset() {
        super.reset();
        pitcher = null;
        germination = -1;
        impactedEnemies.clear();
    }

    public void transform() {
        transform(false);
    }

    public void transform(boolean blocked) {
        RaiseType raiseType = getParent().getBubbleRaiseType();
        if (getParent() instanceof AreaRuntime) {
            float width = Constant.CANDY_DIMENSION.x, height = Constant.CANDY_DIMENSION.y;
            float x = position.x + (dimension.x - width) / 2f;
            float y = position.y + (dimension.y - height) / 2f;
            AreaRuntime runtime = (AreaRuntime) getParent();
            boolean fits = runtime.getBubbleTerrain().findFreePosition(x, y, width, height,
                    PrototypeBalance.BUBBLE_SPAWN_ADJUSTMENT, PrototypeBalance.BUBBLE_SPAWN_ADJUSTMENT, spawnPosition);
            Bubble bubble = EntityFactory.bubble(fits ? spawnPosition.x : x, fits ? spawnPosition.y : y,
                    getLookingAt(), getParent());
            bubble.getMotion().addImpulse(bubble.velocity, getMotion().getInertiaX(), getMotion().getInertiaY());
            getParent().getEntityWorld().addBubble(bubble);
            if (!fits) bubble.burst();
            // A blocked shot still bursts if the shooter has not cleared its spawn area.
            if (fits && blocked && pitcher == getParent().getEntityWorld().getMainAvatar()
                    && bubble.box.overlaps(pitcher.box)) bubble.burst();
        } else if (getParent().getEntityWorld().getMainAvatar().isTornadoBoost()) {
            getParent().addMeal(EntityFactory.tornado(MealType.AIR_TORNADO, raiseType, position.x, position.y, getLookingAt(), getParent()));
        } else {
            getParent().addMeal(EntityFactory.air(MealType.AIR, raiseType, position.x, position.y, getLookingAt(), getParent()));
        }
    }
}
