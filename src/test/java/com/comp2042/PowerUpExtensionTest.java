package com.comp2042;

import java.awt.Point;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PowerUpExtensionTest {
    @Test
    void slowAndBreakHaveIndependentDurationsAndCanBeRefreshed() {
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.SLOW);
        effects.activate(PowerUpType.BREAK);
        assertEquals(0.5, effects.getSpeedFactor());
        effects.advance(4);
        assertEquals(11, effects.getSlowSeconds(), 1e-9);
        assertEquals(1, effects.getBreakSeconds(), 1e-9);

        effects.activate(PowerUpType.BREAK);
        assertEquals(5, effects.getBreakSeconds(), 1e-9);
        effects.advance(5);
        assertFalse(effects.hasBreak());
        assertEquals(6, effects.getSlowSeconds(), 1e-9);
        effects.activate(PowerUpType.SLOW);
        assertEquals(15, effects.getSlowSeconds(), 1e-9);
        effects.advance(15);
        assertEquals(1, effects.getSpeedFactor());
        assertEquals(0, effects.getSlowSeconds());
    }

    @Test
    void equalAndStrongerMultipliersRefreshTheTimerAndWeakerMultipliersAreIgnored() {
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.SCORE_1_1);
        assertEquals(1.1, effects.getScoreMultiplier());
        effects.advance(20);
        assertEquals(10, effects.getScoreSeconds(), 1e-9);

        effects.activate(PowerUpType.SCORE_2);
        assertEquals(2, effects.getScoreMultiplier());
        assertEquals(30, effects.getScoreSeconds(), 1e-9);

        effects.advance(29);
        effects.activate(PowerUpType.SCORE_2);
        assertEquals(2, effects.getScoreMultiplier());
        assertEquals(30, effects.getScoreSeconds(), 1e-9);

        effects.advance(29);
        effects.activate(PowerUpType.SCORE_1_5);
        assertEquals(2, effects.getScoreMultiplier());
        assertEquals(1, effects.getScoreSeconds(), 1e-9);
        effects.advance(1);
        assertEquals(1, effects.getScoreMultiplier());
        assertEquals(0, effects.getScoreSeconds());

        effects.activate(PowerUpType.SCORE_1_5);
        assertEquals(1.5, effects.getScoreMultiplier());
        assertEquals(30, effects.getScoreSeconds(), 1e-9);

        effects.advance(10);
        effects.activate(PowerUpType.SCORE_1_1);
        assertEquals(1.5, effects.getScoreMultiplier());
        assertEquals(20, effects.getScoreSeconds(), 1e-9);
    }

    @Test
    void scoreKeepsFractionalPointsAndReturnsToNormalAfterExpiry() {
        Game game = new Game(20, 20, true, 'N');
        game.getPowerUps().activate(PowerUpType.SCORE_1_1);
        game.addPoints(5);
        assertEquals(5.5, game.getScorePoints());
        assertEquals("5.5", game.getScoreText());

        game.getPowerUps().activate(PowerUpType.SCORE_1_5);
        game.addPoints(5);
        assertEquals(13, game.getScorePoints());
        assertEquals("13", game.getScoreText());
        game.getPowerUps().activate(PowerUpType.SCORE_2);
        game.addPoints(5);
        assertEquals(23, game.getScorePoints());
        game.getPowerUps().advance(30);
        game.addPoints(5);
        assertEquals(28, game.getScorePoints());

        game.resetScore();
        assertEquals(0, game.getScorePoints());
        assertEquals("0", game.getScoreText());
    }

    @Test
    void resetClearsEveryTimedEffect() {
        PowerUpState effects = new PowerUpState();
        for (PowerUpType type : PowerUpType.values()) {
            effects.activate(type);
        }
        effects.reset();
        assertFalse(effects.hasShield());
        assertFalse(effects.hasWrap());
        assertFalse(effects.hasBreak());
        assertEquals(0, effects.getSlowSeconds());
        assertEquals(0, effects.getBreakSeconds());
        assertEquals(0, effects.getScoreSeconds());
        assertEquals(1, effects.getSpeedFactor());
        assertEquals(1, effects.getScoreMultiplier());
    }

    @Test
    void breakRemovesEveryTouchedBlockAndLeavesThemGoneAfterExpiry() {
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = new Snake(20, 20, false, obstacles);
        obstacles.getObstacles().add(new Point(9, 10));
        obstacles.getObstacles().add(new Point(8, 10));
        obstacles.getObstacles().add(new Point(7, 10));
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.BREAK);

        assertTrue(snake.tryMove('L', effects));
        snake.ateCoin(new Point(1, 1));
        assertTrue(snake.tryMove('L', effects));
        snake.ateCoin(new Point(1, 1));
        assertEquals(new Point(8, 10), snake.getHead());
        assertEquals(1, obstacles.getObstacles().size());
        assertTrue(effects.hasBreak());

        effects.advance(5);
        assertFalse(snake.tryMove('L', effects));
        assertTrue(snake.getDead());
        assertEquals(1, obstacles.getObstacles().size());
        assertFalse(obstacles.getObstacles().contains(new Point(9, 10)));
        assertFalse(obstacles.getObstacles().contains(new Point(8, 10)));
    }

    @Test
    void breakCanDestroyTheObstacleAtAWrappedDestination() {
        Obstacle obstacles = new Obstacle(5, 5);
        Snake snake = new Snake(5, 5, true, obstacles);
        for (int move = 0; move < 2; move++) {
            snake.move('L');
            snake.ateCoin(new Point(4, 4));
        }
        obstacles.getObstacles().add(new Point(4, 2));
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.BREAK);

        assertTrue(snake.tryMove('L', effects));
        assertEquals(new Point(4, 2), snake.getHead());
        assertFalse(snake.getDead());
        assertTrue(obstacles.getObstacles().isEmpty());
    }
}

