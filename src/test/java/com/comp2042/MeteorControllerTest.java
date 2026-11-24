package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;

import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;

import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class MeteorControllerTest {
    private record Round(Game game, Snake snake, Obstacle obstacles, GameController controller) {
    }

    @Test
    void impactStartingUnderTheHeadHitsBeforeTheSnakeCanMoveAway() throws Exception {
        onFxThread(() -> {
            Round round = round();
            prepareMeteor(round, MeteorChallenge.Phase.WARNING, new Point(10, 10), 0.01);
            round.obstacles().getObstacles().add(new Point(3, 3));
            var obstaclesBefore = new ArrayList<>(round.obstacles().getObstacles());

            tick(round);

            assertTrue(round.snake().getDead());
            assertEquals(new Point(10, 10), round.snake().getHead());
            assertEquals(150, round.game().getScorePoints());
            assertEquals(obstaclesBefore, round.obstacles().getObstacles());
            assertEquals(Animation.Status.STOPPED, timer(round).getStatus());
            return null;
        });
    }

    @Test
    void shieldAbsorbsAnImpactAndTheNextTurnCanEscapeTheSameCell() throws Exception {
        onFxThread(() -> {
            Round round = round();
            round.game().getPowerUps().activate(PowerUpType.SHIELD);
            prepareMeteor(round, MeteorChallenge.Phase.WARNING, new Point(10, 10), 0.01);
            var bodyBefore = round.snake().getBody();

            tick(round);

            assertFalse(round.snake().getDead());
            assertFalse(round.game().getPowerUps().hasShield());
            assertEquals(new Point(10, 10), round.snake().getHead());
            assertEquals(bodyBefore, round.snake().getBody());
            assertEquals(Animation.Status.STOPPED, timer(round).getStatus());
            try {
                press(round, KeyCode.UP);
                tick(round);
                assertFalse(round.snake().getDead());
                assertEquals(new Point(10, 9), round.snake().getHead());
            } finally {
                press(round, KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void movingIntoAnExistingImpactIsLethalEvenWithBreak() throws Exception {
        onFxThread(() -> {
            Round round = round();
            round.game().getPowerUps().activate(PowerUpType.BREAK);
            prepareMeteor(round, MeteorChallenge.Phase.IMPACT, new Point(9, 10), 0.75);

            tick(round);

            assertTrue(round.snake().getDead());
            assertEquals(new Point(10, 10), round.snake().getHead());
            assertTrue(round.game().getPowerUps().hasBreak());
            return null;
        });
    }

    @Test
    void slowTimeUsesTheActualTickDurationAndTabClearsTheMeteor() throws Exception {
        onFxThread(() -> {
            Round round = round();
            round.game().getPowerUps().activate(PowerUpType.SLOW);
            double slowRate = round.game().getSpeed() / 2;
            timer(round).setRate(slowRate);
            prepareMeteor(round, MeteorChallenge.Phase.WARNING, new Point(0, 0), 2.5);

            tick(round);

            assertEquals(2.5 - 1 / slowRate,
                    round.game().getMeteors().getRemainingSeconds(), 1e-9);
            press(round, KeyCode.P);
            double remaining = round.game().getMeteors().getRemainingSeconds();
            press(round, KeyCode.F1);
            assertEquals(remaining, round.game().getMeteors().getRemainingSeconds());
            assertEquals(Animation.Status.STOPPED, timer(round).getStatus());

            press(round, KeyCode.TAB);

            assertFalse(round.game().getMeteors().isEnabled());
            assertEquals(MeteorChallenge.Phase.WAITING, round.game().getMeteors().getPhase());
            assertNull(round.game().getMeteors().getTarget());
            assertEquals(4, round.game().getMeteors().getRemainingSeconds());
            assertEquals(Animation.Status.STOPPED, timer(round).getStatus());
            return null;
        });
    }

    @Test
    void defaultGameConstructionKeepsMeteorChallengeDisabled() {
        Game game = new Game(20, 20, true, 'N');
        assertFalse(game.getMeteors().isEnabled());
    }

    private Round round() {
        Game game = new Game(20, 20, true, 'H', GameMode.CLASSIC);
        game.addPoints(150);
        game.activateClassicHazards();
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
                new GameController(snake, coin, game, view, obstacles, null));
    }

    private void prepareMeteor(Round round, MeteorChallenge.Phase phase, Point target,
                               double remaining) throws ReflectiveOperationException {
        MeteorChallenge meteor = round.game().getMeteors();
        set(meteor, "phase", phase);
        set(meteor, "target", target);
        set(meteor, "remaining", remaining);
    }

    private void set(Object instance, String name, Object value) throws ReflectiveOperationException {
        var field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(instance, value);
    }

    private void tick(Round round) throws ReflectiveOperationException {
        var method = GameController.class.getDeclaredMethod("tick");
        method.setAccessible(true);
        method.invoke(round.controller());
    }

    private Timeline timer(Round round) throws ReflectiveOperationException {
        var field = GameController.class.getDeclaredField("animation");
        field.setAccessible(true);
        return (Timeline) field.get(round.controller());
    }

    private void press(Round round, KeyCode key) {
        round.controller().handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key,
                false, false, false, false));
    }
}

