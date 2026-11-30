package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.EnumMap;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class SummerControllerTest {
    private record Round(Game game, Obstacle obstacles, GameView view,
                         GameController controller, AtomicLong clock,
                         List<Double> scores, Stage stage) { }

    @Test
    void summerStartsImmediatelyAndCoinsDoNotRefreshItsPreview() throws Exception {
        onFxThread(() -> {
            Round round = round(false, true);
            try {
                SummerChallenge summer = round.game().getSummer();
                assertTrue(summer.isActive());
                assertTrue(summer.isPreviewing());
                assertEquals(SummerChallenge.PREVIEW_SECONDS, summer.getPreviewSeconds());
                assertFalse(summer.getFormationName().isBlank());
                assertFalse(summer.getPendingCells().isEmpty());
                assertEquals(0, summer.getMoves());
                assertTrue(round.obstacles().getObstacles().isEmpty());
                assertNull(read(round, "pickup"));
                String name = summer.getFormationName();
                List<Point> pending = summer.getPendingCells();
                press(round, KeyCode.LEFT);
                advance(round, 1);

                coinAhead(round);
                invoke(round, "tick");

                assertEquals(1, summer.getMoves());
                assertEquals(5, round.game().getScorePoints());
                assertEquals(4, snake(round).getBody().size() + 1);
                assertEquals(SummerChallenge.PREVIEW_SECONDS - 1, summer.getPreviewSeconds());
                advance(round, 0.5);
                coinAhead(round);
                invoke(round, "tick");
                assertEquals(2, summer.getMoves());
                assertEquals(10, round.game().getScorePoints());
                assertEquals(name, summer.getFormationName());
                assertEquals(pending, summer.getPendingCells());
                assertEquals(SummerChallenge.PREVIEW_SECONDS - 1.5, summer.getPreviewSeconds());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void previewPausesAndAllWallsBecomeSolidTogetherAtThreeRunningSeconds() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                List<Point> walls = List.of(new Point(1, 1), new Point(2, 2), new Point(3, 3));
                activate(round, walls);
                press(round, KeyCode.LEFT);
                advance(round, SummerChallenge.PREVIEW_SECONDS - 0.5);
                assertTrue(round.obstacles().getObstacles().isEmpty());
                assertEquals(walls, round.game().getSummer().getPendingCells());
                press(round, KeyCode.P);
                advance(round, 50);
                assertEquals(0.5, round.game().getSummer().getPreviewSeconds());
                assertTrue(round.obstacles().getObstacles().isEmpty());

                press(round, KeyCode.LEFT);
                advance(round, 0.5);

                assertFalse(round.game().getSummer().isPreviewing());
                assertEquals(walls, round.obstacles().getObstacles());
                assertTrue(round.game().getSummer().getPendingCells().isEmpty());
                assertFalse(snake(round).getDead());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"head", "body"})
    void materializingOnAnySnakeSegmentEndsAnUnprotectedRunOnce(String segment) throws Exception {
        onFxThread(() -> {
            Round round = round(true);
            try {
                Point hit = segment.equals("head") ? snake(round).getHead()
                        : snake(round).getBody().getFirst();
                activate(round, List.of(hit, new Point(1, 1)));
                round.game().addPoints(25);
                press(round, KeyCode.LEFT);

                advance(round, SummerChallenge.PREVIEW_SECONDS);

                assertTrue(snake(round).getDead());
                assertTrue(round.view().gridCanvas.getScene().lookup("#roundEndMenu").isVisible());
                assertTrue(round.obstacles().getObstacles().contains(hit));
                assertTrue(round.game().getSummer().getPendingCells().isEmpty());
                assertEquals(0, round.game().getSummer().getMoves());
                assertStopped(round);
                assertEquals(List.of(25.0), round.scores());
                invoke(round, "tick");
                invoke(round, "placeSummerWalls");
                round.stage().close();
                assertEquals(List.of(25.0), round.scores());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void oneShieldProtectsAllOverlappingSegmentsClearsTheirWallsAndPausesBeforeMovement() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                Point head = snake(round).getHead();
                List<Point> body = snake(round).getBody();
                List<Point> walls = new ArrayList<>(body);
                walls.add(head);
                Point remainingWall = new Point(1, 1);
                walls.add(remainingWall);
                activate(round, walls);
                round.game().getPowerUps().activate(PowerUpType.SHIELD);
                press(round, KeyCode.LEFT);
                round.clock().addAndGet(Math.round(SummerChallenge.PREVIEW_SECONDS * 1_000_000_000));

                invoke(round, "tick");

                assertFalse(snake(round).getDead());
                assertFalse(round.game().getPowerUps().hasShield());
                assertEquals(head, snake(round).getHead(), "A shield materialization hit must pause before moving");
                assertEquals(body, snake(round).getBody());
                assertEquals(List.of(remainingWall), round.obstacles().getObstacles());
                assertTrue(round.game().getSummer().getPendingCells().isEmpty());
                assertEquals(0, round.game().getSummer().getMoves());
                assertStopped(round);
                assertTrue(round.scores().isEmpty());
                invoke(round, "placeSummerWalls");
                assertFalse(snake(round).getDead(), "The same formation must not hit a second time");
                press(round, KeyCode.UP);
                invoke(round, "tick");
                assertEquals(new Point(head.x, head.y - 1), snake(round).getHead());
                assertEquals(1, round.game().getSummer().getMoves());
                assertFalse(snake(round).getDead());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void shieldInsideAThickFormationLeavesAnOpenEscapeRoute() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                Point head = snake(round).getHead();
                List<Point> occupied = new ArrayList<>(snake(round).getBody());
                occupied.add(head);
                List<Point> planned = new ArrayList<>();
                for (int y = 9; y <= 14; y++) {
                    for (int x = 9; x <= 14; x++) planned.add(new Point(x, y));
                }
                assertTrue(planned.containsAll(occupied));
                assertTrue(SummerLayouts.isConnected(20, 20, planned));
                activate(round, planned);
                round.game().getPowerUps().activate(PowerUpType.SHIELD);
                press(round, KeyCode.LEFT);

                advance(round, SummerChallenge.PREVIEW_SECONDS);

                assertFalse(snake(round).getDead());
                assertFalse(round.game().getPowerUps().hasShield());
                assertEquals(head, snake(round).getHead());
                assertStopped(round);
                for (Point cell : occupied) assertFalse(round.obstacles().getObstacles().contains(cell));
                assertTrue(SummerLayouts.isConnected(20, 20, round.obstacles().getObstacles()),
                        "Clearing occupied cells alone would trap the protected snake inside a sealed hole");
                assertTrue(round.obstacles().getObstacles().size() >= planned.size() - occupied.size() - 2,
                        "Escape should carve a short route while preserving the rest of the maze");
                assertTrue(planned.containsAll(round.obstacles().getObstacles()));
                assertTrue(round.game().getSummer().getPendingCells().isEmpty());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void breakClearsOverlappingWallsWithoutConsumingShieldOrPausingAndTheyNeverRespawn() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                List<Point> overlap = new ArrayList<>(snake(round).getBody());
                overlap.add(snake(round).getHead());
                Point remainingWall = new Point(1, 1);
                List<Point> planned = new ArrayList<>(overlap);
                planned.add(remainingWall);
                activate(round, planned);
                round.game().getPowerUps().activate(PowerUpType.SHIELD);
                round.game().getPowerUps().activate(PowerUpType.BREAK);
                press(round, KeyCode.LEFT);

                advance(round, SummerChallenge.PREVIEW_SECONDS);

                assertFalse(snake(round).getDead());
                assertTrue(round.game().getPowerUps().hasShield());
                assertTrue(round.game().getPowerUps().hasBreak());
                assertEquals(List.of(remainingWall), round.obstacles().getObstacles());
                assertTrue(round.game().getSummer().getPendingCells().isEmpty());
                assertEquals(Animation.Status.RUNNING, timer(round, "animation").getStatus());
                assertEquals(Animation.Status.RUNNING, timer(round, "phaseClock").getStatus());
                advance(round, PowerUpState.BREAK_SECONDS);
                invoke(round, "placeSummerWalls");
                assertFalse(round.game().getPowerUps().hasBreak());
                for (Point cell : overlap) assertFalse(round.obstacles().getObstacles().contains(cell));
                assertEquals(List.of(remainingWall), round.obstacles().getObstacles());
                assertTrue(round.scores().isEmpty());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void onlySuccessfulMovesCountIncludingMovementDuringThePreview() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                activate(round, List.of());
                invoke(round, "tick");
                assertEquals(1, round.game().getSummer().getMoves());
                assertTrue(round.game().getSummer().isPreviewing());
                Point head = snake(round).getHead();
                round.obstacles().getObstacles().add(new Point(head.x - 1, head.y));
                round.game().getPowerUps().activate(PowerUpType.SHIELD);

                invoke(round, "tick");

                assertEquals(1, round.game().getSummer().getMoves());
                assertFalse(snake(round).getDead());
                assertFalse(round.game().getPowerUps().hasShield());
                assertStopped(round);
                invoke(round, "tick");
                assertTrue(snake(round).getDead());
                assertEquals(1, round.game().getSummer().getMoves());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void twoHundredthMoveStartsAutumnWithoutNeedingACoinOrPausing() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                activate(round, List.of(new Point(1, 1)));
                for (int move = 0; move < SummerChallenge.MOVE_GOAL - 1; move++) {
                    round.game().getSummer().recordMove();
                }
                round.game().addPoints(40);
                round.obstacles().getObstacles().add(new Point(2, 2));
                write(round, "pickup", new PowerUpPickup(PowerUpType.SHIELD, new Point(3, 3)));
                for (PowerUpType type : new PowerUpType[]{PowerUpType.SHIELD, PowerUpType.WRAP,
                        PowerUpType.SLOW, PowerUpType.BREAK, PowerUpType.SCORE_2}) {
                    round.game().getPowerUps().activate(type);
                }
                Snake original = snake(round);
                Point oldHead = original.getHead();
                List<Point> oldBody = original.getBody();
                press(round, KeyCode.LEFT);

                invoke(round, "tick");

                assertEquals(Season.AUTUMN, round.game().getSeason());
                assertSame(original, snake(round));
                assertEquals(new Point(oldHead.x - 1, oldHead.y), original.getHead());
                assertEquals(List.of(oldBody.getLast(), oldHead), original.getBody());
                assertEquals(270, original.getSnakeDir());
                assertEquals(KeyCode.LEFT, read(round, "key"));
                assertEquals(3, original.getBody().size() + 1);
                assertEquals(40, round.game().getScorePoints());
                assertEquals(1, round.game().getStage());
                assertTrue(round.game().getAutumn().isActive());
                assertEquals(AutumnChallenge.SURVIVAL_SECONDS, round.game().getAutumn().getRemainingSeconds());
                assertFalse(round.game().getSummer().isActive());
                assertTrue(round.game().getSummer().getPendingCells().isEmpty());
                assertTrue(round.obstacles().getObstacles().isEmpty());
                assertNull(read(round, "pickup"));
                assertFalse(round.game().getPowerUps().hasShield());
                assertFalse(round.game().getPowerUps().hasWrap());
                assertFalse(round.game().getPowerUps().hasBreak());
                assertEquals(0, round.game().getPowerUps().getSlowSeconds());
                assertEquals(1, round.game().getPowerUps().getScoreMultiplier());
                assertEquals(8.5, timer(round, "animation").getRate());
                assertEquals(Animation.Status.RUNNING, timer(round, "animation").getStatus());
                assertEquals(Animation.Status.RUNNING, timer(round, "phaseClock").getStatus());
                assertTrue(round.scores().isEmpty(), "A phase transition must not submit the whole run");
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void summerHasNoCoinDeadlineAndSlowTimeDoesNotDelayTheObstaclePreview() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                activate(round, List.of());
                round.game().getPowerUps().activate(PowerUpType.SLOW);
                press(round, KeyCode.LEFT);

                advance(round, SummerChallenge.PREVIEW_SECONDS);

                assertFalse(round.game().getSummer().isPreviewing());
                assertEquals(0, round.game().getSummer().getPreviewSeconds());
                assertEquals(PowerUpState.SLOW_SECONDS - SummerChallenge.PREVIEW_SECONDS,
                        round.game().getPowerUps().getSlowSeconds());
                assertEquals(3.25, timer(round, "animation").getRate(), 1e-9);
                advance(round, 100);
                assertFalse(snake(round).getDead());
                assertTrue(round.game().getSummer().isActive());
                assertEquals(SpringChallenge.COIN_SECONDS, round.game().getSpring().getRemainingSeconds());
                assertEquals(6.5, timer(round, "animation").getRate(), 1e-9);

                press(round, KeyCode.TAB);

                assertStopped(round);
                assertEquals(Season.SPRING, round.game().getSeason());
                assertEquals(8.5, timer(round, "animation").getRate());
                assertEquals(1, round.game().getSpring().getRoundNumber());
                assertFalse(round.game().getSummer().isActive());
                assertEquals(0, round.game().getSummer().getMoves());
                assertTrue(round.game().getSummer().getPendingCells().isEmpty());
                assertEquals(4, snake(round).getBody().size() + 1);
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void summerSpawnsOnlyShieldAndBreakAndReservesFormationCells() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            try {
                List<Point> planned = new ArrayList<>();
                for (int y = 0; y < 20; y++) planned.add(new Point(0, y));
                activate(round, planned);
                Point pickup = new Point(3, 3);
                write(round, "pickup", new PowerUpPickup(PowerUpType.SHIELD, pickup));
                for (int attempt = 0; attempt < 30; attempt++) {
                    invoke(round, "newCoin");
                    Coin coin = (Coin) read(round, "coin");
                    assertFalse(planned.contains(coin.getPos()));
                    assertNotEquals(pickup, coin.getPos());
                    assertFalse(snake(round).getBody().contains(coin.getPos()));
                    assertNotEquals(snake(round).getHead(), coin.getPos());
                    PowerUpPickup spawned = PowerUpPickup.spawn(round.game(), snake(round), coin,
                            round.obstacles(), new FixedRoll(0));
                    assertNotNull(spawned);
                    assertEquals(PowerUpType.SHIELD, spawned.getType());
                    assertFalse(planned.contains(spawned.getPos()));
                    assertNotEquals(coin.getPos(), spawned.getPos());
                    assertFalse(snake(round).getBody().contains(spawned.getPos()));
                    assertNotEquals(snake(round).getHead(), spawned.getPos());
                }
                assertNull(PowerUpPickup.rollType(round.game(), round.obstacles(), new FixedRoll(4)),
                        "Break requires solid walls");
                press(round, KeyCode.LEFT);
                advance(round, SummerChallenge.PREVIEW_SECONDS);
                assertEquals(planned, round.obstacles().getObstacles());
                Coin coin = (Coin) read(round, "coin");
                PowerUpPickup breakPickup = PowerUpPickup.spawn(round.game(), snake(round), coin,
                        round.obstacles(), new FixedRoll(4));
                assertNotNull(breakPickup);
                assertEquals(PowerUpType.BREAK, breakPickup.getType());
                assertFalse(planned.contains(breakPickup.getPos()));
                assertNotEquals(coin.getPos(), breakPickup.getPos());
                EnumMap<PowerUpType, Integer> counts = new EnumMap<>(PowerUpType.class);
                int misses = 0;
                for (int roll = 0; roll < 100; roll++) {
                    PowerUpType type = PowerUpPickup.rollType(round.game(), round.obstacles(), new FixedRoll(roll));
                    if (type == null) misses++;
                    else counts.merge(type, 1, Integer::sum);
                }
                for (PowerUpType type : PowerUpType.values()) {
                    int expected = switch (type) {
                        case SHIELD -> 4;
                        case BREAK -> 1;
                        default -> 0;
                    };
                    assertEquals(expected, counts.getOrDefault(type, 0).intValue(), type.name());
                    assertEquals(expected, type.getSpawnPercent(round.game()), type.name());
                }
                assertEquals(95, misses);
            } finally {
                close(round);
            }
            return null;
        });
    }

    private Round round(boolean withWindow) {
        return round(withWindow, false);
    }

    private Round round(boolean withWindow, boolean bundledLayout) {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        game.getSpring().collectCoin();
        game.beginNextPhase();
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = game.createSnake(obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles) {
            @Override public Point getPos() { return new Point(0, 0); }
        };
        GameView view = new GameView(game);
        Scene scene = new Scene(new StackPane(), 596, 440);
        view.makeScene(scene, snake, coin);
        Stage stage = withWindow ? new Stage() : null;
        if (stage != null) stage.setScene(scene);
        AtomicLong clock = new AtomicLong();
        List<Double> scores = new ArrayList<>();
        GameController controller = new GameController(snake, coin, game, view,
                obstacles, stage, new FixedRoll(99), scores::add, clock::get);
        controller.startRound();
        if (!bundledLayout) {
            game.getSummer().reset();
            Coin isolatedCoin = new Coin(20, 20, snake, obstacles) {
                @Override public Point getPos() { return new Point(0, 0); }
            };
            try {
                var field = GameController.class.getDeclaredField("coin");
                field.setAccessible(true);
                field.set(controller, isolatedCoin);
            } catch (ReflectiveOperationException failure) {
                throw new AssertionError(failure);
            }
        }
        if (stage != null) stage.show();
        return new Round(game, obstacles, view, controller, clock, scores, stage);
    }

    private static void activate(Round round, List<Point> cells) {
        round.game().getSummer().activate("Test layout", cells);
    }

    private static void coinAhead(Round round) throws Exception {
        Point head = snake(round).getHead();
        Coin coin = new Coin(20, 20, snake(round), round.obstacles()) {
            @Override public Point getPos() { return new Point(head.x - 1, head.y); }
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

    private static void close(Round round) {
        press(round, KeyCode.P);
        if (round.stage() != null) round.stage().close();
    }

    private static void assertStopped(Round round) throws Exception {
        assertEquals(Animation.Status.STOPPED, timer(round, "animation").getStatus());
        assertEquals(Animation.Status.STOPPED, timer(round, "phaseClock").getStatus());
    }

    private static Snake snake(Round round) throws Exception {
        return (Snake) read(round, "snek");
    }

    private static Timeline timer(Round round, String name) throws Exception {
        return (Timeline) read(round, name);
    }

    private static Object read(Round round, String name) throws Exception {
        var field = GameController.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(round.controller());
    }

    private static void write(Round round, String name, Object value) throws Exception {
        var field = GameController.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(round.controller(), value);
    }

    private static void invoke(Round round, String name) throws Exception {
        var method = GameController.class.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(round.controller());
    }

    private static final class FixedRoll extends Random {
        private final int roll;
        FixedRoll(int roll) { this.roll = roll; }
        @Override public int nextInt(int bound) { return bound == 100 ? roll : 0; }
    }
}
