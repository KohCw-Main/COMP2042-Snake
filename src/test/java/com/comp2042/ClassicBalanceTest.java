package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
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

class ClassicBalanceTest {
    private record Round(Game game, Snake snake, Obstacle obstacles, GameController controller,
                         List<Boolean> phaseChanges) {
    }

    @ParameterizedTest
    @CsvSource({"N,10,false", "H,14,true"})
    void silverWarnsAtTheThresholdAndCollectingItStartsTheOneTimeHazards(
            char difficulty, int obstacleCount, boolean meteors) throws Exception {
        onFxThread(() -> {
            Round round = round(difficulty, true);
            round.controller().startRound();
            assertTrue(round.obstacles().getObstacles().isEmpty());
            assertFalse(round.game().getMeteors().isEnabled());
            round.game().addPoints(145);
            set(round.controller(), "coin", coinAt(round, new Point(9, 10), false));

            tick(round);

            assertEquals(150, round.game().getScorePoints());
            assertInstanceOf(SilverCoin.class, get(round.controller(), "coin"));
            assertFalse(round.game().isClassicPhaseTwo());
            assertTrue(round.phaseChanges().isEmpty());
            assertTrue(round.obstacles().getObstacles().isEmpty());
            assertFalse(round.game().getMeteors().isEnabled());
            assertEquals(3, round.snake().getBody().size() + 1);

            set(round.controller(), "coin", coinAt(round, new Point(8, 10), true));
            tick(round);

            assertEquals(155, round.game().getScorePoints());
            assertTrue(round.game().isClassicPhaseTwo());
            assertEquals(List.of(true), round.phaseChanges());
            assertEquals(obstacleCount, round.obstacles().getObstacles().size());
            assertEquals(meteors, round.game().getMeteors().isEnabled());
            if (meteors) {
                assertEquals(MeteorChallenge.Phase.WARNING, round.game().getMeteors().getPhase());
                assertEquals(2.5, round.game().getMeteors().getRemainingSeconds(), 1e-9);
            }
            assertEquals(4, round.snake().getBody().size() + 1);
            assertEquals(Coin.class, get(round.controller(), "coin").getClass());

            round.obstacles().reset();
            round.game().incMaxScore(obstacleCount);
            for (int attempt = 0; attempt < 20; attempt++) {
                newCoin(round);
                assertEquals(Coin.class, get(round.controller(), "coin").getClass(),
                        "Classic must not offer silver again after Break clears the blocks");
            }
            return null;
        });
    }

    @Test
    void multiplierCanCrossTheThresholdWithoutLandingOnExactly150() throws Exception {
        onFxThread(() -> {
            Round round = round('N', true);
            round.game().addPoints(149);
            round.game().getPowerUps().activate(PowerUpType.SCORE_1_5);
            set(round.controller(), "coin", coinAt(round, new Point(9, 10), false));

            tick(round);

            assertEquals(156.5, round.game().getScorePoints());
            assertInstanceOf(SilverCoin.class, get(round.controller(), "coin"));
            assertTrue(round.obstacles().getObstacles().isEmpty());
            return null;
        });
    }

