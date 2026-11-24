package com.comp2042;

import java.awt.Point;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class GameModeTest {
    @ParameterizedTest
    @CsvSource({"E,6.8,true,false,false", "N,6.8,false,false,false", "H,10.4,false,false,false"})
    void classicDifficultySelectsItsChallenges(char difficulty, double speed, boolean wrapping,
                                               boolean obstacles, boolean meteors) {
        Game game = new Game(20, 20, true, difficulty, GameMode.CLASSIC);

        assertEquals(GameMode.CLASSIC, game.getMode());
        assertEquals(speed, game.getSpeed());
        assertEquals(wrapping, game.isNoBorder());
        assertEquals(obstacles, game.areObstaclesEnabled());
        assertEquals(meteors, game.getMeteors().isEnabled());
    }

    @Test
    void unlimitedUnlocksObstaclesAndMeteorsAtScoreThresholds() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        assertEquals(GameMode.UNLIMITED, game.getMode());
        assertEquals(1, game.getStage());
        assertEquals(50, game.getNextStageScore());
        assertEquals(8.5, game.getSpeed());
        assertFalse(game.areObstaclesEnabled());
        assertFalse(game.getMeteors().isEnabled());

        game.addPoints(49);
        assertEquals(1, game.getStage());
        game.addPoints(1);

        assertEquals(2, game.getStage());
        assertEquals(100, game.getNextStageScore());
        assertEquals(9.25, game.getSpeed());
        assertTrue(game.areObstaclesEnabled());
        assertFalse(game.getMeteors().isEnabled());

        game.addPoints(50);

        assertEquals(3, game.getStage());
        assertEquals(150, game.getNextStageScore());
        assertEquals(10, game.getSpeed());
        assertTrue(game.getMeteors().isEnabled());
        assertEquals(6, game.getMeteors().getRemainingSeconds());

        game.addPoints(100);
        assertEquals(5, game.getStage());
        assertEquals(11.5, game.getSpeed());
        assertEquals(5, game.getMeteors().getRemainingSeconds());
    }

    @Test
    void scoringWithinTheSameStageDoesNotRestartTheMeteorCountdown() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        game.addPoints(100);
        game.getMeteors().advance(1, new Obstacle(20, 20));
        assertEquals(5, game.getMeteors().getRemainingSeconds());

        game.addPoints(5);

        assertEquals(3, game.getStage());
        assertEquals(5, game.getMeteors().getRemainingSeconds());
    }
    @Test
    void unlimitedCapsSpeedAndMeteorFrequencyAtHighStages() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);

        game.addPoints(2450);

        assertEquals(50, game.getStage());
        assertEquals(20, game.getSpeed());
        assertEquals(2, game.getMeteors().getRemainingSeconds());
    }

    @Test
    void unlimitedUsesAwardedMultiplierPointsForStageProgression() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        game.addPoints(45);
        game.getPowerUps().activate(PowerUpType.SCORE_1_1);

        game.addPoints(5);

        assertEquals(50.5, game.getScorePoints());
        assertEquals(2, game.getStage());
        assertEquals(100, game.getNextStageScore());
    }

    @Test
    void unlimitedKeepsPlayingWhenTheClassicPickupTargetIsReached() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        for (int pickup = 0; pickup < 398; pickup++) {
            game.incScore();
        }

        assertFalse(game.gameWon());
        assertEquals(40, game.getMaxSnakeLength());
    }

    @Test
    void unlimitedResetRestoresStageOneAndClearsEffects() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        game.addPoints(150);
        game.getPowerUps().activate(PowerUpType.SHIELD);
        game.getPowerUps().activate(PowerUpType.WRAP);
        game.getMeteors().advance(game.getMeteors().getRemainingSeconds(), new Obstacle(20, 20));
        assertEquals(MeteorChallenge.Phase.WARNING, game.getMeteors().getPhase());

        game.resetScore();

        assertEquals(0, game.getScorePoints());
        assertEquals(1, game.getStage());
        assertEquals(50, game.getNextStageScore());
        assertEquals(8.5, game.getSpeed());
        assertFalse(game.areObstaclesEnabled());
        assertFalse(game.getMeteors().isEnabled());
        assertNull(game.getMeteors().getTarget());
        assertFalse(game.getPowerUps().hasShield());
        assertFalse(game.getPowerUps().hasWrap());
    }

    @Test
    void snakeKeepsCollectingAtItsLengthCap() {
        Snake snake = new Snake(1000, 4, false, new Obstacle(1000, 4));

        for (int pickup = 0; pickup < 100; pickup++) {
            snake.move('L');
            assertTrue(snake.ateCoin(snake.getHead(), 40));
            assertFalse(snake.getDead());
            assertTrue(snake.getBody().size() + 1 <= 40);
        }

        assertEquals(40, snake.getBody().size() + 1);
        assertEquals(new Point(400, 2), snake.getHead());
    }
}
