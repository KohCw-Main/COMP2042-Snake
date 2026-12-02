package com.comp2042;

import java.awt.Point;
import java.util.HashSet;
import java.util.Random;

import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class ObstacleTest {
    @Test
    void connectedWallsRejectCandidatesThatWouldTrapTheCornerCoin() throws Exception {
        onFxThread(() -> {
            Random keepCandidateOrder = new Random(0) {
                @Override
                public int nextInt(int bound) {
                    return bound - 1;
                }
            };
            Obstacle obstacles = new Obstacle(5, 5, keepCandidateOrder);
            Snake snake = new Snake(5, 5, false, obstacles);
            Point corner = new Point(0, 0);
            Coin coin = new Coin(5, 5, snake, obstacles) {
                @Override
                public Point getPos() {
                    return new Point(corner);
                }
            };
            Point pickup = new Point(0, 2);

            obstacles.newConnectedObstacles(snake, coin, 2, pickup);

            var walls = obstacles.getObstacles();
            assertEquals(2, walls.size());
            assertFalse(walls.contains(new Point(0, 1)), "The corner coin needs its first exit");
            assertFalse(walls.contains(new Point(1, 0)), "The corner coin needs its second exit");
            assertFalse(walls.contains(corner));
            assertFalse(walls.contains(pickup));
            assertTrue(BoardConnectivity.isConnectedWithoutDeadEnds(5, 5, walls));
            return null;
        });
    }

    @Test
    void standardBoardsFitBothClassicWallCounts() throws Exception {
        onFxThread(() -> {
            for (int count : new int[]{Game.CLASSIC_NORMAL_OBSTACLES, Game.CLASSIC_HARD_OBSTACLES}) {
                for (int seed = 0; seed < 5; seed++) {
                    Obstacle obstacles = new Obstacle(20, 20, new Random(seed));
                    Snake snake = new Snake(20, 20, false, obstacles);
                    Coin coin = new Coin(20, 20, snake, obstacles);

                    obstacles.newConnectedObstacles(snake, coin, count, null);

                    assertEquals(count, obstacles.getObstacles().size());
                    assertTrue(BoardConnectivity.isConnectedWithoutDeadEnds(20, 20, obstacles.getObstacles()));
                }
            }
            return null;
        });
    }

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
