package com.aramirezochoa.nyamnyam.screen.game.run;

import com.badlogic.gdx.utils.Array;

/** Mutable state shared across rooms during one game run. */
public class RunState {

    private final Array<FloorState> floors = new Array<FloorState>();
    private int currentFloorIndex;
    private final ToothHealth toothHealth = new ToothHealth();
    private final CharacterStats characterStats = CharacterStats.nyam();

    private final ActiveCooldown activeCooldown = new ActiveCooldown();

    public ActiveCooldown getActiveCooldown() { return activeCooldown; }

    public ToothHealth getToothHealth() { return toothHealth; }

    public CharacterStats getCharacterStats() { return characterStats; }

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
