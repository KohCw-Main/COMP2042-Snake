package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;

import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class RenderingRegressionTest {
    private static final class CountingSnake extends Snake {
        private int bodyCopies;

        private CountingSnake(Obstacle obstacles) {
            super(20, 20, false, obstacles);
        }

        @Override
        public ArrayList<Point> getBody() {
            bodyCopies++;
            return super.getBody();
        }
    }

    @Test
    void longSnakeRenderingCopiesTheBodyAFixedNumberOfTimes() throws Exception {
        onFxThread(() -> {
            Game game = new Game(20, 20, true, 'N');
            Obstacle obstacles = new Obstacle(20, 20);
            CountingSnake snake = new CountingSnake(obstacles);
            Coin coin = new Coin(20, 20, snake, obstacles);
            GameView view = new GameView(game);
            view.makeScene(new Scene(new StackPane(), 596, 440), snake, coin);
            var field = Snake.class.getDeclaredField("body");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            ArrayList<Point> body = (ArrayList<Point>) field.get(snake);

            for (int length : new int[]{10, 200}) {
                body.clear();
                for (int index = 0; index < length - 1; index++) {
                    body.add(new Point(index % 20, index / 20));
                }
                snake.bodyCopies = 0;

                view.drawGrid(coin, snake, obstacles, view.gc, false, 0);

                assertTrue(snake.bodyCopies <= 3,
                        "Rendering must not copy the whole body for each segment");
                assertEquals(1, view.gc.getTransform().getMxx(), 1e-9);
                assertEquals(1, view.gc.getTransform().getMyy(), 1e-9);
                assertEquals(0, view.gc.getTransform().getMxy(), 1e-9);
                assertEquals(0, view.gc.getTransform().getMyx(), 1e-9);
                assertEquals(0, view.gc.getTransform().getTx(), 1e-9);
                assertEquals(0, view.gc.getTransform().getTy(), 1e-9);
            }
            return null;
        });
    }

    @Test
    void coinsReuseTheirDecodedImagesAcrossCollections() throws Exception {
        onFxThread(() -> {
            Obstacle obstacles = new Obstacle(20, 20);
            Snake snake = new Snake(20, 20, false, obstacles);
            Coin firstCoin = new Coin(20, 20, snake, obstacles);
            Coin secondCoin = new Coin(20, 20, snake, obstacles);
            SilverCoin firstSilver = new SilverCoin(20, 20, snake, obstacles);
            SilverCoin secondSilver = new SilverCoin(20, 20, snake, obstacles);

            assertSame(firstCoin.getImage(), secondCoin.getImage());
            assertSame(firstSilver.getImage(), secondSilver.getImage());
            assertNotSame(firstCoin.getImage(), firstSilver.getImage());
            assertEquals(5, firstCoin.getPoints());
            assertEquals(5, firstSilver.getPoints());
            return null;
        });
    }
}
