package com.example.batallanaval.model;

/**
 * Behavioral pattern (Strategy): how the machine chooses its next shot.
 */
public interface ShootingStrategy {

    /**
     * @param target board that will be shot
     * @return {row, col} of the chosen cell
     */
    int[] nextShot(Board target);
}
