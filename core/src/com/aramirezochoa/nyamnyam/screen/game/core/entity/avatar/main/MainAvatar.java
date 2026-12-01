package com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.DataManager;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.GameWrapper;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayContext;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.Entity;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.meal.Meal;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.meal.MealType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.ProjectileType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.avatar.main.MainAvatarStateFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.avatar.main.SpawnEntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.avatar.main.LedgeTraversalState;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.LEDGE_GRAB_FORWARD_OFFSET;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.LEDGE_GRAB_INTENT_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.LEDGE_GRAB_VERTICAL_OFFSET;

/**
 * Created by boheme on 13/01/15.
 */
public abstract class MainAvatar extends Avatar {

    public float fireTimer, spawnTimer, garlicBoostTimer;
    protected boolean fireEnabled;
    protected boolean jumpIfPossible;
    private boolean jumpRequested;
    private boolean upRequested;
    private boolean downRequested;
    private boolean actionRequested;
    private boolean jumpHeldPreviously;
    private boolean jumpStartedOnGround;
    private float grabIntentRemaining;
    private boolean petBoost;
    protected boolean garlicBoost;
    private boolean chilliBoost;
    private boolean tornadoBoost;
    protected boolean secondJump;

    private Color color = new Color(1, 1, 1, 1);
    private float radians;
    private Rectangle topBox = new Rectangle();
    private Rectangle bottomBox = new Rectangle();
    private final Rectangle ledgeGrabBox = new Rectangle();

    @Override
    public void init(EntityType type, float x, float y, DirectionType lookingAt, GameplayContext gameWrapper) {
        super.init(type, x, y, lookingAt, gameWrapper);
        setCollisionLayer(CollisionLayer.PLAYER);
        fireTimer = 0;
        fireEnabled = true;
        jumpIfPossible = false;
        jumpRequested = false;
        upRequested = false;
        downRequested = false;
        actionRequested = false;
        jumpHeldPreviously = false;
        jumpStartedOnGround = false;
        grabIntentRemaining = 0;
        secondJump = false;
        petBoost = false;
        garlicBoost = false;
        chilliBoost = false;
        tornadoBoost = false;
        spawnTimer = getSpawnTime() * 2;
        color.a = 1;
        radians = 0;
    }

    /** Preserve the avatar and its state when a room composition transfers ownership. */
    public void moveToContext(GameplayContext context) {
        if (context == null) throw new IllegalArgumentException("Destination context is required");
        if (parent.getPortalService() != null) parent.getPortalService().cancel(this);
        parent = context;
    }

    @Override
    public float getSpawnTime() {
        return Constant.MAIN_AVATAR_TIME_SPAWN;
    }

    @Override
    protected void updateState(float deltaTime) {
        super.updateState(deltaTime);
        if (!fireEnabled) {
            fireTimer -= deltaTime;
            if (fireTimer <= 0) {
                fireEnabled = true;
            }
        }
        if (spawnTimer > 0) {
            spawnTimer -= deltaTime;
            radians += 10f;
            color.a = MathUtils.sinDeg(radians);
        }
        if (garlicBoost) {
            garlicBoostTimer -= deltaTime;
            if (garlicBoostTimer < 0) {
                scareEnemies(false);
            }
        }
        if (grounded) {
            secondJump = false;
        }
    }

    @Override
    protected EntityState getInitialState() {
        return MainAvatarStateFactory.spawn(this);
    }

    @Override
    protected void initBoxes() {
        super.initBoxes();
        bottomBox.width = topBox.width = box.width;
        bottomBox.height = box.height / 4;
        topBox.height = box.height * 3 / 4;
    }

    @Override
    protected void updateBoxes() {
        super.updateBoxes();
        bottomBox.x = box.x;
        bottomBox.y = box.y;
        topBox.x = box.x;
        topBox.y = box.y + box.height / 4;
    }

    @Override
    protected void drawBoxes() {
        GameWrapper.debugRenderer.begin(ShapeRenderer.ShapeType.Line);
        GameWrapper.debugRenderer.setColor(Color.ORANGE);
        GameWrapper.debugRenderer.rect(topBox.x, topBox.y, topBox.width, topBox.height);
        GameWrapper.debugRenderer.rect(bottomBox.x, bottomBox.y, bottomBox.width, bottomBox.height);
        GameWrapper.debugRenderer.end();
    }

    @Override
    protected void checkCollisions() {
        if (canReceiveHit()) {
            for (Meal meal : getParent().getEntityWorld().getFood()) {
                if (meal.box.overlaps(box)
                        && (getParent().getDropService() == null
                        || CollisionLayer.canCollide(getCollisionLayer(), meal.getCollisionLayer()))) {
                    checkEdible(meal);
                }
            }
            for (int i = 0; i < getParent().getEntityWorld().getEnemies().size; i++) {
                if (getParent().getEntityWorld().getEnemies().get(i).isCollisionActive()
                        && (getParent().getDropService() == null
                        || CollisionLayer.canCollide(getCollisionLayer(), getParent().getEntityWorld().getEnemies().get(i).getCollisionLayer()))
                        && box.overlaps(getParent().getEntityWorld().getEnemies().get(i).box)) {
                    if (garlicBoost && getParent().getEntityWorld().getEnemies().get(i).isEdible()) {
                        eat(getParent().getEntityWorld().getEnemies().get(i));
                    } else {
                        hit();
                    }
                }
            }
            jumpIfPossible = false;
        }
    }

