package com.aramirezochoa.nyamnyam.screen.game.core.entity;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Pool;
import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.BodyMotion;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_TERMINAL_FALL_SPEED;
import com.aramirezochoa.nyamnyam.screen.game.core.GameWrapper;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayContext;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionBody;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.avatar.enemy.EnemyStateFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.common.DieEntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.common.ExplodeEntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.meal.MealStateFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.meal.candy.LiberateCandyState;

import java.util.HashMap;
import java.util.Map;

/**
 * Created by boheme on 13/01/15.
 */
public abstract class Entity implements Pool.Poolable, CollisionBody {
    private final BodyMotion motion = new BodyMotion();

    protected GameplayContext parent;
    private long id;
    private CollisionLayer collisionLayer = CollisionLayer.NONE;
    protected Pool pool;
    protected EntityType type;
    protected DirectionType lookingAt;
    protected EntityState currentState;
    public boolean dead;
    public volatile Boolean enabled = Boolean.FALSE;

    public Vector2 dimension = new Vector2(0f, 0f);
    public Rectangle box = new Rectangle();
    public final Vector2 previousPosition = new Vector2();
    public Vector2 position = new Vector2(0f, 0f);
    public Vector2 velocity = new Vector2(0f, 0f);
    public Vector2 acceleration = new Vector2(0f, 0f);

    // Frame & animations
    private TextureRegion currentFrame;
    private float renderRotation;
    private float currentFrameTimer;
    private Animation<TextureRegion> currentAnimation;
    private String currentAnimationKey;
    private Map<String, Animation> animations;
    public boolean grounded;

    public void init(EntityType type, float x, float y, DirectionType lookingAt, GameplayContext gameWrapper) {
        this.parent = gameWrapper;
        motion.reset();
        renderRotation = 0;
        this.id = gameWrapper.nextEntityId();
        this.type = type;
        collisionLayer = CollisionLayer.NONE;
        this.lookingAt = lookingAt;
        this.dimension.x = type.getDimension().x;
        this.dimension.y = type.getDimension().y;
        this.velocity.x = this.velocity.y = 0;
        this.acceleration.x = this.acceleration.y = 0;
        this.position.x = x;
        this.position.y = y;
        previousPosition.set(position);
        initBoxes();
        updateBoxes();
        this.currentState = getInitialState();
        this.currentState.init();
        this.dead = false;
        this.enabled = true;
        this.animations = new HashMap<String, Animation>();
        this.currentAnimation = new Animation(0.1f, gameWrapper.getTextureAtlas().findRegions(getFullCode()));
        this.currentFrameTimer = 0;
        this.currentFrame = currentAnimation.getKeyFrame(currentFrameTimer);
        this.currentAnimationKey = getFullCode();
        this.animations.put(currentAnimationKey, currentAnimation);
        if (isLoopAnimation()) {
            this.currentAnimation.setPlayMode(Animation.PlayMode.LOOP);
        }
        this.parent = gameWrapper;
        this.grounded = false;
    }

    protected String getFullCode() {
        if (LiberateCandyState.CODE.equals(currentState.getCode())
                || ExplodeEntityState.CODE.equals(currentState.getCode())) {
            return ExplodeEntityState.CODE;
        } else if (DieEntityState.CODE.equals(currentState.getCode())) {
            return DieEntityState.CODE;
        } else if (ExplodeEntityState.BIG_EXPLOSION.equals(currentState.getCode())) {
            return ExplodeEntityState.BIG_EXPLOSION;
        } else {
            return getStatusCode();
        }
    }

    protected String getStatusCode() {
        return type.name() + "_" + currentState.getCode();
    }

    public void update(float deltaTime) {
        previousPosition.set(position);
        updateState(deltaTime);
        updateBoxes();
        if (dead) {
            remove();
        } else {
            if (!isInPortalTransit()) checkCollisions();
            updateFacingFromMovement();
            try {
                updateAnimation(deltaTime);
            } catch (Exception e) {
                Gdx.app.error("Entity " + getClass(), "Full code: " + getFullCode());
            }
        }
    }

    protected void initBoxes() {
        box.set(position.x + getBoxOffset(), position.y + getBoxOffset(), dimension.x - 2 * getBoxOffset(), dimension.y - 2 * getBoxOffset());
    }

    protected void updateBoxes() {
        box.x = position.x + getBoxOffset();
        box.y = position.y + getBoxOffset();
    }

    protected float getBoxOffset() {
        return Constant.ENTITY_BOX_OFFSET;
    }

    protected void updateState(float deltaTime) {
        if (currentState.update(deltaTime)) {
            setCurrentState(getDefaultIdleState());
        }
    }

    protected abstract EntityState getInitialState();

    protected EntityState getDefaultIdleState() {
        return EnemyStateFactory.idle(this);
    }

    public void setCurrentState(EntityState newState) {
        if (currentState != null) {
            currentState.free();
        }
        currentState = newState;
    }

    protected abstract void checkCollisions();

    public void remove() {
        free();
    }

    public void free() {
        if (parent.getPortalService() != null) parent.getPortalService().cancel(this);
        currentState.free();
        pool.free(this);
    }

    private void updateAnimation(float deltaTime) {
        String newAnimationKey = getFullCode();
        if (!currentAnimationKey.equals(newAnimationKey)) {
            if (!animations.containsKey(newAnimationKey)) {
                animations.put(newAnimationKey, new Animation(0.1f, getTextureAtlas().findRegions(newAnimationKey)));
            }
            currentAnimation = animations.get(newAnimationKey);
            if (isLoopAnimation()) {
                currentAnimation.setPlayMode(Animation.PlayMode.LOOP);
            }
            currentAnimationKey = newAnimationKey;
            currentFrameTimer = 0;
        } else {
            currentFrameTimer += deltaTime;
        }
        currentFrame = currentAnimation.getKeyFrame(currentFrameTimer);
    }

