package com.comp2042;

import java.awt.Point;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class SnakeShieldTest {
    @Test
    void absorbsOneObstacleHitAndKeepsTheSnakeInPlace() {
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = new Snake(20, 20, false, obstacles);
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.SHIELD);
        obstacles.getObstacles().add(new Point(9, 10));
        var bodyBefore = snake.getBody();

        assertFalse(snake.tryMove('L', effects));
        assertFalse(snake.getDead());
        assertFalse(effects.hasShield());
        assertEquals(new Point(10, 10), snake.getHead());
        assertEquals(bodyBefore, snake.getBody());
        assertFalse(snake.tryMove('L', effects));
        assertTrue(snake.getDead());
    }

    @ParameterizedTest
    @CsvSource({"U,2,0,2,4", "D,2,4,2,0", "L,0,2,4,2", "R,4,2,0,2"})
    void protectsAgainstWallsAndBlocksAfterWrapping(char direction, int x, int y,
                                                    int oppositeX, int oppositeY) {
        for (boolean wrapping : new boolean[]{false, true}) {
            Obstacle obstacles = new Obstacle(5, 5);
            Snake snake = new Snake(5, 5, false, obstacles);
            snake.move(direction);
            snake.move(direction);
            if (wrapping) {
                snake.ignoreBorders(true);
                obstacles.getObstacles().add(new Point(oppositeX, oppositeY));
            }
            PowerUpState effects = new PowerUpState();
            effects.activate(PowerUpType.SHIELD);
            assertFalse(snake.tryMove(direction, effects));
            assertFalse(snake.getDead());
            assertFalse(effects.hasShield());
            assertEquals(new Point(x, y), snake.getHead());
        }
    }

    @Test
    void protectsAgainstHittingTheBodyAndRestoresTheHeading() {
        Snake snake = new Snake(10, 10, false, new Obstacle(10, 10));
        for (char direction : new char[]{'L', 'L', 'U', 'R'}) {
            snake.move(direction);
        }
        var bodyBefore = snake.getBody();
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.SHIELD);

        assertFalse(snake.tryMove('D', effects));
        assertFalse(snake.getDead());
        assertFalse(effects.hasShield());
        assertEquals(new Point(4, 4), snake.getHead());
        assertEquals(90, snake.getSnakeDir());
        assertEquals(bodyBefore, snake.getBody());
    }
}