    protected void checkEdible(Meal meal) {
        // JSON common food is collected by its resource service, without legacy eating rewards.
        if (getParent().getDropService() != null && (meal.getType().isFruit() || meal.getType().isVerdure())) return;
        if (meal.isEnabled()) {
            if (meal.getType().isBoost()) {
                checkBoost(meal);
            } else if (meal.getType().isVerdure() || meal.getType().isFruit()) {
                getParent().getMediaManager().playSound(MediaManager.SOUND_NYAM_MEAL);
                eat(meal);
            } else {
                // Check collision in detail
                if (meal.bottomBox.overlaps(topBox)) {
                    if (velocity.y >= 0) {
                        eat(meal);
                    }
                } else if ((meal.topBox.overlaps(bottomBox))) {
                    if (velocity.y <= 0) {
                        if (jumpIfPossible) {
                            createJump();
                            jumpIfPossible = false;
                            secondJump = false;
                        } else {
                            eat(meal);
                        }
                    }
                } else if (meal.leftBox.overlaps(box)) {
                    pushOrBePushed(meal);
                } else if (meal.rightBox.overlaps(box)) {
                    pushOrBePushed(meal);
                }
            }
        }
    }

    private void pushOrBePushed(Meal meal) {
        if (velocity.x != 0) { // push
            if (meal != null && meal.getLookingAt() != null && lookingAt.equals(meal.getLookingAt().flip())) {
                meal.velocity.x = velocity.x * 1.5f;
            }
        } else { // be pushed
            velocity.x = Constant.AVATAR_WALK_VELOCITY * Math.signum(meal.velocity.x);
        }
    }

    protected void createJump() {
        getParent().getMediaManager().playSound(MediaManager.SOUND_JUMP);
        setMovementY(getJumpVelocity());
    }

    private void checkBoost(Meal boost) {
        if (boost.isEnabled()) {
            switch (boost.getType()) {
                case BOOST_PIZZA:
                    getParent().getGameStatus().enableMovementBoost();
                    break;
                case BOOST_BURGER:
                    getParent().getGameStatus().enableFireLapseBoost();
                    break;
                case BOOST_MEAT:
                    getParent().getGameStatus().enableFireDistanceBoost();
                    break;
                case BOOST_HOTDOG:
                    getParent().getGameStatus().enableFireVelocityBoost();
                    break;
                case BOOST_LIVE:
                    getParent().getGameStatus().increaseLive();
                    break;
                case BOOST_CATERPILLAR:
                    getParent().addPet(EntityFactory.tfly(this));
                    petBoost = true;
                    break;
                case BOOST_EGG:
                    getParent().addPet(EntityFactory.gluty(boost.position.x, boost.position.y, lookingAt, getParent()));
                    petBoost = true;
                    break;
                case BOOST_GARLIC:
                    scareEnemies(true);
                    break;
                case BOOST_CHILLI:
                    chilliBoost = true;
                    break;
                case BOOST_TORNADO:
                    tornadoBoost = true;
                    break;
            }
            eat(boost);
            if (!MealType.BOOST_LIVE.equals(boost.getType())) {
                getParent().getMediaManager().playSound(MediaManager.SOUND_NYAM_BOOST);
            }
        }
    }

    private void scareEnemies(boolean scare) {
        garlicBoost = scare;
        garlicBoostTimer = Constant.MAIN_AVATAR_TIME_GARLIC_BOOST;
        for (int i = 0; i < getParent().getEntityWorld().getEnemies().size; i++) {
            getParent().getEntityWorld().getEnemies().get(i).setScared(scare);
        }
    }

    protected void eat(Entity entity) {
        setCurrentState(MainAvatarStateFactory.eat(this, entity));
    }

    public abstract void left();

    public abstract void right();

    /** UP controls ledge interaction independently of the physical jump button. */
    public void up() {
        if (canReceiveHit()) upRequested = true;
    }

    public void jump() {
        if (canPerformAction()) {
            jumpRequested = true;
            if (grounded) {
                jumpStartedOnGround = true;
                createJump();
            } else if (velocity.y < 0) {
                jumpIfPossible = true;
            }
        }
    }

    /** Read-only upper quadrant, with independent forward and upward offsets from the logical body. */
    public Rectangle getLedgeGrabBounds() {
        float width = dimension.x / 2f, height = dimension.y / 2f;
        float x = lookingAt == DirectionType.RIGHT ? position.x + width + LEDGE_GRAB_FORWARD_OFFSET
                : position.x - LEDGE_GRAB_FORWARD_OFFSET;
        return ledgeGrabBox.set(x, position.y + height + LEDGE_GRAB_VERTICAL_OFFSET, width, height);
    }

    /** Action A only fires; ledge intent comes from a fresh airborne jump press. */
    public void action() {
        if (getParent().getCombatService() == null) {
            fire();
        } else if (canReceiveHit()) {
            actionRequested = true;
        }
    }

