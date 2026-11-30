package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.badlogic.gdx.utils.IntSet;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Local geometry, combat residents, rewards and exits of one area in a placed room. */
public final class PlacedArea {
    private final RoomInstance room;
    private final String piecePath;
    private final float offsetY;
    private final Map<String, RoomLink> links = new LinkedHashMap<String, RoomLink>();
    private RoomState state;
    private final IntSet evaluatedEnemyRewards = new IntSet();

    /** Record evaluation, including no-drop outcomes; never reroll an authored spawn on re-entry. */
    boolean claimEnemyReward(int layoutSpawnIndex) {
        return layoutSpawnIndex < 0 || evaluatedEnemyRewards.add(layoutSpawnIndex);
    }

    PlacedArea(String piecePath, RoomInstance room, float offsetY) {
        this.piecePath = piecePath;
        this.room = room;
        this.offsetY = offsetY;
    }
    public String getPiecePath() { return piecePath; }
    public RoomInstance getRoom() { return room; }
    public float getOffsetY() { return offsetY; }
    public Map<String, RoomLink> getLinks() { return Collections.unmodifiableMap(links); }
    public RoomLink getLink(String slot) { return links.get(slot); }
    RoomState getState() { return state; }
    void setState(RoomState state) { this.state = state; }
    void link(String slot, RoomLink destination) { links.put(slot, destination); }
}
