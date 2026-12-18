package com.example.batallanaval.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Random;

/**
 * A 10x10 board: the list of ships it holds and the cells already shot.
 */
public class Board implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Board width and height. */
    public static final int SIZE = 10;

    /** Result of a shot. */
    public enum Result { WATER, HIT, SUNK }

    private final List<Ship> ships = new ArrayList<>();
    private final boolean[][] shots = new boolean[SIZE][SIZE];

    /**
     * Places a ship if it is inside the board and does not overlap another one.
     *
     * @throws InvalidPlacementException (checked, custom) if the position is not valid
     */
    public void place(Ship ship, int row, int col, boolean horizontal) throws InvalidPlacementException {
        for (int i = 0; i < ship.getSize(); i++) {
            int r = horizontal ? row : row + i;
            int c = horizontal ? col + i : col;
            if (r < 0 || r >= SIZE || c < 0 || c >= SIZE) {
                throw new InvalidPlacementException("The ship goes outside the board.");
            }
            if (shipAt(r, c) != null) {
                throw new InvalidPlacementException("Ships cannot overlap.");
            }
        }
        ship.setPosition(row, col, horizontal);
        ships.add(ship);
    }

    /**
     * Places a whole fleet in random valid positions (used by the machine).
     * A queue keeps the ships that are still waiting for a position.
     */
    public void placeRandomly(List<Ship> fleet) {
        Random random = new Random();
        Queue<Ship> queue = new LinkedList<>(fleet);
        while (!queue.isEmpty()) {
            try {
                place(queue.peek(), random.nextInt(SIZE), random.nextInt(SIZE), random.nextBoolean());
                queue.poll();
            } catch (InvalidPlacementException e) {
                // Invalid random position: try again with a new one.
            }
        }
    }

    /** @return the ship in (r, c) or null if there is only water */
    public Ship shipAt(int r, int c) {
        for (Ship ship : ships) {
            if (ship.occupies(r, c)) {
                return ship;
            }
        }
        return null;
    }

    public boolean isShot(int r, int c) {
        return shots[r][c];
    }

    /** @return true if every cell of the ship was hit */
    public boolean isSunk(Ship ship) {
        for (int i = 0; i < ship.getSize(); i++) {
            if (!shots[ship.rowAt(i)][ship.colAt(i)]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Shoots a cell.
     *
     * @throws IllegalArgumentException (unchecked) if the cell is invalid or was already shot
     */
    public Result shoot(int r, int c) {
        if (r < 0 || r >= SIZE || c < 0 || c >= SIZE) {
            throw new IllegalArgumentException("That cell is outside the board.");
        }
        if (shots[r][c]) {
            throw new IllegalArgumentException("You already shot there.");
        }
        shots[r][c] = true;
        Ship ship = shipAt(r, c);
        if (ship == null) {
            return Result.WATER;
        }
        return isSunk(ship) ? Result.SUNK : Result.HIT;
    }

    public int sunkCount() {
        int count = 0;
        for (Ship ship : ships) {
            if (isSunk(ship)) {
                count++;
            }
        }
        return count;
    }

    public boolean allSunk() {
        return !ships.isEmpty() && sunkCount() == ships.size();
    }
}