    public void setRenderRotation(float degrees) { renderRotation = degrees; }
    public float getRenderRotation() { return renderRotation; }

    /** Independent region for short visual effects; never retains this pooled entity. */
    public TextureRegion copyCurrentFrame() { return new TextureRegion(currentFrame); }

    protected abstract boolean isLoopAnimation();

    /** Optional state-owned orientation. Null means that orientation follows horizontal movement. */
    protected DirectionType getFacingOverride() { return null; }

    /** Applies the default movement-facing rule before animation reads the orientation. */
    protected void updateFacingFromMovement() {
        DirectionType override = getFacingOverride();
        if (override != null) {
            lookingAt = override;
        } else if (velocity.x != 0) {
            lookingAt = velocity.x > 0 ? DirectionType.RIGHT : DirectionType.LEFT;
        }
    }

    /** Most entities use atlas pixels directly; sized variants can scale their own frame. */
    protected float getRenderScale() { return 1f; }

    /** Sized projectiles can center their art vertically without changing their collision position. */
    protected float getRenderOffsetY(float frameHeight) { return 0; }

    public void render(Batch batch) {
        boolean flip = DirectionType.LEFT.equals(lookingAt);
        currentFrame.flip(flip, false);
        batch.begin();
        batch.setColor(getColor());
        float width = currentFrame.getRegionWidth() * getRenderScale();
        float height = currentFrame.getRegionHeight() * getRenderScale();
        float drawX = position.x - (width - dimension.x) / 2;
        float drawY = position.y + getRenderOffsetY(height);
        if (renderRotation == 0) {
            batch.draw(currentFrame, drawX, drawY, width, height);
        } else {
            batch.draw(currentFrame, drawX, drawY, width / 2, height / 2,
                    width, height, 1, 1, renderRotation);
        }
        batch.setColor(1, 1, 1, 1);
        batch.end();
        currentFrame.flip(flip, false);
        if (GameWrapper.debug) {
            drawBoxes();
        }
    }

    protected void drawBoxes() {
        GameWrapper.debugRenderer.begin(ShapeRenderer.ShapeType.Line);
        GameWrapper.debugRenderer.setColor(Color.BLUE);
        GameWrapper.debugRenderer.rect(box.x, box.y, box.width, box.height);
        GameWrapper.debugRenderer.end();
    }

    protected Color getColor() {
        return Color.WHITE;
    }

    public void setPool(Pool pool) {
        this.pool = pool;
    }

    @Override
    public void reset() {

    }

    public DirectionType getLookingAt() {
        return lookingAt;
    }

    public void setLookingAt(DirectionType lookingAt) {
        this.lookingAt = lookingAt;
    }

    public GameplayContext getParent() {
        return parent;
    }

    public TextureAtlas getTextureAtlas() {
        return getParent().getTextureAtlas();
    }

    public EntityType getType() {
        return type;
    }

    public long getId() { return id; }

    @Override public CollisionLayer getCollisionLayer() { return collisionLayer; }
    public void setCollisionLayer(CollisionLayer collisionLayer) {
        this.collisionLayer = collisionLayer == null ? CollisionLayer.NONE : collisionLayer;
    }
    @Override public Rectangle getCollisionBounds() { return box; }
    @Override public Vector2 getCollisionVelocity() { return velocity; }
    @Override public float getCollisionRotation() { return renderRotation; }
    @Override public void setCollisionRotation(float degrees) { setRenderRotation(degrees); }
    public boolean isInPortalTransit() {
        return parent.getPortalService() != null && parent.getPortalService().isInTransit(this);
    }
    @Override public boolean isCollisionActive() { return isEnabled() && !dead && !isInPortalTransit(); }
    @Override public void moveByCollision(float x, float y) {
        setPosition(position.x + x, position.y + y);
    }

    public void setPosition(float x, float y) {
        position.set(x, y);
        updateBoxes();
    }

    public void die() {
        dead = true;
    }

    @Override public BodyMotion getMotion() { return parent.getPortalService() == null ? null : motion; }

    public void setMovementX(float speed) {
        if (getMotion() == null) velocity.x = speed;
        else motion.setMovementX(velocity, speed);
    }

    public void setMovementY(float speed) {
        if (getMotion() == null) velocity.y = speed;
        else motion.setMovementY(velocity, speed);
    }

    /** Each behavior keeps its own damping; the common inertia component is never included. */
    public void dampOwnVelocity() {
        if (getMotion() == null) { dampVelocity(); return; }
        motion.finishStep(velocity);
        motion.removeInertia(velocity);
        dampVelocity();
        motion.restoreInertia(velocity);
    }

    public abstract void dampVelocity();

    public void eaten(Avatar avatar) {
        enabled = false;
        awardLegacyScore();
        staffBeforeEaten(avatar);
        setCurrentState(MealStateFactory.explode(this, false));
    }

    protected void awardLegacyScore() {
        if (parent instanceof GameWrapper) {
            parent.getGameStatus().addScore(getEatenScore(), position.x + dimension.x / 2,
                    position.y + dimension.y - Constant.SCREEN_GAME_Y_OFFSET);
        }
    }

    protected void staffBeforeEaten(Avatar avatar) {
        // do something before exploding
    }

    protected int getEatenScore() {
        return 0;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void notifyWall() {
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public float getMaxNegativeVelocity() {
        return parent.getPortalService() == null ? Constant.MAX_NEGATIVE_VELOCITY : -ROOM_TERMINAL_FALL_SPEED;
    }

    public float getMaxPositiveVelocity() {
        return -2 * Constant.MAX_NEGATIVE_VELOCITY;
    }
}
