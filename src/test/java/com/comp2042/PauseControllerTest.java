package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class PauseControllerTest {
    @Test
    void escapePausesTheCurrentMoveAndTimersUntilResume() throws Exception {
        onFxThread(() -> {
            Round round = new Round(Season.SPRING, null);
            try {
                round.game.getSpring().collectCoin();
                round.game.getPowerUps().activate(PowerUpType.WRAP);
                round.game.addPoints(15);
                Point head = round.snake.getHead();
                round.press(KeyCode.LEFT);
                Timeline animation = round.timer("animation");
                animation.jumpTo(Duration.millis(400));
                round.clock.addAndGet(750_000_000);

                assertTrue(round.press(KeyCode.ESCAPE).isConsumed());

                assertTrue(round.isPauseMenuVisible());
                assertEquals(Animation.Status.PAUSED, animation.getStatus());
                assertEquals(Duration.millis(400), animation.getCurrentTime());
                assertEquals(Animation.Status.STOPPED, round.timer("phaseClock").getStatus());
                double pausedDeadline = SpringChallenge.COIN_SECONDS - 0.75;
                assertEquals(pausedDeadline, round.game.getSpring().getRemainingSeconds(), 1e-9);
                round.press(KeyCode.UP);
                assertFalse(round.press(KeyCode.TAB).isConsumed());
                round.press(KeyCode.P);
                round.advance(60);
                round.invoke("tick");
                assertEquals(head, round.snake.getHead());
                assertEquals(15, round.game.getScorePoints());
                assertEquals(pausedDeadline, round.game.getSpring().getRemainingSeconds(), 1e-9);
                assertEquals(9.25, round.game.getPowerUps().getWrapSeconds(), 1e-9);
                assertEquals(Animation.Status.PAUSED, animation.getStatus());

                round.button("resume").fire();

                assertFalse(round.isPauseMenuVisible());
                assertEquals(Animation.Status.RUNNING, animation.getStatus());
                assertEquals(Duration.millis(400), animation.getCurrentTime());
                assertEquals(Animation.Status.RUNNING, round.timer("phaseClock").getStatus());
                round.advance(0.25);
                assertEquals(SpringChallenge.COIN_SECONDS - 1, round.game.getSpring().getRemainingSeconds(), 1e-9);
                assertEquals(9, round.game.getPowerUps().getWrapSeconds(), 1e-9);
                round.invoke("tick");
                assertEquals(new Point(head.x - 1, head.y), round.snake.getHead());
            } finally {
                if (round.isPauseMenuVisible()) round.press(KeyCode.ESCAPE);
                round.press(KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void winterRivalKeepsItsPartialStepAcrossEscapePause() throws Exception {
        onFxThread(() -> {
            Round round = new Round(Season.WINTER, null);
            try {
                Point rivalHead = round.game.getWinter().getHead();
                double stepSeconds = 1 / WinterChallenge.MOVES_PER_SECOND;
                round.press(KeyCode.LEFT);
                round.advance(stepSeconds * 0.8);
                round.press(KeyCode.ESCAPE);
                round.advance(60);
                assertEquals(rivalHead, round.game.getWinter().getHead());

                round.press(KeyCode.ESCAPE);
                round.advance(stepSeconds * 0.19);
                assertEquals(rivalHead, round.game.getWinter().getHead());
                round.advance(stepSeconds * 0.02);
                assertNotEquals(rivalHead, round.game.getWinter().getHead());
            } finally {
                if (round.isPauseMenuVisible()) round.press(KeyCode.ESCAPE);
                round.press(KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void closingPauseMenuKeepsAnUnstartedOrShieldStoppedRunStopped() throws Exception {
        onFxThread(() -> {
            Round round = new Round(Season.SPRING, null);
            try {
                Timeline animation = round.timer("animation");
                round.press(KeyCode.ESCAPE);
                round.button("resume").fire();
                assertEquals(Animation.Status.STOPPED, animation.getStatus());
                assertFalse(round.isPauseMenuVisible());

                Point head = round.snake.getHead();
                round.obstacles.getObstacles().add(new Point(head.x - 1, head.y));
                round.game.getPowerUps().activate(PowerUpType.SHIELD);
                round.press(KeyCode.LEFT);
                round.invoke("tick");
                assertEquals(Animation.Status.STOPPED, animation.getStatus());
                assertFalse(round.game.getPowerUps().hasShield());
                assertFalse(round.snake.getDead());

                round.press(KeyCode.ESCAPE);
                assertTrue(round.isPauseMenuVisible());
                round.press(KeyCode.ESCAPE);
                assertFalse(round.isPauseMenuVisible());
                assertEquals(Animation.Status.STOPPED, animation.getStatus());
                assertEquals(head, round.snake.getHead());
            } finally {
                if (round.isPauseMenuVisible()) round.press(KeyCode.ESCAPE);
                round.press(KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void quitRecordsTheRoundOnceAndReturnsToMenuBeforeClosingTheGameWindow() throws Exception {
        onFxThread(() -> {
            Stage stage = new Stage();
            Round round = new Round(Season.SPRING, stage);
            try {
                stage.show();
                round.game.addPoints(25);
                round.press(KeyCode.LEFT);
                round.press(KeyCode.ESCAPE);

                Button quit = round.button("quit");
                quit.fire();
                quit.fire();

                assertFalse(stage.isShowing());
                assertFalse(round.isPauseMenuVisible());
                assertEquals(List.of(true), round.menuCalledWithGameWindowShowing);
                assertEquals(List.of(List.of(25.0)), round.scoresAtMenuReturn);
                assertEquals(List.of(25.0), round.scores);
                assertEquals(Animation.Status.STOPPED, round.timer("animation").getStatus());
                assertEquals(Animation.Status.STOPPED, round.timer("phaseClock").getStatus());
            } finally {
                stage.close();
            }
            return null;
        });
    }

    private static final class Round {
        private final Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        private final Obstacle obstacles = new Obstacle(20, 20);
        private final Snake snake = game.createSnake(obstacles);
        private final Scene scene = new Scene(new StackPane(), 596, 440);
        private final AtomicLong clock = new AtomicLong();
        private final List<Double> scores = new ArrayList<>();
        private final List<List<Double>> scoresAtMenuReturn = new ArrayList<>();
        private final List<Boolean> menuCalledWithGameWindowShowing = new ArrayList<>();
        private final GameController controller;

        private Round(Season season, Stage stage) {
            while (game.getSeason() != season) {
                game.beginNextPhase();
            }
            Coin coin = new Coin(20, 20, snake, obstacles) {
                @Override public Point getPos() { return new Point(2, 2); }
            };
            GameView view = new GameView(game);
            view.makeScene(scene, snake, coin);
            controller = new GameController(snake, coin, game, view, obstacles, stage,
                    new Random(1), scores::add, clock::get, nextSeason -> { }, () -> {
                        scoresAtMenuReturn.add(List.copyOf(scores));
                        menuCalledWithGameWindowShowing.add(stage != null && stage.isShowing());
                    });
            controller.startRound();
            if (stage != null) {
                stage.setScene(scene);
            }
        }

        private Button button(String id) {
            return (Button) scene.lookup("#" + id);
        }

        private boolean isPauseMenuVisible() {
            var overlay = scene.lookup("#pauseMenu");
            return overlay != null && overlay.isVisible();
        }

        private KeyEvent press(KeyCode key) {
            KeyEvent event = new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key,
                    false, false, false, false);
            controller.handle(event);
            return event;
        }

        private void advance(double seconds) throws ReflectiveOperationException {
            clock.addAndGet(Math.round(seconds * 1_000_000_000));
            invoke("updatePhaseClock");
        }

        private void invoke(String name) throws ReflectiveOperationException {
            var method = GameController.class.getDeclaredMethod(name);
            method.setAccessible(true);
            method.invoke(controller);
        }

        private Timeline timer(String name) throws ReflectiveOperationException {
            var field = GameController.class.getDeclaredField(name);
            field.setAccessible(true);
            return (Timeline) field.get(controller);
        }
    }
}
