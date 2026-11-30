package com.aramirezochoa.nyamnyam.screen.game.run;

/** References authored area pieces, bottom first; geometry remains in their compiled JSON files. */
public class RoomCompositionConfig {
    public Area[] areas;

    public static class Area {
        public String piece;
        /** Optional authored layout name; omitted means the first layout, as in the existing loader. */
        public String layout;
    }
}
