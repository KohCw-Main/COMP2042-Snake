package com.comp2042;

import java.awt.Point;
import java.util.HashSet;

import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class ObstacleTest {
    @Test
    void fillsOnlyFreeCellsWhenAskedForMoreThanFit() throws Exception {
        onFxThread(() -> {
            Obstacle obstacles = new Obstacle(4, 3);
            Snake snake = new Snake(4, 3, false, obstacles);
            Coin coin = new Coin(4, 3, snake, obstacles);
            Point existingBlock = new Point(0, 0);
            if (existingBlock.equals(coin.getPos())) {
                existingBlock = new Point(0, 1);
            }
            obstacles.getObstacles().add(existingBlock);

            obstacles.newObstacles(snake, coin, 20);

            var cells = obstacles.getObstacles();
            assertEquals(9, cells.size());
            assertEquals(cells.size(), new HashSet<>(cells).size());
            assertTrue(cells.contains(existingBlock));
            for (Point cell : cells) {
                assertTrue(cell.x >= 0 && cell.x < 4 && cell.y >= 0 && cell.y < 3);
                assertNotEquals(snake.getHead(), cell);
                assertFalse(snake.getBody().contains(cell));
                assertNotEquals(coin.getPos(), cell);
            }

            obstacles.reset();

            assertTrue(cells.isEmpty());
            return null;
        });
    }
}