    @Test
    void difficultyHazardsStillUseSilverWhenPowerUpsAreOffAndResetAllowsAFreshWarning() throws Exception {
        onFxThread(() -> {
            Round round = round('H', false);
            round.game().addPoints(150);
            newCoin(round);
            assertInstanceOf(SilverCoin.class, get(round.controller(), "coin"));
            assertNull(get(round.controller(), "pickup"));

            set(round.controller(), "coin", coinAt(round, new Point(9, 10), true));
            tick(round);
            assertEquals(14, round.obstacles().getObstacles().size());
            assertTrue(BoardConnectivity.isConnectedWithoutDeadEnds(
                    round.game().getWidth(), round.game().getHeight(), round.obstacles().getObstacles()));
            assertTrue(round.game().getMeteors().isEnabled());
            assertEquals(List.of(true), round.phaseChanges());

            round.controller().handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.TAB,
                    false, false, false, false));

            assertEquals(0, round.game().getScorePoints());
            assertFalse(round.game().isClassicPhaseTwo());
            assertEquals(List.of(true, false), round.phaseChanges());
            assertTrue(round.obstacles().getObstacles().isEmpty());
            assertFalse(round.game().getMeteors().isEnabled());
            assertEquals(Coin.class, get(round.controller(), "coin").getClass());
            round.game().addPoints(150);
            newCoin(round);
            assertInstanceOf(SilverCoin.class, get(round.controller(), "coin"));
            return null;
        });
    }

    @Test
    void easyEntersPhaseTwoAtTheScoreMilestoneWithoutStartingHazards() throws Exception {
        onFxThread(() -> {
            Round round = round('E', false);
            round.game().addPoints(140);
            set(round.controller(), "coin", coinAt(round, new Point(9, 10), false));
            tick(round);

            assertEquals(145, round.game().getScorePoints());
            assertFalse(round.game().isClassicPhaseTwo());
            assertTrue(round.phaseChanges().isEmpty());

            set(round.controller(), "coin", coinAt(round, new Point(8, 10), false));
            tick(round);

            assertEquals(150, round.game().getScorePoints());
            assertTrue(round.game().isClassicPhaseTwo());
            assertEquals(List.of(true), round.phaseChanges());
            assertFalse(round.game().areObstaclesEnabled());
            assertFalse(round.game().getMeteors().isEnabled());
            assertEquals(Coin.class, get(round.controller(), "coin").getClass());

            set(round.controller(), "coin", coinAt(round, new Point(7, 10), false));
            tick(round);
            assertEquals(List.of(true), round.phaseChanges());
            return null;
        });
    }

    @Test
    void easyNeverUnlocksHazardsEvenAfterTheThreshold() throws Exception {
        onFxThread(() -> {
            Round round = round('E', true);
            round.game().addPoints(500);
            round.game().activateClassicHazards();
            assertFalse(round.game().isClassicSilverDue());
            assertFalse(round.game().areObstaclesEnabled());
            assertFalse(round.game().getMeteors().isEnabled());
            for (int attempt = 0; attempt < 10; attempt++) {
                newCoin(round);
                assertEquals(Coin.class, get(round.controller(), "coin").getClass());
            }
            return null;
        });
    }

    private Round round(char difficulty, boolean powerUps) {
        Game game = new Game(20, 20, powerUps, difficulty, GameMode.CLASSIC);
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = new Snake(20, 20, game.isNoBorder(), obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles);
        GameView view = new GameView(game);
        view.makeScene(new Scene(new StackPane(), 596, 440), snake, coin);
        Random random = new Random() {
            @Override
            public int nextInt(int bound) {
                return bound == 100 ? 99 : 0;
            }
        };
        List<Boolean> phaseChanges = new ArrayList<>();
        GameController controller = new GameController(snake, coin, game, view, obstacles, null,
                random, score -> { }, System::nanoTime, state -> phaseChanges.add(state.isClassicPhaseTwo()));
        return new Round(game, snake, obstacles, controller, phaseChanges);
    }

    private Coin coinAt(Round round, Point position, boolean silver) {
        if (silver) {
            return new SilverCoin(20, 20, round.snake(), round.obstacles()) {
                @Override
                public Point getPos() {
                    return new Point(position);
                }
            };
        }
        return new Coin(20, 20, round.snake(), round.obstacles()) {
            @Override
            public Point getPos() {
                return new Point(position);
            }
        };
    }

    private void tick(Round round) throws ReflectiveOperationException {
        var method = GameController.class.getDeclaredMethod("tick");
        method.setAccessible(true);
        method.invoke(round.controller());
    }

    private void newCoin(Round round) throws ReflectiveOperationException {
        var method = GameController.class.getDeclaredMethod("newCoin");
        method.setAccessible(true);
        method.invoke(round.controller());
    }

    private Object get(GameController controller, String name) throws ReflectiveOperationException {
        var field = GameController.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(controller);
    }

    private void set(GameController controller, String name, Object value) throws ReflectiveOperationException {
        var field = GameController.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(controller, value);
    }
}
