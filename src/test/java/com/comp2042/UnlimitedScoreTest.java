package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class UnlimitedScoreTest {
    private record Round(Game game, Snake snake, Obstacle obstacles,
                         GameController controller, Stage stage) {
    }

    @Test
    void deathRecordsTheFinalScoreOnceEvenWhenTicksAndWindowCloseFollow() throws Exception {
        onFxThread(() -> {
            List<Double> scores = new ArrayList<>();
            Round round = round(GameMode.UNLIMITED, scores);
            try {
                round.game().getPowerUps().activate(PowerUpType.SCORE_1_5);
                round.game().addPoints(5);
                Point head = round.snake().getHead();
                round.obstacles().getObstacles().add(new Point(head.x - 1, head.y));

                tick(round.controller());

                assertTrue(round.snake().getDead());
                assertEquals(List.of(7.5), scores);
                assertEquals(Animation.Status.STOPPED, timer(round.controller()).getStatus());

                tick(round.controller());
                tick(round.controller());
                round.stage().close();

                assertEquals(List.of(7.5), scores);
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void tabSavesThePreviousRunAndAllowsTheNextRunToBeSavedOnClose() throws Exception {
        onFxThread(() -> {
            List<Double> scores = new ArrayList<>();
            Round round = round(GameMode.UNLIMITED, scores);
            try {
                round.game().addPoints(20);

                press(round.controller(), KeyCode.TAB);

                assertEquals(List.of(20.0), scores);
                assertEquals(0, round.game().getScorePoints());
                assertEquals(Animation.Status.STOPPED, timer(round.controller()).getStatus());

                press(round.controller(), KeyCode.TAB);
                assertEquals(List.of(20.0), scores);

                round.game().addPoints(5);
                round.stage().close();

                assertEquals(List.of(20.0, 5.0), scores);
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void restartingAndClosingAnUnstartedRoundDoesNotSaveAnEmptyRun() throws Exception {
        onFxThread(() -> {
            List<Double> scores = new ArrayList<>();
            Round round = round(GameMode.UNLIMITED, scores);
            try {
                press(round.controller(), KeyCode.TAB);
                round.stage().close();

                assertTrue(scores.isEmpty());
                assertEquals(Animation.Status.STOPPED, timer(round.controller()).getStatus());
            } finally {
                close(round);
            }
            return null;
        });
    }

    @Test
    void classicRunsAreNeverSubmittedToTheUnlimitedLeaderboard() throws Exception {
        onFxThread(() -> {
            List<Double> scores = new ArrayList<>();
            Round round = round(GameMode.CLASSIC, scores);
            try {
                round.game().addPoints(25);
                Point head = round.snake().getHead();
                round.obstacles().getObstacles().add(new Point(head.x - 1, head.y));

                tick(round.controller());
                assertTrue(round.snake().getDead());
                ((Button) round.stage().getScene().lookup("#roundEndMenu #newGame")).fire();
                round.game().addPoints(10);
                round.stage().close();

                assertTrue(scores.isEmpty());
            } finally {
                close(round);
            }
            return null;
        });
    }

    private Round round(GameMode mode, List<Double> scores) {
        Game game = new Game(20, 20, false, 'N', mode);
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = new Snake(20, 20, false, obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles);
        GameView view = new GameView(game);
        Scene scene = new Scene(new StackPane(), 596, 440);
        view.makeScene(scene, snake, coin);
        Stage stage = new Stage();
        stage.setScene(scene);
        GameController controller = new GameController(snake, coin, game, view,
                obstacles, stage, scores::add);
        stage.show();
        return new Round(game, snake, obstacles, controller, stage);
    }

    private void close(Round round) throws ReflectiveOperationException {
        timer(round.controller()).stop();
        round.stage().close();
    }

    private void press(GameController controller, KeyCode key) {
        controller.handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key,
                false, false, false, false));
    }

    private void tick(GameController controller) throws ReflectiveOperationException {
        timer(controller).getKeyFrames().getFirst().getOnFinished().handle(null);
    }

    private Timeline timer(GameController controller) throws ReflectiveOperationException {
        var field = GameController.class.getDeclaredField("animation");
        field.setAccessible(true);
        return (Timeline) field.get(controller);
    }
}
