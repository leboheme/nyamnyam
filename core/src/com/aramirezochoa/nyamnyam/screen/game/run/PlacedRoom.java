package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.FireSpawn;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.badlogic.gdx.utils.IntMap;
import com.badlogic.gdx.utils.IntSet;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** One authored room placed on the floor, with its persistent state and links. */
public final class PlacedRoom {
    private final RoomInstance room;
    private final String templatePath;
    private final int moduleX, moduleY;
    private final Map<String, RoomLink> links = new LinkedHashMap<String, RoomLink>();
    private RoomState state;
    private final IntSet evaluatedEnemyRewards = new IntSet();
    private final IntSet destroyedBlocks = new IntSet();
    private final IntMap<FireSpawn.State> fireStates = new IntMap<>();

    boolean isBlockDestroyed(int id) { return destroyedBlocks.contains(id); }
    void markBlockDestroyed(int id) { destroyedBlocks.add(id); }

    FireSpawn.State fireState(FireSpawn fire) { return fireStates.get(fire.id(), fire.initialState()); }
    void setFireState(int id, FireSpawn.State state) { fireStates.put(id, state); }

    /** Record evaluation, including no-drop outcomes; never reroll an authored spawn on re-entry. */
    boolean claimEnemyReward(int layoutSpawnIndex) {
        return layoutSpawnIndex < 0 || evaluatedEnemyRewards.add(layoutSpawnIndex);
    }

    PlacedRoom(String templatePath, RoomInstance room, int moduleX, int moduleY) {
        this.templatePath = templatePath;
        this.room = room;
        this.moduleX = moduleX;
        this.moduleY = moduleY;
    }

    public String getTemplatePath() { return templatePath; }
    public RoomInstance getRoom() { return room; }
    public int getModuleX() { return moduleX; }
    public int getModuleY() { return moduleY; }

    public boolean occupies(int x, int y) {
        return x == moduleX && y >= moduleY && y < moduleY + room.getFootprint().size;
    }
    public Map<String, RoomLink> getLinks() { return Collections.unmodifiableMap(links); }
    public RoomLink getLink(String slot) { return links.get(slot); }
    RoomState getState() { return state; }
    void setState(RoomState state) { this.state = state; }
    void link(String slot, RoomLink destination) { links.put(slot, destination); }
}
