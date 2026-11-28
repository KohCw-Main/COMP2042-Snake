package com.comp2042;

import java.awt.Point;
import java.util.EnumMap;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PowerUpSpawnTest {
    @Test
    void allHundredRollsMatchClassicAndActiveSpringPercentages() {
        assertPercentages(GameMode.CLASSIC, new int[]{18, 15, 10, 9, 8, 5, 3}, 32);
        assertPercentages(GameMode.UNLIMITED, new int[]{24, 20, 12, 10, 8, 4, 0}, 22);
    }

    @Test
    void autumnOnlySpawnsSlowTimeAtItsExistingTenPercentRate() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        game.beginNextPhase();
        game.beginNextPhase();
        Obstacle obstacles = new Obstacle(20, 20);
        obstacles.getObstacles().add(new Point(0, 0));
        int slowDrops = 0;
        for (int roll = 0; roll < 100; roll++) {
            PowerUpType type = PowerUpPickup.rollType(game, obstacles, new FixedRoll(roll));
            if (type != null) {
                assertEquals(PowerUpType.SLOW, type);
                slowDrops++;
            }
        }
        assertEquals(10, slowDrops);
    }

    private void assertPercentages(GameMode mode, int[] expected, int expectedMisses) {
        Game game = new Game(20, 20, true, 'N', mode);
        if (mode == GameMode.UNLIMITED) {
            game.getSpring().collectCoin();
        }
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
    void springDoesNotSpawnPowerUpsBeforeActivationOrAfterItsDeadlineOrGoal() {
        Obstacle obstacles = new Obstacle(20, 20);
        Game inactive = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        Game expired = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        expired.getSpring().collectCoin();
        expired.getSpring().advance(10, 0);
        Game completed = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        for (int coin = 0; coin < 30; coin++) {
            completed.getSpring().collectCoin();
        }

        for (Game game : new Game[]{inactive, expired, completed}) {
            for (int roll = 0; roll < 100; roll++) {
                assertNull(PowerUpPickup.rollType(game, obstacles, new FixedRoll(roll)));
            }
        }
    }

    @Test
    void breakRequiresClassicObstaclesAndNeverAppearsInSpring() {
        Obstacle obstacles = new Obstacle(20, 20);
        Game classic = new Game(20, 20, true, 'N', GameMode.CLASSIC);
        assertNull(PowerUpPickup.rollType(classic, obstacles, new FixedRoll(65)));
        obstacles.getObstacles().add(new Point(0, 0));
        assertEquals(PowerUpType.BREAK,
                PowerUpPickup.rollType(classic, obstacles, new FixedRoll(65)));

        Game spring = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        spring.getSpring().collectCoin();
        for (int roll = 0; roll < 100; roll++) {
            assertNotEquals(PowerUpType.BREAK,
                    PowerUpPickup.rollType(spring, obstacles, new FixedRoll(roll)));
        }
    }

    @Test
    void easySkipsWrapAndThePowerUpToggleDisablesBothModes() {
        Obstacle obstacles = new Obstacle(20, 20);
        Game easy = new Game(20, 20, true, 'E');
        assertNull(PowerUpPickup.rollType(easy, obstacles, new FixedRoll(18)));

        for (GameMode mode : GameMode.values()) {
            Game disabled = new Game(20, 20, false, 'N', mode);
            if (mode == GameMode.UNLIMITED) {
                disabled.getSpring().collectCoin();
            }
            for (int roll = 0; roll < 100; roll++) {
                assertNull(PowerUpPickup.rollType(disabled, obstacles, new FixedRoll(roll)));
            }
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
