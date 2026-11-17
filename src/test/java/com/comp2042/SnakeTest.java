package com.comp2042;

import java.awt.Point;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class SnakeTest {
    @ParameterizedTest
    @CsvSource({"U,2,1", "D,2,3", "L,1,2", "R,3,2"})
    void movesOneCell(char direction, int x, int y) throws Exception {
        onFxThread(() -> {
            Snake snake = new Snake(5, 5, false, new Obstacle(5, 5));
            snake.move(direction);
            assertEquals(new Point(x, y), snake.getHead());
            assertFalse(snake.getDead());
            return null;
        });
    }

    @Test
    void growsOnlyWhenCollectingACoin() throws Exception {
        onFxThread(() -> {
            Obstacle obstacles = new Obstacle(5, 5);
            Snake snake = new Snake(5, 5, false, obstacles);
            Coin coin = new Coin(5, 5, snake, obstacles) {
                @Override
                public Point getPos() {
                    return new Point(1, 2);
                }
            };
            int initialLength = snake.getBody().size();

            snake.move('L');
            assertTrue(snake.ateCoin(coin));
            assertEquals(initialLength + 1, snake.getBody().size());

            snake.move('L');
            assertFalse(snake.ateCoin(coin));
            assertEquals(initialLength + 1, snake.getBody().size());
            return null;
        });
    }

    @Test
    void diesWhenMovingDirectlyIntoABlock() throws Exception {
        onFxThread(() -> {
            Obstacle obstacles = new Obstacle(5, 5);
            Snake snake = new Snake(5, 5, false, obstacles);
            obstacles.getObstacles().add(new Point(1, 2));
            snake.ignoreBorders(true);

            snake.move('L');

            assertTrue(snake.getDead());
            assertEquals(new Point(2, 2), snake.getHead());
            return null;
        });
    }

    @ParameterizedTest
    @CsvSource({"U,2,0,2,4", "D,2,4,2,0", "L,0,2,4,2", "R,4,2,0,2"})
    void checksTheActualDestinationAtEachEdge(char direction, int edgeX, int edgeY,
                                               int destinationX, int destinationY) throws Exception {
        onFxThread(() -> {
            Point edge = new Point(edgeX, edgeY);
            Point destination = new Point(destinationX, destinationY);
            Obstacle obstacles = new Obstacle(5, 5);

            Snake solidWalls = moveToEdge(direction, obstacles);
            solidWalls.move(direction);
            assertTrue(solidWalls.getDead());
            assertEquals(edge, solidWalls.getHead());

            Snake clearWrap = moveToEdge(direction, obstacles);
            clearWrap.ignoreBorders(true);
            clearWrap.move(direction);
            assertFalse(clearWrap.getDead());
            assertEquals(destination, clearWrap.getHead());

            Snake blockedWrap = moveToEdge(direction, obstacles);
            blockedWrap.ignoreBorders(true);
            obstacles.getObstacles().add(destination);
            blockedWrap.move(direction);
            assertTrue(blockedWrap.getDead());
            assertEquals(edge, blockedWrap.getHead());
            return null;
        });
    }

    private Snake moveToEdge(char direction, Obstacle obstacles) {
        Snake snake = new Snake(5, 5, false, obstacles);
        snake.move(direction);
        snake.move(direction);
        assertFalse(snake.getDead());
        return snake;
    }
}
