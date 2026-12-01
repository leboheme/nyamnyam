package com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityType;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayContext;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.ProjectileType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.Projectile;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_WIDTH;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_SHOT_FORWARD_FRACTION;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BASE_ATTACK_RANGE_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_ATTACK_RANGE_BONUS_TILES;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.avatar.main.MainAvatarStateFactory;

/**
 * Created by leboheme on 10/03/15.
 */
public class NyamAvatar extends MainAvatar {

    @Override
    public void init(EntityType type, float x, float y, DirectionType lookingAt, GameplayContext context) {
        super.init(type, x, y, lookingAt, context);
        if (context.getCombatService() != null) {
            dimension.x = NYAM_LOGICAL_WIDTH;
            dimension.y = NYAM_LOGICAL_HEIGHT;
            initBoxes();
            updateBoxes();
        }
    }

    @Override
    protected boolean isLoopAnimation() {
        return currentState.getCode().equals("WALK") || currentState.getCode().equals("STAND");
    }

    @Override
    public void left() {
        if (canPerformAction()) {
            setMovementX(-(Constant.AVATAR_WALK_VELOCITY * (getParent().getGameStatus().isMovementBoost() ? Constant.MAIN_AVATAR_BOOST_MOVEMENT : 1f)));
            lookingAt = DirectionType.LEFT;
        }
    }

    @Override
    public void right() {
        if (canPerformAction()) {
            setMovementX((Constant.AVATAR_WALK_VELOCITY * (getParent().getGameStatus().isMovementBoost() ? Constant.MAIN_AVATAR_BOOST_MOVEMENT : 1f)));
            lookingAt = DirectionType.RIGHT;
        }
    }

    @Override
    public void fire() {
        if (canPerformAction() && fireEnabled) {
            setCurrentState(MainAvatarStateFactory.fire(this));
        }
    }

    @Override
    protected void createNormalFire() {
        getParent().getMediaManager().playSound(MediaManager.SOUND_SHOT);
        Projectile shot = EntityFactory.projectile(ProjectileType.BEAM, this, getLookingAt(), true, true);
        if (getParent().getCombatService() != null) {
            float fraction = lookingAt == DirectionType.RIGHT
                    ? NYAM_SHOT_FORWARD_FRACTION : 1 - NYAM_SHOT_FORWARD_FRACTION;
            shot.placeBeamOrigin(position.x + dimension.x * fraction - shot.dimension.x / 2f,
                    position.y + (dimension.y - shot.dimension.y) / 2f);
        }
        getParent().addProjectile(shot);
    }

    @Override
    public float getFireDistance() {
        if (getParent().getCombatService() != null) {
            return (BASE_ATTACK_RANGE_TILES + NYAM_ATTACK_RANGE_BONUS_TILES) * Constant.TILE_SIZE;
        }
        return super.getFireDistance();
    }

    @Override
    public boolean isAirSkilled() {
        return true;
    }
}
