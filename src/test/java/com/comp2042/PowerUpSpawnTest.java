package com.comp2042;

import java.awt.Point;
import java.util.EnumMap;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PowerUpSpawnTest {
    @Test
    void allHundredRollsMatchClassicAndUnlimitedPercentages() {
        assertPercentages(GameMode.CLASSIC, new int[]{18, 15, 10, 9, 8, 5, 3}, 32);
        assertPercentages(GameMode.UNLIMITED, new int[]{12, 10, 6, 5, 4, 2, 1}, 60);
    }

    private void assertPercentages(GameMode mode, int[] expected, int expectedMisses) {
        Game game = new Game(20, 20, true, 'N', mode);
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
        PowerUpType[] types = PowerUpType.values();
        for (int index = 0; index < types.length; index++) {
            PowerUpType type = types[index];
            assertEquals(expected[index], counts.getOrDefault(type, 0).intValue(), type.name());
            assertEquals(expected[index], type.getSpawnPercent(mode), type.name());
        }
        assertEquals(expectedMisses, misses);
    }

    @Test
    void breakOnlyRollsWhileObstaclesExistAndIneligibleRollsBecomeMisses() {
        Obstacle obstacles = new Obstacle(20, 20);
        for (GameMode mode : GameMode.values()) {
            Game game = new Game(20, 20, true, 'N', mode);
            int breakRoll = mode == GameMode.CLASSIC ? 65 : 39;
            assertNull(PowerUpPickup.rollType(game, obstacles, new FixedRoll(breakRoll)));
            obstacles.getObstacles().add(new Point(0, 0));
            assertEquals(PowerUpType.BREAK,
                    PowerUpPickup.rollType(game, obstacles, new FixedRoll(breakRoll)));
            obstacles.reset();
        }
        Game easy = new Game(20, 20, true, 'E');
        assertNull(PowerUpPickup.rollType(easy, obstacles, new FixedRoll(18)));
        Game disabled = new Game(20, 20, false, 'N');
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
