package com.comp2042;

import java.awt.Point;

import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class GameViewResizeTest {
    private record Round(Game game, Snake snake, Coin coin, Obstacle obstacles,
                         GameView view, Scene scene) {
    }

    @ParameterizedTest
    @CsvSource({"800,440,400,400", "596,880,400,400", "1192,880,800,800", "560,400,363.6363636,363.6363636", "596,440,400,400"})
    void fitsAndCentersTheBoardAndScore(double width, double height,
                                       double boardWidth, double boardHeight) throws Exception {
        onFxThread(() -> {
            Round round = newRound(20, 20);
            resize(round, width, height);
            assertLayout(round, width, height, boardWidth, boardHeight);

            resize(round, 1000, 1000);
            resize(round, width, height);
            assertLayout(round, width, height, boardWidth, boardHeight);
            return null;
        });
    }

    @Test
    void preservesRectangularBoards() throws Exception {
        onFxThread(() -> {
            Round round = newRound(30, 20);
            resize(round, 1592, 880);

            assertLayout(round, 1592, 880, 1200, 800);
            assertEquals(30, round.game().getWidth());
            assertEquals(20, round.game().getHeight());
            return null;
        });
    }

    @Test
    void scalesSpritesAndBlocksByTheSameFactor() throws Exception {
        onFxThread(() -> {
            Round round = newRound(20, 20);
            round.obstacles().getObstacles().add(new Point(3, 3));
            round.view().drawGrid(round.coin(), round.snake(), round.obstacles(), round.view().gc, false, 0);
            resize(round, 1192, 880);
            WritableImage pixels = round.view().gridCanvas.snapshot(null, null);
            for (int move = 0; move < 2; move++) {
                round.snake().move('L');
                round.snake().ateCoin(round.coin().getPos());
            }
            round.view().drawGrid(round.coin(), round.snake(), round.obstacles(), round.view().gc, false, 0);
            var uncovered = round.view().gridCanvas.snapshot(null, null).getPixelReader();

            assertEquals(Color.BLACK, pixels.getPixelReader().getColor(140, 140));
            assertNotEquals(uncovered.getColor(420, 420), pixels.getPixelReader().getColor(420, 420));
            assertEquals(uncovered.getColor(420, 460), pixels.getPixelReader().getColor(420, 460),
                    "The head sprite must stay inside its scaled cell");
            assertEquals(uncovered.getColor(460, 460), pixels.getPixelReader().getColor(460, 460),
                    "The tail sprite must stay inside its scaled cell");
            return null;
        });
    }

    @Test
    void resizingPausedAndRestartedRoundsUsesTheCurrentSnake() throws Exception {
        onFxThread(() -> {
            Round round = newRound(20, 20);
            GameController controller = new GameController(round.snake(), round.coin(), round.game(),
                    round.view(), round.obstacles(), null);
            for (int move = 0; move < 3; move++) {
                round.snake().move('L');
                round.snake().ateCoin(round.coin().getPos());
            }
            round.view().drawGrid(round.coin(), round.snake(), round.obstacles(), round.view().gc, false, 0);
            Point pausedHead = round.snake().getHead();
            resize(round, 1192, 880);
            assertEquals(pausedHead, round.snake().getHead());
            assertEquals(Animation.Status.STOPPED, timer(controller).getStatus());
            Color uncoveredCenter = round.view().gridCanvas.snapshot(null, null).getPixelReader().getColor(420, 420);

            press(controller, KeyCode.TAB);
            resize(round, 800, 440);
            resize(round, 1192, 880);
            WritableImage pixels = round.view().gridCanvas.snapshot(null, null);
            assertNotEquals(uncoveredCenter, pixels.getPixelReader().getColor(420, 420),
                    "The restarted snake must be rendered at the center");
            assertEquals(Animation.Status.STOPPED, timer(controller).getStatus());
            assertEquals("Score: 0", round.view().scoreLabel.getText());
            return null;
        });
    }

    @Test
    void resizeKeepsWinAndLossMenusCentered() throws Exception {
        onFxThread(() -> {
            Round lost = newRound(20, 20);
            lost.game().addPoints(25);
            lost.obstacles().getObstacles().add(new Point(9, 10));
            lost.snake().move('L');
            lost.view().gameOver(lost.snake());
            lost.view().showRoundEndMenu(() -> { }, () -> { });
            resize(lost, 900, 500);
            assertResultOverlay(lost, lost.view().gameOverLabel, "GAME OVER", "Score: 25");

            Round won = newRound(20, 20);
            for (int pickup = 0; pickup < 398; pickup++) {
                won.game().incScore();
            }
            won.view().updateClassicTimer(125);
            won.view().gameWon();
            won.view().showRoundEndMenu(() -> { }, () -> { });
            resize(won, 500, 900);
            assertResultOverlay(won, won.view().gameWonLabel, "YOU WON!", "Time taken: 02:05");
            return null;
        });
    }

    @Test
    void fullscreenCanBeEnteredAndExitedWithoutClosingTheRound() throws Exception {
        onFxThread(() -> {
            ViewManager windows = new ViewManager();
            windows.initGameStage();
            Stage stage = windows.getGameStage();
            Round round = newRound(20, 20);
            GameController controller = new GameController(round.snake(), round.coin(), round.game(),
                    round.view(), round.obstacles(), stage);
            stage.setScene(round.scene());
            try {
                assertTrue(stage.isResizable());
                stage.show();
                press(controller, KeyCode.F11);
                assertTrue(stage.isFullScreen());
                press(controller, KeyCode.ESCAPE);
                assertTrue(stage.isFullScreen());
                Button resume = (Button) round.scene().lookup("#resume");
                assertTrue(resume.isVisible());
                resume.fire();
                assertTrue(stage.isFullScreen());
                press(controller, KeyCode.F11);
                assertFalse(stage.isFullScreen());
                assertTrue(stage.isShowing());
                press(controller, KeyCode.PLUS);
                assertTrue(stage.isFullScreen());
                press(controller, KeyCode.MINUS);
                assertFalse(stage.isFullScreen());
                assertTrue(stage.isShowing());
                assertEquals(Animation.Status.STOPPED, timer(controller).getStatus());
            } finally {
                stage.close();
                windows.getPrimaryStage().close();
            }
            return null;
        });
    }

    private Round newRound(int width, int height) {
        Game game = new Game(width, height, false, 'N');
        Obstacle obstacles = new Obstacle(width, height);
        Snake snake = new Snake(width, height, false, obstacles);
        Coin coin = new Coin(width, height, snake, obstacles) {
            @Override
            public Point getPos() {
                return new Point(2, 2);
            }
        };
        GameView view = new GameView(game);
        Scene scene = new Scene(new StackPane(), width * 20 + GameView.PANEL_GAP + GameView.PANEL_WIDTH, height * 20 + GameView.SCORE_HEIGHT);
        view.makeScene(scene, snake, coin);
        return new Round(game, snake, coin, obstacles, view, scene);
    }

    private void resize(Round round, double width, double height) {
        Pane root = (Pane) round.scene().getRoot();
        root.resize(width, height);
        root.applyCss();
        root.layout();
        root.applyCss();
    }

    private void assertLayout(Round round, double width, double height,
                              double boardWidth, double boardHeight) {
        GameView view = round.view();
        assertEquals(boardWidth, view.gridCanvas.getWidth(), 0.01);
        assertEquals(boardHeight, view.gridCanvas.getHeight(), 0.01);
        double scale = boardWidth / (round.game().getWidth() * round.game().getMultiplier());
        double panelWidth = GameView.PANEL_WIDTH * scale;
        double panelGap = GameView.PANEL_GAP * scale;
        double totalWidth = boardWidth + panelGap + panelWidth;
        assertEquals((width - totalWidth) / 2, view.gridCanvas.getLayoutX(), 0.01);
        var panel = round.scene().getRoot().lookup("#powerUpPanel");
        assertNotNull(panel);
        assertEquals(view.gridCanvas.getLayoutX() + boardWidth + panelGap,
                panel.getBoundsInParent().getMinX(), 0.01);
        assertEquals(panelWidth, panel.getBoundsInParent().getWidth(), 0.01);
        assertTrue(panel.getBoundsInParent().getMaxX() <= width + 0.01);
        double totalHeight = boardHeight + view.scoreLabel.getHeight();
        assertEquals((height - totalHeight) / 2, view.gridCanvas.getLayoutY(), 0.01);
        assertEquals(view.gridCanvas.getLayoutY() + boardHeight, view.scoreLabel.getLayoutY(), 0.01);
        assertTrue(view.scoreLabel.getLayoutY() + view.scoreLabel.getHeight() <= height + 0.01);
        Label timer = assertInstanceOf(Label.class, round.scene().lookup("#classicTimer"));
        assertEquals(view.scoreLabel.getLayoutY(), timer.getLayoutY(), 0.01);
        assertTrue(timer.getLayoutX() + 0.01 >= view.scoreLabel.getLayoutX() + view.scoreLabel.getWidth());
        assertTrue(timer.getLayoutX() + timer.getWidth() <= view.gridCanvas.getLayoutX() + boardWidth + 0.01);
    }

    private void assertResultOverlay(Round round, Label title, String message, String detailText) {
        Pane root = (Pane) round.scene().getRoot();
        StackPane overlay = assertInstanceOf(StackPane.class, root.lookup("#roundEndMenu"));
        overlay.layout();
        assertTrue(overlay.isVisible());
        assertTrue(title.isVisible());
        assertSame(title, overlay.lookup("#" + title.getId()));
        assertEquals(message, title.getText());
        Label detail = assertInstanceOf(Label.class, overlay.lookup("#roundResultDetail"));
        assertEquals(detailText, detail.getText());
        assertEquals(title.getFont().getFamily(), detail.getFont().getFamily());
        assertTrue(detail.getFont().getSize() < title.getFont().getSize());
        var titleBounds = title.localToScene(title.getBoundsInLocal());
        var detailBounds = detail.localToScene(detail.getBoundsInLocal());
        var newGame = overlay.lookup("#newGame");
        var buttonBounds = newGame.localToScene(newGame.getBoundsInLocal());
        assertTrue(detailBounds.getMinY() >= titleBounds.getMaxY());
        assertTrue(detailBounds.getMaxY() <= buttonBounds.getMinY());
        assertEquals(root.getWidth(), overlay.getWidth(), 0.01);
        assertEquals(root.getHeight(), overlay.getHeight(), 0.01);
        var card = overlay.getChildren().getFirst();
        var cardBounds = card.localToScene(card.getLayoutBounds());
        assertEquals(root.getWidth() / 2, cardBounds.getCenterX(), 1);
        assertEquals(root.getHeight() / 2, cardBounds.getCenterY(), 1);
    }

    private void press(GameController controller, KeyCode key) {
        controller.handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
    }

    private Timeline timer(GameController controller) throws ReflectiveOperationException {
        var field = GameController.class.getDeclaredField("animation");
        field.setAccessible(true);
        return (Timeline) field.get(controller);
    }
}
