package com.example.batallanaval.model;

/**
 * Custom checked exception: the position of a ship is not valid
 * (outside the board or overlapping another ship).
 */
public class InvalidPlacementException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * @param message explanation shown to the player
     */
    public InvalidPlacementException(String message) {
        super(message);
    }
}
