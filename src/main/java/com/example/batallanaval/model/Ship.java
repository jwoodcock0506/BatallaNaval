package com.example.batallanaval.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * A ship of the fleet. Its position is set by {@link Board#place}.
 * <p>
 * Creational pattern (Factory Method): ships are created with
 * {@link #create(String)} and {@link #createFleet()} instead of calling the constructor.
 */
public class Ship implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    private final int size;
    private int row;
    private int col;
    private boolean horizontal;

    private Ship(String name, int size) {
        this.name = name;
        this.size = size;
    }

    /**
     * Factory method.
     *
     * @param type "carrier", "submarine", "destroyer" or "frigate"
     * @return a new ship of that type
     * @throws IllegalArgumentException (unchecked) if the type is unknown
     */
    public static Ship create(String type) {
        switch (type) {
            case "carrier":
                return new Ship("Aircraft carrier", 4);
            case "submarine":
                return new Ship("Submarine", 3);
            case "destroyer":
                return new Ship("Destroyer", 2);
            case "frigate":
                return new Ship("Frigate", 1);
            default:
                throw new IllegalArgumentException("Unknown ship type: " + type);
        }
    }

    /**
     * @return a full fleet: 1 carrier, 2 submarines, 3 destroyers and 4 frigates
     */
    public static List<Ship> createFleet() {
        List<Ship> fleet = new ArrayList<>();
        fleet.add(create("carrier"));
        for (int i = 0; i < 2; i++) {
            fleet.add(create("submarine"));
        }
        for (int i = 0; i < 3; i++) {
            fleet.add(create("destroyer"));
        }
        for (int i = 0; i < 4; i++) {
            fleet.add(create("frigate"));
        }
        return fleet;
    }

    public String getName() {
        return name;
    }

    public int getSize() {
        return size;
    }

    public boolean isHorizontal() {
        return horizontal;
    }

    /** Sets the position (only the board does this, after validating it). */
    void setPosition(int row, int col, boolean horizontal) {
        this.row = row;
        this.col = col;
        this.horizontal = horizontal;
    }

    /** @return board row of the i-th cell of the ship (0 = first cell) */
    public int rowAt(int i) {
        return horizontal ? row : row + i;
    }

    /** @return board column of the i-th cell of the ship (0 = first cell) */
    public int colAt(int i) {
        return horizontal ? col + i : col;
    }

    /** @return true if one of the cells of the ship is (r, c) */
    public boolean occupies(int r, int c) {
        for (int i = 0; i < size; i++) {
            if (rowAt(i) == r && colAt(i) == c) {
                return true;
            }
        }
        return false;
    }
}