    public void down() {
        if (canReceiveHit()) downRequested = true;
    }

    /** Physical jump held state, also used to rebound on bubbles. */
    public boolean consumeJumpRequest() {
        boolean requested = jumpRequested;
        jumpRequested = false;
        return requested;
    }

    public void updateLedgeInput(float deltaTime, boolean jumpHeld) {
        boolean up = upRequested;
        upRequested = false;
        boolean action = actionRequested;
        actionRequested = false;
        boolean down = downRequested;
        downRequested = false;
        grabIntentRemaining = Math.max(0, grabIntentRemaining - deltaTime);
        if (jumpHeld && !jumpHeldPreviously && !jumpStartedOnGround && !grounded
                && canPerformAction()) grabIntentRemaining = LEDGE_GRAB_INTENT_SECONDS;
        jumpHeldPreviously = jumpHeld;
        jumpStartedOnGround = false;
        if (down) grabIntentRemaining = 0;
        if (getParent().getCombatService() == null) return;
        if (currentState instanceof LedgeTraversalState) {
            ((LedgeTraversalState) currentState).control(up, down);
        } else {
            tryLedgeGrab();
            if (action) fire();
        }
    }

    /** Buffered airborne press is checked before and after ordinary movement. */
    public boolean tryLedgeGrab() {
        if (grabIntentRemaining <= 0 || !LedgeTraversalState.tryGrab(this)) return false;
        grabIntentRemaining = 0;
        return true;
    }

    /** Attached traversal only returns control after reaching a valid ordinary-physics pose. */
    public void leaveLedge(boolean grounded) {
        grabIntentRemaining = 0;
        this.grounded = grounded;
        getMotion().reset();
        velocity.setZero();
        setCurrentState(MainAvatarStateFactory.idle(this));
    }

    public void rebound() {
        if (getMotion() != null) getMotion().stopVertical(velocity);
        createJump();
        grounded = false;
        secondJump = false;
    }

    public abstract void fire();

    public void createFire() {
        if (chilliBoost) {
            getParent().getMediaManager().playSound(MediaManager.SOUND_SHOT_FIRE);
            getParent().addProjectile(EntityFactory.projectile(ProjectileType.FIRE_BALL, this, getLookingAt(), true, false));
            resetFire();
        } else if (tornadoBoost) {
            getParent().getMediaManager().playSound(MediaManager.SOUND_SHOT_FIRE);
            getParent().addProjectile(EntityFactory.projectile(ProjectileType.BEAM, this, getLookingAt(), true, true));
            resetFire();
        } else if (!garlicBoost) {
            createNormalFire();
            resetFire();
        }
    }

    protected abstract void createNormalFire();

    public void resetFire() {
        fireEnabled = false;
        float boostRate = (getParent().getGameStatus().isFireLapseBoost() || isSpecialBusted())
                ? Constant.MAIN_AVATAR_BOOST_FIRE_RATE : 1f;
        fireTimer = Constant.MAIN_AVATAR_FIRE_TIME_LAPSE / boostRate;
    }

    @Override
    public float getFireDistance() {
        return Constant.BEAM_DISTANCE * (getParent().getGameStatus().isFireDistanceBoost() || isSpecialBusted() ? Constant.MAIN_AVATAR_BOOST_FIRE_DISTANCE : 1f);
    }

    @Override
    public float getFireVelocity() {
        return Constant.BEAM_VELOCITY * (getParent().getGameStatus().isFireVelocityBoost() || isSpecialBusted() ? Constant.MAIN_AVATAR_BOOST_FIRE_VELOCITY : 1f);
    }

    public boolean canPerformAction() {
        return canReceiveHit() && !(currentState instanceof LedgeTraversalState);
    }

    /** Climbing locks controls, but grants no invulnerability. */
    public boolean canReceiveHit() {
        return enabled && !currentState.getCode().equals(SpawnEntityState.CODE);
    }

    @Override
    public void die() {
        super.die();
        getParent().mainAvatarDead();
    }

    public void dieStuff() {
        DataManager.INSTANCE.getGameStatus().decreaseLive();
        if (petBoost) {
            for (int i = 0; i < getParent().getEntityWorld().getPets().size; i++) {
                getParent().getEntityWorld().getPets().get(i).die();
            }
        }
    }

    public void hit() {
        if (getParent().getSurvivalService() != null) {
            getParent().getSurvivalService().hit(this);
            return;
        }
        synchronized (enabled) {
            if (enabled && spawnTimer < 0) {
                enabled = false;
                getParent().getMediaManager().playSound(MediaManager.SOUND_NYAM_HIT);
                setCurrentState(MainAvatarStateFactory.dead(this));
            }
        }
    }

    @Override
    protected Color getColor() {
        if (spawnTimer < 0) {
            return super.getColor();
        } else {
            return color;
        }
    }

    public boolean isSpecialBusted() {
        return chilliBoost || tornadoBoost;
    }

    public boolean isTornadoBoost() {
        return tornadoBoost;
    }

    public abstract boolean isAirSkilled();
}
