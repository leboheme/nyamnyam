package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.TileType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;

/** Read-only local terrain queries, independent of an enemy's decisions. */
public final class EnemyPerception {
    private EnemyPerception() { }

    /** Tests support below the leading foot after the requested horizontal step. */
    public static boolean hasGroundAhead(Enemy enemy, float step) {
        CollisionWorld world = enemy.getParent().getCollisionWorld();
        float inset = GameWrapperAssistant.FLOOR_SUPPORT_INSET;
        float x = enemy.position.x + step + (enemy.getLookingAt() == DirectionType.RIGHT
                ? enemy.dimension.x - inset : inset);
        float y = enemy.position.y;
        // The enclosure (including exclusion tops) is also supporting geometry.
        if (!world.containsBounds(x, y - 0.02f, 0.01f, 0.01f)) return true;
        int tile = world.getTileSize();
        int tx = (int) Math.floor(x / tile);
        int ty = (int) Math.floor((y - 0.02f) / tile);
        if (!world.hasTile(tx, ty) || Math.abs((ty + 1) * tile - y) > 0.05f) return false;
        TileType type = world.getTileType(tx, ty);
        return type == TileType.TOP || type == TileType.TOP_LEFT
                || type == TileType.TOP_RIGHT || type == TileType.TOP_BOTH;
    }
}
