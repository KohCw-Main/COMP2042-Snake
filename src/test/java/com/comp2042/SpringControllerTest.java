package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static com.comp2042.SpringChallenge.COIN_GOAL;
import static com.comp2042.SpringChallenge.COIN_SECONDS;
import static org.junit.jupiter.api.Assertions.*;

class SpringControllerTest {
    private record Round(Game game, Obstacle obstacles, GameView view,
                         GameController controller, AtomicLong clock,
                         List<Double> scores, Stage stage) {
    }

    @Test
    void firstCoinActivatesTheDeadlineAndCountsWithoutGrowingTheSnake() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                press(round, KeyCode.LEFT);
                advance(round, 25);
                invoke(round, "spawnPowerUp");

                assertFalse(round.game().getSpring().isActive());
                assertEquals(COIN_SECONDS, round.game().getSpring().getRemainingSeconds());
                assertEquals(0, round.game().getSpring().getCoins());
                assertNull(read(round, "pickup"));
                assertEquals(4, snake(round).getBody().size() + 1);

                coinAhead(round);
                invoke(round, "tick");

                assertTrue(round.game().getSpring().isActive());
                assertEquals(1, round.game().getSpring().getCoins());
                assertEquals(COIN_SECONDS, round.game().getSpring().getRemainingSeconds());
                assertEquals(5, round.game().getScorePoints());
                assertEquals(4, snake(round).getBody().size() + 1);
                assertTrue(round.obstacles().getObstacles().isEmpty());
                assertFalse(round.game().getMeteors().isEnabled());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void realTimeExpiresWithoutMovementAndBypassesShieldWithoutDuplicatingTheScore() throws Exception {
        onFxThread(() -> {
            Round round = round(true);
            try {
                collectFirstCoin(round);
                Point head = snake(round).getHead();
                round.game().getPowerUps().activate(PowerUpType.SHIELD);

                advance(round, COIN_SECONDS * 0.4);

                assertEquals(COIN_SECONDS * 0.6, round.game().getSpring().getRemainingSeconds(), 1e-9);
                assertEquals(head, snake(round).getHead(), "Clock frames must not move the snake");
                assertFalse(snake(round).getDead());

                advance(round, COIN_SECONDS * 0.6);

                assertTrue(snake(round).getDead());
                assertTrue(round.game().getSpring().isExpired());
                assertTrue(round.game().getPowerUps().hasShield());
                assertTrue(round.view().gameOverLabel.isVisible());
                assertStopped(round);
                assertEquals(List.of(5.0), round.scores());
                invoke(round, "tick");
                invoke(round, "updatePhaseClock");
                press(round, KeyCode.UP);
                round.stage().close();
                assertStopped(round);
                assertEquals(List.of(5.0), round.scores());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void pauseExcludesTheWholePausedIntervalAndResumeStartsFromTheCurrentTime() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                collectFirstCoin(round);
                advance(round, 2);
                assertEquals(COIN_SECONDS - 2, round.game().getSpring().getRemainingSeconds());
                press(round, KeyCode.P);
                assertStopped(round);

                advance(round, 100);

                assertEquals(COIN_SECONDS - 2, round.game().getSpring().getRemainingSeconds());
                assertFalse(snake(round).getDead());
                press(round, KeyCode.UP);
                advance(round, 1);
                assertEquals(COIN_SECONDS - 3, round.game().getSpring().getRemainingSeconds());
                assertEquals(Animation.Status.RUNNING, timer(round, "phaseClock").getStatus());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void slowTimeProtectsTheDeadlineOnlyWhileTheEffectActuallyRemainsActive() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                collectFirstCoin(round);
                round.game().getPowerUps().activate(PowerUpType.SLOW);
                round.game().getPowerUps().advance(PowerUpState.SLOW_SECONDS - 1);

                advance(round, 0.5);

                assertEquals(COIN_SECONDS - 0.25, round.game().getSpring().getRemainingSeconds());
                assertEquals(0.5, round.game().getPowerUps().getSlowSeconds());
                assertEquals(4.25, timer(round, "animation").getRate());

                advance(round, 1.5);

                assertEquals(COIN_SECONDS - 1.5, round.game().getSpring().getRemainingSeconds());
                assertEquals(0, round.game().getPowerUps().getSlowSeconds());
                assertEquals(8.5, timer(round, "animation").getRate());
                assertFalse(snake(round).getDead());
                advance(round, COIN_SECONDS - 1.5);
                assertTrue(snake(round).getDead());
                assertStopped(round);
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void finalSpringCoinStartsSummerWithoutPausingOrReplacingTheSnake() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                for (int coin = 0; coin < COIN_GOAL - 1; coin++) {
                    round.game().getSpring().collectCoin();
                }
                round.game().addPoints((COIN_GOAL - 1) * 5);
                for (PowerUpType effect : new PowerUpType[]{PowerUpType.SHIELD, PowerUpType.WRAP,
                        PowerUpType.SLOW, PowerUpType.BREAK, PowerUpType.SCORE_2}) {
                    round.game().getPowerUps().activate(effect);
                }
                round.obstacles().getObstacles().add(new Point(0, 0));
                Snake original = snake(round);
                Point oldHead = original.getHead();
                var oldBody = original.getBody();
                Point coinPosition = new Point(oldHead.x, oldHead.y - 1);
                write(round, "pickup", new PowerUpPickup(PowerUpType.SHIELD, coinPosition));
                putCoinAt(round, coinPosition);
                press(round, KeyCode.UP);

                invoke(round, "tick");

                assertSame(original, snake(round));
                assertEquals(coinPosition, original.getHead());
                List<Point> expectedBody = new ArrayList<>(oldBody.subList(1, oldBody.size()));
                expectedBody.add(oldHead);
                assertEquals(expectedBody, original.getBody());
                assertEquals(0, original.getSnakeDir());
                assertEquals(KeyCode.UP, read(round, "key"));
                assertEquals(4, original.getBody().size() + 1);
                assertEquals(COIN_GOAL * 5 + 5, round.game().getScorePoints(),
                        "The last coin retains its active 2x score");
                assertEquals(Season.SUMMER, round.game().getSeason());
                assertEquals(1, round.game().getSpring().getRoundNumber());
                assertEquals(COIN_GOAL, round.game().getSpring().getCoins());
                assertTrue(round.game().getSpring().isComplete());
                assertFalse(round.game().getSpring().isActive());
                assertEquals(COIN_SECONDS, round.game().getSpring().getRemainingSeconds());
                assertEquals(0, round.game().getSummer().getMoves());
                assertTrue(round.game().getSummer().isActive());
                assertTrue(round.game().getSummer().isPreviewing());
                assertEquals(SummerChallenge.PREVIEW_SECONDS, round.game().getSummer().getPreviewSeconds());
                assertFalse(round.game().getSummer().getPendingCells().isEmpty());
                assertTrue(round.obstacles().getObstacles().isEmpty());
                assertNull(read(round, "pickup"));
                assertFalse(round.game().getPowerUps().hasShield());
                assertFalse(round.game().getPowerUps().hasWrap());
                assertFalse(round.game().getPowerUps().hasBreak());
                assertEquals(0, round.game().getPowerUps().getSlowSeconds());
                assertEquals(1, round.game().getPowerUps().getScoreMultiplier());
                assertEquals(8.5, timer(round, "animation").getRate(), 1e-9);
                assertEquals(Animation.Status.RUNNING, timer(round, "animation").getStatus());
                assertEquals(Animation.Status.RUNNING, timer(round, "phaseClock").getStatus());
                Coin activationCoin = (Coin) read(round, "coin");
                assertEquals(Coin.class, activationCoin.getClass());
                assertNotEquals(original.getHead(), activationCoin.getPos());
                assertFalse(original.getBody().contains(activationCoin.getPos()));

                coinAhead(round);
                invoke(round, "tick");

                assertEquals(Season.SUMMER, round.game().getSeason());
                assertEquals(COIN_GOAL, round.game().getSpring().getCoins());
                assertFalse(round.game().getSpring().isActive());
                assertTrue(round.game().getSummer().isActive());
                assertEquals(1, round.game().getSummer().getMoves(),
                        "Summer starts at the phase transition, so its first move counts");
                assertEquals(COIN_GOAL * 5 + 10, round.game().getScorePoints());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void tabResetsTheDeadlineProgressScoreAndFourSegmentSnake() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                collectFirstCoin(round);
                advance(round, 3);
                round.game().getPowerUps().activate(PowerUpType.WRAP);

                press(round, KeyCode.TAB);

                assertStopped(round);
                assertEquals(List.of(5.0), round.scores());
                assertEquals(0, round.game().getScorePoints());
                assertEquals(1, round.game().getSpring().getRoundNumber());
                assertEquals(0, round.game().getSpring().getCoins());
                assertEquals(COIN_SECONDS, round.game().getSpring().getRemainingSeconds());
                assertFalse(round.game().getSpring().isActive());
                assertFalse(round.game().getSpring().isExpired());
                assertFalse(round.game().getPowerUps().hasWrap());
                assertFalse(snake(round).getDead());
                assertEquals(4, snake(round).getBody().size() + 1);
                assertEquals(new Point(10, 10), snake(round).getHead());
                assertNull(read(round, "pickup"));
                advance(round, 100);
                assertEquals(COIN_SECONDS, round.game().getSpring().getRemainingSeconds());
                assertFalse(snake(round).getDead());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void collisionAndWindowCloseStopBothClocksAndSubmitEachRunOnlyOnce() throws Exception {
        onFxThread(() -> {
            Round collision = round(false);
            try {
                collectFirstCoin(collision);
                Point head = snake(collision).getHead();
                collision.obstacles().getObstacles().add(new Point(head.x - 1, head.y));
                invoke(collision, "tick");
                assertTrue(snake(collision).getDead());
                assertStopped(collision);
                assertEquals(List.of(5.0), collision.scores());
                invoke(collision, "tick");
                assertEquals(List.of(5.0), collision.scores());
            } finally {
                close(collision);
            }

            Round closing = round(true);
            try {
                collectFirstCoin(closing);
                assertEquals(Animation.Status.RUNNING, timer(closing, "phaseClock").getStatus());
                closing.stage().close();
                assertStopped(closing);
                assertEquals(List.of(5.0), closing.scores());
                closing.stage().show();
                closing.stage().close();
                invoke(closing, "updatePhaseClock");
                assertEquals(List.of(5.0), closing.scores());
            } finally {
                close(closing);
            }
            return null;
        });
    }

    private Round round(boolean withWindow) {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = game.createSnake(obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles) {
            @Override
            public Point getPos() {
                return new Point(0, 0);
            }
        };
        Scene scene = new Scene(new StackPane(), 596, 440);
        GameView view = new GameView(game);
        view.makeScene(scene, snake, coin);
        Stage stage = withWindow ? new Stage() : null;
        if (stage != null) {
            stage.setScene(scene);
        }
        AtomicLong clock = new AtomicLong();
        List<Double> scores = new ArrayList<>();
        Random random = new Random() {
            @Override
            public int nextInt(int bound) {
                return bound == 100 ? 99 : 0;
            }
        };
        GameController controller = new GameController(snake, coin, game, view,
                obstacles, stage, random, scores::add, clock::get);
        controller.startRound();
        if (stage != null) {
            stage.show();
        }
        return new Round(game, obstacles, view, controller, clock, scores, stage);
    }

    private static void collectFirstCoin(Round round) throws Exception {
        coinAhead(round);
        press(round, KeyCode.LEFT);
        invoke(round, "tick");
    }

    private static void coinAhead(Round round) throws Exception {
        Point head = snake(round).getHead();
        KeyCode direction = (KeyCode) read(round, "key");
        Point position = switch (direction) {
            case UP -> new Point(head.x, head.y - 1);
            case DOWN -> new Point(head.x, head.y + 1);
            case RIGHT -> new Point(head.x + 1, head.y);
            default -> new Point(head.x - 1, head.y);
        };
        putCoinAt(round, position);
    }

    private static void putCoinAt(Round round, Point position) throws Exception {
        Coin coin = new Coin(20, 20, snake(round), round.obstacles()) {
            @Override
            public Point getPos() {
                return new Point(position);
            }
        };
        write(round, "coin", coin);
    }

    private static void advance(Round round, double seconds) throws Exception {
        round.clock().addAndGet(Math.round(seconds * 1_000_000_000));
        invoke(round, "updatePhaseClock");
    }

    private static void press(Round round, KeyCode key) {
        round.controller().handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key,
                false, false, false, false));
    }

    private static void close(Round round) throws Exception {
        press(round, KeyCode.P);
        if (round.stage() != null) {
            round.stage().close();
        }
    }

    private static void assertStopped(Round round) throws Exception {
        assertEquals(Animation.Status.STOPPED, timer(round, "animation").getStatus());
        assertEquals(Animation.Status.STOPPED, timer(round, "phaseClock").getStatus());
    }

    private static Snake snake(Round round) throws Exception {
        return (Snake) read(round, "snek");
    }

    private static Timeline timer(Round round, String fieldName) throws Exception {
        return (Timeline) read(round, fieldName);
    }

    private static Object read(Round round, String fieldName) throws Exception {
        var field = GameController.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(round.controller());
    }

    private static void write(Round round, String fieldName, Object value) throws Exception {
        var field = GameController.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(round.controller(), value);
    }

    private static void invoke(Round round, String methodName) throws Exception {
        var method = GameController.class.getDeclaredMethod(methodName);
        method.setAccessible(true);
        method.invoke(round.controller());
    }
}
