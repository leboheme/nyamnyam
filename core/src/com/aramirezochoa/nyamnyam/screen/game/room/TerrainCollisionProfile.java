package com.aramirezochoa.nyamnyam.screen.game.room;

/** Selects how an actor interprets authored terrain while retaining room containment. */
public enum TerrainCollisionProfile {
    FACES,
    FULL_CELL,
    SOLID_ONLY,
    ROOM_BOUNDS;

    public CollisionWorld view(CollisionWorld terrain) {
        return this == FACES ? terrain : new ProfiledWorld(terrain, this);
    }

    private record ProfiledWorld(CollisionWorld terrain, TerrainCollisionProfile profile) implements CollisionWorld {
        @Override public float getTileSize() { return terrain.getTileSize(); }
        @Override public float getWidth() { return terrain.getWidth(); }
        @Override public float getHeight() { return terrain.getHeight(); }
        @Override public boolean isEnclosed() { return terrain.isEnclosed(); }
        @Override public long getCollisionRevision() { return terrain.getCollisionRevision(); }
        @Override public boolean hasTile(int x, int y) { return getTileType(x, y) != TileType.NO_BLOCK; }
        @Override public TileType getTileType(int x, int y) {
            TileType authored = terrain.getTileType(x, y);
            return switch (profile) {
                case FACES -> authored;
                case FULL_CELL -> authored == TileType.NO_BLOCK || authored.isSoft() ? TileType.NO_BLOCK : TileType.SOLID;
                case SOLID_ONLY -> authored == TileType.SOLID ? authored : TileType.NO_BLOCK;
                case ROOM_BOUNDS -> TileType.NO_BLOCK;
            };
        }
        @Override public boolean blocksSight(int x, int y) { return terrain.blocksSight(x, y); }
        @Override public boolean containsBounds(float x, float y, float width, float height) {
            return terrain.containsBounds(x, y, width, height);
        }
    }
}
