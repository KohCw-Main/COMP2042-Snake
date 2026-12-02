package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class LateSeasonControllerTest {
    @Test
    void autumnImpactOpensTheRoundEndMenuWithoutAMovementTick() throws Exception {
        onFxThread(() -> {
            Round round = new Round(Season.AUTUMN);
            try {
                Point head = round.snake.getHead();
                round.forceBarrageTarget(head);
                MeteorChallenge meteor = round.game.getAutumn().getMeteors().getFirst();
                round.press(KeyCode.LEFT);
                round.advance(meteor.getRemainingSeconds() + meteor.getWarningSeconds());

                assertTrue(round.snake.getDead());
                assertTrue(round.scene.lookup("#roundEndMenu").isVisible());
                assertEquals(List.of(0.0), round.scores);
            } finally {
                round.press(KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void movingIntoAResidualMeteorCraterOpensTheRoundEndMenu() throws Exception {
        onFxThread(() -> {
            Round round = new Round(Season.AUTUMN);
            try {
                Point head = round.snake.getHead();
                Point target = new Point(head.x - 1, head.y);
                round.forceBarrageTarget(target);
                AutumnChallenge autumn = round.game.getAutumn();
                MeteorChallenge meteor = autumn.getMeteors().getFirst();
                round.press(KeyCode.LEFT);
                round.advance(meteor.getRemainingSeconds());
                assertEquals(target, meteor.getTarget());

                round.advance(meteor.getWarningSeconds() + MeteorChallenge.IMPACT_SECONDS);

                assertFalse(round.snake.getDead());
                assertEquals(MeteorChallenge.Phase.WAITING, meteor.getPhase());
                assertTrue(autumn.getCraterCells().contains(target));
                assertTrue(round.game.getReservedCells().contains(target));
                round.obstacles.reset();
                round.invoke("tick");

                assertTrue(round.snake.getDead());
                assertEquals(head, round.snake.getHead());
                assertTrue(round.scene.lookup("#roundEndMenu").isVisible());
                assertEquals(List.of(0.0), round.scores);
            } finally {
                round.press(KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void autumnUsesRunningTimeAndStartsWinterWithAFreeCoin() throws Exception {
        onFxThread(() -> {
            Round round = new Round(Season.AUTUMN);
            try {
                assertEquals(3, round.snake.getBody().size() + 1);
                Point lastTail = round.snake.getBody().getFirst();
                assertTrue(round.snake.tryMove('U', null));
                assertTrue(round.snake.ateCoin(round.snake.getHead(), round.game.getMaxSnakeLength()));
                List<Point> autumnBody = round.snake.getBody();
                assertEquals(2, autumnBody.size());
                Point autumnHead = round.snake.getHead();
                // Keep the stationary test snake out of random barrage targets.
                round.obstacles.getObstacles().add(autumnHead);
                round.obstacles.getObstacles().addAll(autumnBody);
                round.game.addPoints(25);
                round.press(KeyCode.LEFT);
                round.advance(12);
                round.press(KeyCode.P);
                round.advance(100);

                assertEquals(18, round.game.getAutumn().getRemainingSeconds(), 1e-9);
                assertFalse(round.game.getAutumn().getCraterCells().isEmpty());
                assertEquals(Season.AUTUMN, round.game.getSeason());
                round.press(KeyCode.LEFT);
                round.advance(18);

                WinterChallenge winter = round.game.getWinter();
                assertEquals(Season.WINTER, round.game.getSeason());
                assertEquals(List.of(Season.WINTER), round.seasonChanges);
                assertEquals(autumnHead, round.snake.getHead());
                assertEquals(List.of(lastTail, autumnBody.get(0), autumnBody.get(1)), round.snake.getBody());
                assertTrue(winter.isActive());
                assertEquals(0, winter.getPlayerCoins());
                assertEquals(0, winter.getRivalCoins());
                assertFalse(winter.occupies(round.coin().getPos()));
                assertTrue(round.game.getAutumn().getMeteors().stream().noneMatch(MeteorChallenge::isEnabled));
                assertTrue(round.game.getAutumn().getLeaves().stream().noneMatch(MeteorChallenge::isEnabled));
                assertTrue(round.game.getAutumn().getCraterCells().isEmpty());
                assertTrue(round.obstacles.getObstacles().isEmpty());
                assertEquals(25, round.game.getScorePoints());
                assertTrue(round.scores.isEmpty());
            } finally {
                round.press(KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void rivalCollectsTheSharedCoinAndTwoCoinDeficitEndsTheRunThroughShield() throws Exception {
        onFxThread(() -> {
            Round round = new Round(Season.WINTER);
            try {
                round.game.addPoints(40);
                round.game.getPowerUps().activate(PowerUpType.SHIELD);
                round.putCoinNextToRival();
                Coin firstCoin = round.coin();
                round.press(KeyCode.LEFT);
                double rivalStepSeconds = 1 / WinterChallenge.MOVES_PER_SECOND;
                round.advance(rivalStepSeconds - 0.001);
                assertEquals(0, round.game.getWinter().getRivalCoins());
                round.advance(0.002);

                assertEquals(1, round.game.getWinter().getRivalCoins());
                assertNotSame(firstCoin, round.coin());
                assertFalse(round.game.getWinter().occupies(round.coin().getPos()));
                assertEquals(40, round.game.getScorePoints());
                assertFalse(round.snake.getDead());

                round.putCoinNextToRival();
                round.press(KeyCode.P);
                round.advance(100);
                assertEquals(1, round.game.getWinter().getRivalCoins());
                round.press(KeyCode.LEFT);
                round.advance(rivalStepSeconds + 0.001);

                assertEquals(2, round.game.getWinter().getRivalCoins());
                assertTrue(round.snake.getDead());
                assertTrue(round.scene.lookup("#roundEndMenu").isVisible());
                assertTrue(round.game.getPowerUps().hasShield());
                assertEquals(List.of(40.0), round.scores);
            } finally {
                round.press(KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void movingIntoTheRivalConsumesShieldThenEndsAnUnprotectedRun() throws Exception {
        onFxThread(() -> {
            Round round = new Round(Season.WINTER);
            try {
                Point rivalHead = round.game.getWinter().getHead();
                for (int y = round.snake.getHead().y; y > rivalHead.y; y--) {
                    assertTrue(round.snake.tryMove('U', null));
                    round.snake.ateCoin(new Point(-1, -1));
                }
                for (int x = round.snake.getHead().x; x > rivalHead.x + 1; x--) {
                    assertTrue(round.snake.tryMove('L', null));
                    round.snake.ateCoin(new Point(-1, -1));
                }
                Point playerHead = round.snake.getHead();
                assertEquals(new Point(rivalHead.x + 1, rivalHead.y), playerHead);
                round.game.getPowerUps().activate(PowerUpType.SHIELD);
                round.press(KeyCode.LEFT);
                round.invoke("tick");

                assertFalse(round.snake.getDead());
                assertFalse(round.game.getPowerUps().hasShield());
                assertEquals(playerHead, round.snake.getHead());
                assertTrue(round.scores.isEmpty());

                round.press(KeyCode.LEFT);
                round.invoke("tick");
                assertTrue(round.snake.getDead());
                assertEquals(List.of(0.0), round.scores);
            } finally {
                round.press(KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void reachingTheRequiredLeadAwardsDoublePointsAndStartsTheNextSpring() throws Exception {
        onFxThread(() -> {
            Round round = new Round(Season.WINTER);
            try {
                WinterChallenge winter = round.game.getWinter();
                for (int i = 0; i < WinterChallenge.WINNING_LEAD - 1; i++) {
                    winter.recordPlayerCoin();
                }
                round.game.addPoints(30);
                round.game.getPowerUps().activate(PowerUpType.SCORE_1_5);
                Point head = round.snake.getHead();
                Point nextCell = new Point(head.x - 1, head.y);
                round.putCoinAt(nextCell);
                round.press(KeyCode.LEFT);
                round.invoke("tick");

                assertEquals(Season.SPRING, round.game.getSeason());
                assertEquals(List.of(Season.SPRING), round.seasonChanges);
                assertEquals(2, round.game.getStage());
                assertEquals(0, round.game.getSpring().getCoins());
                assertEquals(45, round.game.getScorePoints());
                assertEquals(nextCell, round.snake.getHead());
                assertNull(winter.getHead());
                assertEquals(0, winter.getPlayerCoins());
                assertEquals(0, winter.getRivalCoins());
                assertTrue(round.scores.isEmpty());
            } finally {
                round.press(KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void resettingAnUnlimitedRunNotifiesTheReturnToSpring() throws Exception {
        onFxThread(() -> {
            Round round = new Round(Season.SUMMER);

            round.press(KeyCode.TAB);

            assertEquals(Season.SPRING, round.game.getSeason());
            assertEquals(List.of(Season.SPRING), round.seasonChanges);
            return null;
        });
    }

    private static final class Round {
        final Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        final Obstacle obstacles = new Obstacle(20, 20);
        final Snake snake = game.createSnake(obstacles);
        final Scene scene = new Scene(new StackPane(), 596, 440);
        final GameController controller;
        final AtomicLong clock = new AtomicLong();
        final List<Double> scores = new ArrayList<>();
        final List<Season> seasonChanges = new ArrayList<>();

        Round(Season season) {
            while (game.getSeason() != season) {
                game.beginNextPhase();
            }
            Coin coin = new Coin(20, 20, snake, obstacles);
            GameView view = new GameView(game);
            view.makeScene(scene, snake, coin);
            controller = new GameController(snake, coin, game, view, obstacles, null,
                    new Random(1), scores::add, clock::get, state -> seasonChanges.add(state.getSeason()));
            controller.startRound();
        }

        void press(KeyCode key) {
            controller.handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key,
                    false, false, false, false));
        }

        void advance(double seconds) throws ReflectiveOperationException {
            clock.addAndGet(Math.round(seconds * 1_000_000_000));
            invoke("updatePhaseClock");
        }

        void forceBarrageTarget(Point target) {
            for (int x = 0; x < game.getWidth(); x++) {
                for (int y = 0; y < game.getHeight(); y++) {
                    Point cell = new Point(x, y);
                    if (!target.equals(cell)) {
                        obstacles.getObstacles().add(cell);
                    }
                }
            }
        }

        void invoke(String name) throws ReflectiveOperationException {
            var method = GameController.class.getDeclaredMethod(name);
            method.setAccessible(true);
            method.invoke(controller);
        }

        Coin coin() throws ReflectiveOperationException {
            var field = GameController.class.getDeclaredField("coin");
            field.setAccessible(true);
            return (Coin) field.get(controller);
        }

        void putCoinNextToRival() throws ReflectiveOperationException {
            WinterChallenge winter = game.getWinter();
            Point head = winter.getHead();
            for (Point cell : List.of(new Point(head.x + 1, head.y), new Point(head.x - 1, head.y),
                    new Point(head.x, head.y + 1), new Point(head.x, head.y - 1))) {
                if (cell.x >= 0 && cell.x < 20 && cell.y >= 0 && cell.y < 20 && !winter.occupies(cell)
                        && !cell.equals(snake.getHead()) && !snake.getBody().contains(cell)) {
                    putCoinAt(cell);
                    return;
                }
            }
            fail("Expected a free cell next to the rival");
        }

        void putCoinAt(Point cell) throws ReflectiveOperationException {
            var field = GameController.class.getDeclaredField("coin");
            field.setAccessible(true);
            field.set(controller, new Coin(20, 20, snake, obstacles) {
                @Override public Point getPos() { return new Point(cell); }
            });
        }
    }
}
