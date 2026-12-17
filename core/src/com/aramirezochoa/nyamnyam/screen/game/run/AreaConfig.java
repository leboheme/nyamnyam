package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomAppearance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConfig;
import java.util.HashMap;

/** Complete authored area data, used only while generating mutable room instances. */
public class AreaConfig {
    public String format;
    public int version;
    public HashMap<String, RoomConfig> rooms;
    public RoomAppearance theme;
    public String previewRoom;

    public AreaConfig() {
    }
}
