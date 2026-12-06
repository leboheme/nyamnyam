package com.aramirezochoa.nyamnyam.screen.game.run;

import com.badlogic.gdx.utils.Array;

/** Mutable state shared across rooms during one game run. */
public class RunState {

    private final Array<FloorState> floors = new Array<FloorState>();
    private int currentFloorIndex;
    private final ToothHealth toothHealth = new ToothHealth();
    private int wear = PrototypeBalance.NYAM_BASE_WEAR;

    public ToothHealth getToothHealth() { return toothHealth; }

    public int getWear() { return wear; }

    public void setWear(int wear) {
        if (wear <= 0) throw new IllegalArgumentException("Wear must be positive");
        this.wear = wear;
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
