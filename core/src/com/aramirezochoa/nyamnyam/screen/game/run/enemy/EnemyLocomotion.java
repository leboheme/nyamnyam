package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;

/** Physical actions; choosing when to use them belongs to the behavior. */
public final class EnemyLocomotion {
    private EnemyLocomotion() { }

    public static boolean jump(Enemy enemy) {
        if (!enemy.grounded || enemy.isInPortalTransit()) return false;
        enemy.setMovementY(enemy.getJumpVelocity());
        enemy.grounded = false;
        return true;
    }
}
