package com.comp2042;

import java.awt.Point;
import java.util.Random;

import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;

import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class PowerUpControllerTest {
    private record Round(Game game, Snake snake, Obstacle obstacles, GameController controller) {
    }

    @Test
    void shieldPickupDoesNotGrowOrScoreAndSurvivesACoinCollection() throws Exception {
        onFxThread(() -> {
            Round round = round(true);
            set(round.controller(), "pickup", new PowerUpPickup(PowerUpType.SHIELD, new Point(9, 10)));
            tick(round);
            assertTrue(round.game().getPowerUps().hasShield());
            assertEquals(0, round.game().getScorePoints());
            assertEquals(1, round.snake().getBody().size());
            assertNull(get(round.controller(), "pickup"));

            set(round.controller(), "coin", coinAt(round, new Point(8, 10)));
            tick(round);
            assertEquals(5, round.game().getScorePoints());
            assertEquals(2, round.snake().getBody().size());
            assertTrue(round.game().getPowerUps().hasShield());
            return null;
        });
    }

    @Test
    void wrapPickupRefreshesAndResetClearsEffects() throws Exception {
        onFxThread(() -> {
            Round round = round(true);
            round.game().getPowerUps().activate(PowerUpType.WRAP);
            round.game().getPowerUps().advance(7);
            set(round.controller(), "pickup", new PowerUpPickup(PowerUpType.WRAP, new Point(9, 10)));
            tick(round);
            assertEquals(10, round.game().getPowerUps().getWrapSeconds());
            tick(round);
            assertEquals(10 - 1.0 / round.game().getSpeed(),
                    round.game().getPowerUps().getWrapSeconds(), 1e-9);
            press(round, KeyCode.P);
            assertEquals(Animation.Status.STOPPED, timer(round).getStatus());
            double remaining = round.game().getPowerUps().getWrapSeconds();
            round.controller().handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.F1,
                    false, false, false, false));
            assertEquals(remaining, round.game().getPowerUps().getWrapSeconds());

            round.game().getPowerUps().activate(PowerUpType.SHIELD);
            press(round, KeyCode.TAB);
            assertFalse(round.game().getPowerUps().hasShield());
            assertFalse(round.game().getPowerUps().hasWrap());
            assertEquals(Animation.Status.STOPPED, timer(round).getStatus());
            return null;
        });
    }

    @Test
    void shieldedTurnStopsTimerAndPreservesPhysicalHeading() throws Exception {
        onFxThread(() -> {
            Round round = round(true);
            set(round.controller(), "pickup", null);
            round.game().getPowerUps().activate(PowerUpType.SHIELD);
            round.obstacles().getObstacles().add(new Point(10, 9));
            var bodyBefore = round.snake().getBody();
            try {
                press(round, KeyCode.UP);
                tick(round);
                assertFalse(round.snake().getDead());
                assertFalse(round.game().getPowerUps().hasShield());
                assertEquals(new Point(10, 10), round.snake().getHead());
                assertEquals(bodyBefore, round.snake().getBody());
                assertEquals(270, round.snake().getSnakeDir());
                assertEquals(KeyCode.LEFT, get(round.controller(), "key"));
                assertEquals(Animation.Status.STOPPED, timer(round).getStatus());

                press(round, KeyCode.RIGHT);
                assertEquals(KeyCode.LEFT, get(round.controller(), "key"));
            } finally {
                press(round, KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void toggleDisablesAllSpecialSpawns() throws Exception {
        onFxThread(() -> {
            Round round = round(false);
            assertNull(get(round.controller(), "pickup"));
            var newCoin = GameController.class.getDeclaredMethod("newCoin");
            newCoin.setAccessible(true);
            for (int attempt = 0; attempt < 50; attempt++) {
                newCoin.invoke(round.controller());
                assertEquals(Coin.class, get(round.controller(), "coin").getClass());
                assertNull(get(round.controller(), "pickup"));
            }
            return null;
        });
    }

    @Test
    void pickupPlacementAvoidsOccupiedCellsAndHandlesAFullBoard() throws Exception {
        onFxThread(() -> {
            Round round = round(true);
            round.obstacles().getObstacles().add(new Point(3, 3));
            Coin coin = coinAt(round, new Point(2, 2));
            for (int seed = 0; seed < 50; seed++) {
                PowerUpPickup pickup = PowerUpPickup.spawn(round.game(), round.snake(), coin,
                        round.obstacles(), new FixedRoll(0));
                assertNotNull(pickup);
                Point position = pickup.getPos();
                assertTrue(position.x >= 0 && position.x < 20 && position.y >= 0 && position.y < 20);
                assertNotEquals(coin.getPos(), position);
                assertNotEquals(round.snake().getHead(), position);
                assertFalse(round.snake().getBody().contains(position));
                assertFalse(round.obstacles().getObstacles().contains(position));
            }
            for (int x = 0; x < 20; x++) {
                for (int y = 0; y < 20; y++) {
                    round.obstacles().getObstacles().add(new Point(x, y));
                }
            }
            assertNull(PowerUpPickup.spawn(round.game(), round.snake(), coin,
                    round.obstacles(), new Random(1)));
            return null;
        });
    }

    @Test
    void coinsAndObstaclesLeaveThePowerUpCellFree() throws Exception {
        onFxThread(() -> {
            Round round = round(true);
            Point reserved = new Point(5, 5);
            Coin coin = new Coin(20, 20, round.snake(), round.obstacles(), reserved);
            assertNotEquals(reserved, coin.getPos());
            round.obstacles().newObstacles(round.snake(), coin, 500, reserved);
            assertFalse(round.obstacles().getObstacles().contains(reserved));
            assertEquals(396, round.obstacles().getObstacles().size());
            return null;
        });
    }

    @Test
    void easyModeSkipsWrapAndStillAllowsShield() throws Exception {
        onFxThread(() -> {
            Round round = round(true);
            Game easy = new Game(20, 20, true, 'E');
            assertNull(PowerUpPickup.spawn(easy, round.snake(),
                    coinAt(round, new Point(2, 2)), round.obstacles(), new FixedRoll(18)));
            PowerUpPickup shield = PowerUpPickup.spawn(easy, round.snake(),
                    coinAt(round, new Point(2, 2)), round.obstacles(), new FixedRoll(52));
            assertEquals(PowerUpType.SHIELD, shield.getType());
            return null;
        });
    }

    @Test
    void onlyACoinCollectionRollsForOneUncollectedPickup() throws Exception {
        onFxThread(() -> {
            Round round = round(true, new FixedRoll(0));
            assertNull(get(round.controller(), "pickup"), "A new round must not roll a pickup");

            set(round.controller(), "coin", coinAt(round, new Point(9, 10)));
            tick(round);
            PowerUpPickup first = (PowerUpPickup) get(round.controller(), "pickup");
            assertNotNull(first);
            assertEquals(PowerUpType.SCORE_1_1, first.getType());

            set(round.controller(), "coin", coinAt(round, new Point(8, 10)));
            tick(round);
            assertSame(first, get(round.controller(), "pickup"),
                    "A collected coin must not replace an uncollected pickup");

            set(round.controller(), "pickup", null);
            set(round.controller(), "coin", coinAt(round, new Point(2, 2)));
            tick(round);
            assertNull(get(round.controller(), "pickup"), "Ordinary movement must not roll a pickup");
            return null;
        });
    }

    @Test
    void slowChangesMovementRateAndAdvancesAllTimersByTheSlowTickDuration() throws Exception {
        onFxThread(() -> {
            Round round = round(true);
            round.game().getPowerUps().activate(PowerUpType.WRAP);
            set(round.controller(), "pickup", new PowerUpPickup(PowerUpType.SLOW, new Point(9, 10)));
            tick(round);
            assertEquals(round.game().getSpeed() / 2, timer(round).getRate());
            assertEquals(15, round.game().getPowerUps().getSlowSeconds(), 1e-9);
            double wrapBefore = round.game().getPowerUps().getWrapSeconds();

            tick(round);

            assertEquals(15 - 1 / (round.game().getSpeed() / 2), round.game().getPowerUps().getSlowSeconds(), 1e-9);
            assertEquals(wrapBefore - 1 / (round.game().getSpeed() / 2), round.game().getPowerUps().getWrapSeconds(), 1e-9);
            round.game().getPowerUps().advance(15);
            tick(round);
            assertEquals(round.game().getSpeed(), timer(round).getRate());
            assertEquals(0, round.game().getPowerUps().getSlowSeconds());
            return null;
        });
    }

    @Test
    void breakingAnObstaclePermanentlyRaisesTheRequiredPickupCount() throws Exception {
        onFxThread(() -> {
            Round round = round(true);
            set(round.controller(), "pickup", null);
            round.obstacles().getObstacles().add(new Point(9, 10));
            round.obstacles().getObstacles().add(new Point(8, 10));
            round.game().decMaxScore(2);
            round.game().getPowerUps().activate(PowerUpType.BREAK);

            tick(round);

            assertEquals(new Point(9, 10), round.snake().getHead());
            assertFalse(round.snake().getDead());
            assertFalse(round.obstacles().getObstacles().contains(new Point(9, 10)));
            assertEquals(1, round.obstacles().getObstacles().size());
            round.game().getPowerUps().advance(5);
            assertEquals(1, round.obstacles().getObstacles().size());
            for (int coin = 0; coin < 396; coin++) {
                round.game().incScore();
            }
            assertFalse(round.game().gameWon());
            round.game().incScore();
            assertTrue(round.game().gameWon(), "One remaining obstacle requires397 pickups");
            return null;
        });
    }

    private static final class FixedRoll extends Random {
        private final int roll;

        private FixedRoll(int roll) {
            this.roll = roll;
        }

        @Override
        public int nextInt(int bound) {
            return bound == 100 ? roll : 0;
        }
    }

    private Round round(boolean enabled) {
        return round(enabled, new Random());
    }

    private Round round(boolean enabled, Random random) {
        Game game = new Game(20, 20, enabled, 'N');
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = new Snake(20, 20, false, obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles) {
            @Override
            public Point getPos() {
                return new Point(2, 2);
            }
        };
        GameView view = new GameView(game);
        view.makeScene(new Scene(new StackPane(), 596, 440), snake, coin);
        return new Round(game, snake, obstacles,
                new GameController(snake, coin, game, view, obstacles, null, random));
    }

    private Coin coinAt(Round round, Point position) {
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

    private void press(Round round, KeyCode key) {
        round.controller().handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key,
                false, false, false, false));
    }

    private Timeline timer(Round round) throws ReflectiveOperationException {
        return (Timeline) get(round.controller(), "animation");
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

