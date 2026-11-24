package com.comp2042;

import java.awt.Point;
import java.util.EnumMap;
import java.util.Random;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PowerUpSpawnTest {
    @Test
    void allHundredRollsMatchTheirConfiguredPercentages() {
        Game game = new Game(20, 20, true, 'N');
        Obstacle obstacles = new Obstacle(20, 20);
        obstacles.getObstacles().add(new Point(0, 0));
        EnumMap<PowerUpType, Integer> counts = new EnumMap<>(PowerUpType.class);
        int misses = 0;
        for (int roll = 0; roll < 100; roll++) {
            PowerUpType type = PowerUpPickup.rollType(game, obstacles, new FixedRoll(roll));
            if (type == null) {
                misses++;
            } else {
                counts.merge(type, 1, Integer::sum);
            }
        }
        for (PowerUpType type : PowerUpType.values()) {
            assertEquals(type.getSpawnPercent(), counts.getOrDefault(type, 0).intValue(), type.name());
        }
        assertEquals(60, misses);
        assertEquals(12, counts.get(PowerUpType.SCORE_1_1).intValue());
        assertEquals(10, counts.get(PowerUpType.WRAP).intValue());
        assertEquals(6, counts.get(PowerUpType.SCORE_1_5).intValue());
        assertEquals(5, counts.get(PowerUpType.SLOW).intValue());
        assertEquals(4, counts.get(PowerUpType.SHIELD).intValue());
        assertEquals(2, counts.get(PowerUpType.SCORE_2).intValue());
        assertEquals(1, counts.get(PowerUpType.BREAK).intValue());
    }

    @Test
    void breakOnlyRollsWhileObstaclesExistAndIneligibleRollsBecomeMisses() {
        Game normal = new Game(20, 20, true, 'N');
        Game easy = new Game(20, 20, true, 'E');
        Game disabled = new Game(20, 20, false, 'N');
        Obstacle obstacles = new Obstacle(20, 20);

        assertNull(PowerUpPickup.rollType(normal, obstacles, new FixedRoll(39)));
        obstacles.getObstacles().add(new Point(0, 0));
        assertEquals(PowerUpType.BREAK,
                PowerUpPickup.rollType(normal, obstacles, new FixedRoll(39)));
        assertNull(PowerUpPickup.rollType(easy, obstacles, new FixedRoll(12)));
        for (int roll = 0; roll < 100; roll++) {
            assertNull(PowerUpPickup.rollType(disabled, obstacles, new FixedRoll(roll)));
        }
    }

    private static final class FixedRoll extends Random {
        private final int roll;

        private FixedRoll(int roll) {
            this.roll = roll;
        }

        @Override
        public int nextInt(int bound) {
            return bound == 100 ? roll : 0;
        }
    }
}

