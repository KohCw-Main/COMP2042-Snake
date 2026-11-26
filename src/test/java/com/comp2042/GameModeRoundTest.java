package com.comp2042;

import java.awt.Point;
import java.util.Random;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class GameModeRoundTest {
    private record Round(Game game, Obstacle obstacles, GameController controller) {
    }

    @ParameterizedTest
    @CsvSource({"E,0", "N,0", "H,0"})
    void classicRoundStartsWithoutHazards(char difficulty, int expected) throws Exception {
        onFxThread(() -> {
            Round round = round(GameMode.CLASSIC, difficulty);
            round.controller().startRound();
            assertEquals(expected, round.obstacles().getObstacles().size());
            round.controller().startRound();
            assertEquals(expected, round.obstacles().getObstacles().size(),
                    "Repeated setup must not add more blocks");
            return null;
        });
    }

    @Test
    void springCollectsWithoutUnlockingOldHazardsAndTabRestoresAFreshRun() throws Exception {
        onFxThread(() -> {
            Round round = round(GameMode.UNLIMITED, 'N');
            round.controller().startRound();
            assertEquals(4, snake(round).getBody().size() + 1);
            assertFalse(round.game().getSpring().isActive());
            round.game().addPoints(45);

            tick(round);

            assertEquals(50, round.game().getScorePoints());
            assertEquals(1, round.game().getStage());
            assertEquals(1, round.game().getSpring().getCoins());
            assertTrue(round.game().getSpring().isActive());
            assertEquals(4, snake(round).getBody().size() + 1);
            assertTrue(round.obstacles().getObstacles().isEmpty());
            assertFalse(round.game().getMeteors().isEnabled());

            round.game().addPoints(2450);
            setCoinAt(round, new Point(8, 10));
            tick(round);
            assertEquals(2505, round.game().getScorePoints());
            assertEquals(2, round.game().getSpring().getCoins());
            assertEquals(8.5, round.game().getSpeed());
            assertTrue(round.obstacles().getObstacles().isEmpty());
            assertFalse(round.game().getMeteors().isEnabled());
            round.game().getPowerUps().activate(PowerUpType.WRAP);

            round.controller().handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.TAB,
                    false, false, false, false));

            assertEquals(1, round.game().getStage());
            assertEquals(0, round.game().getScorePoints());
            assertEquals(0, round.game().getSpring().getCoins());
            assertFalse(round.game().getSpring().isActive());
            assertFalse(round.game().getPowerUps().hasWrap());
            assertFalse(round.game().getMeteors().isEnabled());
            assertTrue(round.obstacles().getObstacles().isEmpty());
            assertEquals(4, snake(round).getBody().size() + 1);
            assertEquals(new Point(10, 10), snake(round).getHead());
            return null;
        });
    }

    @Test
    void easyCannotGenerateSilverCoins() throws Exception {
        onFxThread(() -> {
            Round round = round(GameMode.CLASSIC, 'E');
            var newCoin = GameController.class.getDeclaredMethod("newCoin");
            newCoin.setAccessible(true);
            var coin = GameController.class.getDeclaredField("coin");
            coin.setAccessible(true);
            for (int attempt = 0; attempt < 30; attempt++) {
                newCoin.invoke(round.controller());
                assertEquals(Coin.class, coin.get(round.controller()).getClass());
            }
            return null;
        });
    }

    private Round round(GameMode mode, char difficulty) {
        Game game = new Game(20, 20, true, difficulty, mode);
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = game.createSnake(obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles) {
            @Override
            public Point getPos() {
                return new Point(9, 10);
            }
        };
        GameView view = new GameView(game);
        view.makeScene(new Scene(new StackPane(), 596, 440), snake, coin);
        Random random = new Random() {
            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };
        GameController controller = new GameController(snake, coin, game, view, obstacles, null, random);
        return new Round(game, obstacles, controller);
    }

    private void tick(Round round) throws ReflectiveOperationException {
        var tick = GameController.class.getDeclaredMethod("tick");
        tick.setAccessible(true);
        tick.invoke(round.controller());
    }

    private Snake snake(Round round) throws ReflectiveOperationException {
        var field = GameController.class.getDeclaredField("snek");
        field.setAccessible(true);
        return (Snake) field.get(round.controller());
    }

    private void setCoinAt(Round round, Point position) throws ReflectiveOperationException {
        Coin coin = new Coin(20, 20, snake(round), round.obstacles()) {
            @Override
            public Point getPos() {
                return new Point(position);
            }
        };
        var field = GameController.class.getDeclaredField("coin");
        field.setAccessible(true);
        field.set(round.controller(), coin);
    }
}
