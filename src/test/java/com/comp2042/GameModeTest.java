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
    void springStartsInactiveAndPointsDoNotUnlockOldHazardsOrSpeedStages() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);

        assertEquals(GameMode.UNLIMITED, game.getMode());
        assertEquals(1, game.getStage());
        assertEquals(0, game.getSpring().getCoins());
        assertFalse(game.getSpring().isActive());
        assertEquals(8.5, game.getSpeed());
        assertEquals(4, game.getMaxSnakeLength());
        assertFalse(game.isNoBorder());

        for (int points : new int[]{50, 50, 2350}) {
            game.addPoints(points);
            assertEquals(1, game.getStage());
            assertEquals(0, game.getSpring().getCoins());
            assertFalse(game.getSpring().isActive());
            assertEquals(8.5, game.getSpeed());
            assertFalse(game.areObstaclesEnabled());
            assertFalse(game.getMeteors().isEnabled());
        }
    }

    @Test
    void multiplierChangesAwardedPointsButEachCoinAdvancesSpringOnlyOnce() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        game.getPowerUps().activate(PowerUpType.SCORE_2);

        game.addPoints(5);
        game.getSpring().collectCoin();

        assertEquals(10, game.getScorePoints());
        assertEquals(1, game.getSpring().getCoins());
        assertEquals(1, game.getStage());
        assertTrue(game.getSpring().isActive());
    }

    @Test
    void startingAnotherSpringKeepsTotalPointsButClearsProgressAndEffects() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        game.addPoints(150);
        for (int coin = 0; coin < 30; coin++) {
            game.getSpring().collectCoin();
        }
        game.getPowerUps().activate(PowerUpType.SHIELD);
        game.getPowerUps().activate(PowerUpType.WRAP);
        game.getPowerUps().activate(PowerUpType.SLOW);
        assertTrue(game.getSpring().isComplete());

        game.beginNextSpring();

        assertEquals(150, game.getScorePoints());
        assertEquals(2, game.getStage());
        assertEquals(0, game.getSpring().getCoins());
        assertFalse(game.getSpring().isActive());
        assertFalse(game.getSpring().isExpired());
        assertFalse(game.getPowerUps().hasShield());
        assertFalse(game.getPowerUps().hasWrap());
        assertEquals(0, game.getPowerUps().getSlowSeconds());
        assertFalse(game.getMeteors().isEnabled());
    }

    @Test
    void eachModeCreatesItsRequiredStartingLength() {
        Game unlimited = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        Game classic = new Game(20, 20, true, 'N', GameMode.CLASSIC);
        Snake fixed = unlimited.createSnake(new Obstacle(20, 20));
        Snake growing = classic.createSnake(new Obstacle(20, 20));

        assertEquals(4, fixed.getBody().size() + 1);
        assertEquals(2, growing.getBody().size() + 1);
        assertFalse(fixed.getBody().contains(fixed.getHead()));
        assertEquals(3, fixed.getBody().stream().distinct().count());
        for (Point segment : fixed.getBody()) {
            assertTrue(segment.x >= 0 && segment.x < 20);
            assertTrue(segment.y >= 0 && segment.y < 20);
        }
    }

    @Test
    void unlimitedSnakeStaysFourSegmentsWhileCollectingOrMoving() {
        Game game = new Game(1000, 4, true, 'N', GameMode.UNLIMITED);
        Snake snake = game.createSnake(new Obstacle(1000, 4));

        for (int move = 0; move < 100; move++) {
            snake.move('L');
            boolean collect = move % 2 == 0;
            assertEquals(collect, snake.ateCoin(collect ? snake.getHead() : new Point(1, 1),
                    game.getMaxSnakeLength()));
            assertFalse(snake.getDead());
            assertEquals(4, snake.getBody().size() + 1);
        }

        assertEquals(new Point(400, 2), snake.getHead());
    }

    @Test
    void unlimitedKeepsPlayingWhenTheClassicPickupTargetIsReached() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        for (int pickup = 0; pickup < 398; pickup++) {
            game.incScore();
        }

        assertFalse(game.gameWon());
        assertEquals(4, game.getMaxSnakeLength());
    }

    @Test
    void restartingUnlimitedResetsTheWholeRunAndSpringActivation() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        game.addPoints(150);
        for (int coin = 0; coin < 30; coin++) {
            game.getSpring().collectCoin();
        }
        game.beginNextSpring();
        game.getSpring().collectCoin();
        game.getSpring().advance(3, 0);
        game.getPowerUps().activate(PowerUpType.SHIELD);
        game.getPowerUps().activate(PowerUpType.WRAP);

        game.resetScore();

        assertEquals(0, game.getScorePoints());
        assertEquals(1, game.getStage());
        assertEquals(0, game.getSpring().getCoins());
        assertFalse(game.getSpring().isActive());
        assertFalse(game.getSpring().isExpired());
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
