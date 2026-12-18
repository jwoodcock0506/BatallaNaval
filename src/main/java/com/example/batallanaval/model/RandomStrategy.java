package com.example.batallanaval.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Machine strategy: random cell among the cells not shot yet.
 */
public class RandomStrategy implements ShootingStrategy {

    private final Random random = new Random();

    @Override
    public int[] nextShot(Board target) {
        List<int[]> free = new ArrayList<>();
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                if (!target.isShot(r, c)) {
                    free.add(new int[]{r, c});
                }
            }
        }
        return free.get(random.nextInt(free.size()));
    }
}
