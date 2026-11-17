package com.comp2042;

import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.assertEquals;

class GameControllerTest {
    @Test
    void rejectsDownWhileMovingUp() throws Exception {
        onFxThread(() -> {
            GameController controller = newController(null);
            try {
                press(controller, KeyCode.UP);
                tick(controller);

                press(controller, KeyCode.DOWN);
                tick(controller);

                assertEquals(KeyCode.UP, direction(controller));
            } finally {
                press(controller, KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void newGameStartsLeftAndRejectsRight() throws Exception {
        onFxThread(() -> {
            GameController first = newController(null);
            press(first, KeyCode.UP);
            press(first, KeyCode.P);

            GameController second = newController(null);
            try {
                assertEquals(KeyCode.UP, direction(first));
                assertEquals(KeyCode.LEFT, direction(second));

                press(second, KeyCode.RIGHT);

                assertEquals(KeyCode.LEFT, direction(second));
                assertEquals(KeyCode.UP, direction(first));
            } finally {
                press(second, KeyCode.P);
            }
            return null;
        });
    }

    @Test
    void closingTheGameWindowStopsItsTimer() throws Exception {
        onFxThread(() -> {
            Stage stage = new Stage();
            GameController controller = newController(stage);
            Timeline timer = timer(controller);

            try {
                stage.show();
                press(controller, KeyCode.LEFT);
                assertEquals(Animation.Status.RUNNING, timer.getStatus());

                stage.close();

                assertEquals(Animation.Status.STOPPED, timer.getStatus());
            } finally {
                timer.stop();
                stage.close();
            }
            return null;
        });
    }

    private GameController newController(Stage stage) {
        Game game = new Game(20, 20, false, 'N');
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = new Snake(20, 20, false, obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles);
        GameView view = new GameView(game);
        view.makeScene(new Scene(new StackPane(), 400, 400), snake, coin);
        return new GameController(snake, coin, game, view, obstacles, stage);
    }

    private void press(GameController controller, KeyCode key) {
        controller.handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
    }

    private void tick(GameController controller) throws ReflectiveOperationException {
        timer(controller).getKeyFrames().getFirst().getOnFinished().handle(null);
    }

    private KeyCode direction(GameController controller) throws ReflectiveOperationException {
        return (KeyCode) readField(controller, "key");
    }

    private Timeline timer(GameController controller) throws ReflectiveOperationException {
        return (Timeline) readField(controller, "animation");
    }

    private Object readField(GameController controller, String name) throws ReflectiveOperationException {
        var field = GameController.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(controller);
    }
}
