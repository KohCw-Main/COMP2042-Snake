package com.comp2042;

import java.awt.Point;
import java.util.Random;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SnakeMeteorTest {
    @Test
    void activeMeteorAtWrappedDestinationStillCausesACollision() {
        Snake snake = new Snake(5, 5, false, new Obstacle(5, 5));
        snake.move('L');
        snake.move('L');
        snake.ignoreBorders(true);
        Point impact = new Point(4, 2);

        assertFalse(snake.tryMove('L', new PowerUpState(), impact::equals));
        assertTrue(snake.getDead());
        assertEquals(new Point(0, 2), snake.getHead());
    }

    @Test
    void shieldBlocksAHeadCollisionWithoutMovingOrGrowingTheSnake() {
        Snake snake = new Snake(20, 20, false, new Obstacle(20, 20));
        var bodyBefore = snake.getBody();
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.SHIELD);
        Point impact = new Point(9, 10);

        assertFalse(snake.tryMove('L', effects, impact::equals));
        assertFalse(snake.getDead());
        assertFalse(effects.hasShield());
        assertEquals(new Point(10, 10), snake.getHead());
        assertEquals(bodyBefore, snake.getBody());
        assertFalse(snake.tryMove('L', effects, impact::equals));
        assertTrue(snake.getDead());
    }

    @Test
    void warningCellCanBeCrossedBeforeImpact() {
        Obstacle obstacles = new Obstacle(5, 5);
        Snake snake = new Snake(5, 5, false, obstacles);
        MeteorChallenge meteors = new MeteorChallenge(5, 5, true, 'N', new Random() {
            @Override
            public int nextInt(int bound) {
                return 7;
            }
        });
        meteors.advance(6, obstacles);
        assertEquals(MeteorChallenge.Phase.WARNING, meteors.getPhase());
        assertEquals(new Point(1, 2), meteors.getTarget());

        assertTrue(snake.tryMove('L', new PowerUpState(), meteors::isDangerous));
        assertFalse(snake.getDead());
    }
}

