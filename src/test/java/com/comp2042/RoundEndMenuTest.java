package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import javafx.event.Event;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class RoundEndMenuTest {
    @ParameterizedTest
    @EnumSource(GameMode.class)
    void collisionShowsTheResultAndNewGameResetsTheRun(GameMode mode) throws Exception {
        onFxThread(() -> {
            Round round = new Round(mode, false);
            try {
                round.obstacles.getObstacles().add(leftOf(round.startingSnake));
                round.game.addPoints(25);
                round.press(KeyCode.LEFT);
                round.invoke("tick");

                assertTrue(round.startingSnake.getDead());
                Parent menu = round.result("GAME OVER", "Score: 25");
                round.press(KeyCode.ESCAPE);
                assertTrue(menu.isVisible());
                assertFalse(round.scene.lookup("#pauseMenu").isVisible());
                button(menu, "newGame").fire();

                var overlay = round.scene.lookup("#roundEndMenu");
                assertTrue(overlay == null || !overlay.isVisible());
                assertTrue(round.stage.isShowing());
                assertNotSame(round.startingSnake, round.snake());
                assertFalse(round.snake().getDead());
                assertEquals(round.startingSnake.getHead(), round.snake().getHead());
                assertEquals(mode, round.game.getMode());
                assertEquals('H', round.game.getDifficulty());
                assertEquals(Season.SPRING, round.game.getSeason());
                assertEquals(0, round.game.getScorePoints());
                assertFalse(round.game.gameWon());
                assertTrue(round.obstacles.getObstacles().isEmpty());
                assertEquals(mode == GameMode.UNLIMITED ? List.of(25.0) : List.of(), round.scores);
            } finally {
                round.stage.close();
            }
            return null;
        });
    }

    @Test
    void classicFinalCoinShowsTheVictoryMenu() throws Exception {
        onFxThread(() -> {
            Round round = new Round(GameMode.CLASSIC, true);
            try {
                int coinsBeforeTheLast = round.game.getWidth() * round.game.getHeight() - 3;
                for (int coin = 0; coin < coinsBeforeTheLast; coin++) {
                    round.game.incScore();
                }
                assertFalse(round.game.gameWon());
                round.press(KeyCode.LEFT);
                round.advanceSeconds(64);
                round.assertClassicTimer("Time: 01:04");
                round.clock.addAndGet(TimeUnit.SECONDS.toNanos(1));
                round.invoke("tick");

                assertTrue(round.game.gameWon());
                assertFalse(round.startingSnake.getDead());
                Parent menu = round.result("YOU WON!", "Time taken: 01:05");
                round.assertClassicTimer("Time: 01:05");
                round.advanceSeconds(10);
                round.result("YOU WON!", "Time taken: 01:05");
                round.assertClassicTimer("Time: 01:05");
                button(menu, "newGame").fire();
                assertFalse(round.game.gameWon());
                round.assertClassicTimer("Time: 00:00");
            } finally {
                round.stage.close();
            }
            return null;
        });
    }

    @Test
    void classicTimerCountsActivePlayAndResetsWithTheRound() throws Exception {
        onFxThread(() -> {
            Round round = new Round(GameMode.CLASSIC, false);
            try {
                round.advanceSeconds(10);
                round.assertClassicTimer("Time: 00:00");

                round.press(KeyCode.LEFT);
                round.advanceSeconds(61);
                round.assertClassicTimer("Time: 01:01");

                round.clock.addAndGet(TimeUnit.SECONDS.toNanos(2));
                round.press(KeyCode.ESCAPE);
                round.advanceSeconds(30);
                round.assertClassicTimer("Time: 01:03");

                round.press(KeyCode.ESCAPE);
                round.advanceSeconds(4);
                round.assertClassicTimer("Time: 01:07");

                round.press(KeyCode.P);
                round.advanceSeconds(30);
                round.assertClassicTimer("Time: 01:07");
                round.press(KeyCode.LEFT);
                round.advanceSeconds(1);
                round.assertClassicTimer("Time: 01:08");

                round.press(KeyCode.TAB);
                round.advanceSeconds(10);
                round.assertClassicTimer("Time: 00:00");
            } finally {
                round.stage.close();
            }
            return null;
        });
    }

    @Test
    void springTimeoutShowsTimeUpAndQuitReturnsWithTheScoreSavedOnce() throws Exception {
        onFxThread(() -> {
            Round round = new Round(GameMode.UNLIMITED, false);
            try {
                round.game.getSpring().collectCoin();
                round.game.addPoints(40);
                round.press(KeyCode.LEFT);
                round.clock.addAndGet(Math.round(SpringChallenge.COIN_SECONDS * 1_000_000_000));
                round.invoke("updatePhaseClock");

                assertTrue(round.startingSnake.getDead());
                Parent menu = round.result("TIME UP", "Score: 40");
                assertEquals(List.of(40.0), round.scores);
                button(menu, "quit").fire();

                assertFalse(round.stage.isShowing());
                assertEquals(List.of(List.of(40.0)), round.scoresAtMenuReturn);
                assertEquals(List.of(40.0), round.scores);
            } finally {
                round.stage.close();
            }
            return null;
        });
    }

    private static Point leftOf(Snake snake) {
        Point head = snake.getHead();
        return new Point(head.x - 1, head.y);
    }

    private static Button button(Parent menu, String id) {
        Button button = assertInstanceOf(Button.class, menu.lookup("#" + id));
        assertTrue(button.getStyleClass().contains("startAndQuitBtn"));
        return button;
    }

    private static final class Round {
        private final Game game;
        private final Obstacle obstacles = new Obstacle(20, 20);
        private final Snake startingSnake;
        private final Scene scene = new Scene(new StackPane(), 596, 440);
        private final Stage stage = new Stage();
        private final AtomicLong clock = new AtomicLong();
        private final List<Double> scores = new ArrayList<>();
        private final List<List<Double>> scoresAtMenuReturn = new ArrayList<>();
        private final GameController controller;

        private Round(GameMode mode, boolean coinInFirstMove) {
            game = new Game(20, 20, true, 'H', mode);
            startingSnake = game.createSnake(obstacles);
            Point coinPosition = coinInFirstMove ? leftOf(startingSnake) : new Point(2, 2);
            Coin coin = new Coin(20, 20, startingSnake, obstacles) {
                @Override public Point getPos() { return new Point(coinPosition); }
            };
            GameView view = new GameView(game);
            view.makeScene(scene, startingSnake, coin);
            controller = new GameController(startingSnake, coin, game, view, obstacles, stage,
                    new Random(1), scores::add, clock::get, nextSeason -> { },
                    () -> scoresAtMenuReturn.add(List.copyOf(scores)));
            controller.startRound();
            scene.setOnKeyPressed(controller::handle);
            stage.setScene(scene);
            stage.show();
        }

        private Parent result(String title, String detailText) {
            Parent menu = assertInstanceOf(Parent.class, scene.lookup("#roundEndMenu"));
            assertTrue(menu.isVisible());
            assertTrue(menu.lookupAll(".label").stream().filter(Label.class::isInstance).map(Label.class::cast)
                    .anyMatch(label -> label.isVisible() && title.equals(label.getText())), "Missing result " + title);
            Label detail = assertInstanceOf(Label.class, menu.lookup("#roundResultDetail"));
            assertTrue(detail.isVisible());
            assertEquals(detailText, detail.getText());
            assertEquals("New game", button(menu, "newGame").getText());
            assertEquals("Quit", button(menu, "quit").getText());
            return menu;
        }

        private void press(KeyCode key) {
            Event.fireEvent(scene, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key,
                    false, false, false, false));
        }

        private void advanceSeconds(long seconds) throws ReflectiveOperationException {
            clock.addAndGet(TimeUnit.SECONDS.toNanos(seconds));
            invoke("updatePhaseClock");
        }

        private void assertClassicTimer(String text) {
            Label timer = assertInstanceOf(Label.class, scene.lookup("#classicTimer"));
            assertTrue(timer.isVisible());
            assertEquals(text, timer.getText());
        }

        private void invoke(String name) throws ReflectiveOperationException {
            var method = GameController.class.getDeclaredMethod(name);
            method.setAccessible(true);
            method.invoke(controller);
        }

        private Snake snake() throws ReflectiveOperationException {
            var field = GameController.class.getDeclaredField("snek");
            field.setAccessible(true);
            return (Snake) field.get(controller);
        }
    }
}
