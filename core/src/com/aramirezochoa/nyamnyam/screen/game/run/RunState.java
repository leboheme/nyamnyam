package com.aramirezochoa.nyamnyam.screen.game.run;

import com.badlogic.gdx.utils.Array;

/** Mutable state shared across rooms during one game run. */
public class RunState {

    private final Array<FloorState> floors = new Array<FloorState>();
    private int currentFloorIndex;
    private final ToothHealth toothHealth = new ToothHealth();
    private final CharacterStats characterStats = CharacterStats.nyam();
    private int sodaCount = Math.max(0, Math.min(PrototypeBalance.STARTING_SODA_COUNT, PrototypeBalance.MAX_SODA_COUNT));



    public ToothHealth getToothHealth() { return toothHealth; }

    public CharacterStats getCharacterStats() { return characterStats; }

    public int getSodaCount() { return sodaCount; }

    public void setSodaCount(int count) {
        if (count < 0) throw new IllegalArgumentException("Negative soda count");
        sodaCount = Math.min(count, PrototypeBalance.MAX_SODA_COUNT);
    }

    public boolean collectSoda() {
        if (sodaCount >= PrototypeBalance.MAX_SODA_COUNT) return false;
        sodaCount++;
        return true;
    }

    public boolean spendSoda() {
        if (sodaCount == 0) return false;
        sodaCount--;
        return true;
    }

    public Array<FloorState> getFloors() {
        return floors;
    }

    public FloorState getCurrentFloor() {
        return floors.size == 0 || currentFloorIndex < 0 || currentFloorIndex >= floors.size
                ? null : floors.get(currentFloorIndex);
    }

    public void addFloor(FloorState floor) {
        if (floor == null) {
            throw new IllegalArgumentException("Floor is required");
        }
        floors.add(floor);
    }

    public void setCurrentFloorIndex(int currentFloorIndex) {
        if (currentFloorIndex < 0 || currentFloorIndex >= floors.size) {
            throw new IndexOutOfBoundsException("No floor at index " + currentFloorIndex);
        }
        this.currentFloorIndex = currentFloorIndex;
    }
}
