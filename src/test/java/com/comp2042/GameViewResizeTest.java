package com.comp2042;

import java.awt.Point;

import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.geometry.Bounds;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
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
    @CsvSource({"800,482,400,400", "656,880,400,400", "1312,964,800,800",
            "560,400,331.9502075,331.9502075", "656,482,400,400"})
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
            resize(round, 1712, 964);

            assertLayout(round, 1712, 964, 1200, 800);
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
            resize(round, 1312, 964);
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
            resize(round, 1312, 964);
            assertEquals(pausedHead, round.snake().getHead());
            assertEquals(Animation.Status.STOPPED, timer(controller).getStatus());
            Color uncoveredCenter = round.view().gridCanvas.snapshot(null, null).getPixelReader().getColor(420, 420);

            press(controller, KeyCode.TAB);
            resize(round, 800, 482);
            resize(round, 1312, 964);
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
                assertWoodTrim((StackPane) round.scene().lookup("#pauseMenu"), "resume");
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
        Scene scene = new Scene(new StackPane(), GameView.preferredWidth(game), GameView.preferredHeight(game));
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
        double frameWidth = GameView.FRAME_WIDTH * scale;
        double viewportPadding = GameView.VIEWPORT_PADDING * scale;
        double panelWidth = GameView.PANEL_WIDTH * scale;
        double panelGap = GameView.PANEL_GAP * scale;
        double totalWidth = GameView.preferredWidth(round.game()) * scale;
        double totalHeight = GameView.preferredHeight(round.game()) * scale;
        double contentHeight = boardHeight + view.scoreLabel.getHeight();
        Pane root = (Pane) round.scene().getRoot();
        var backgrounds = root.getBackground().getImages();
        assertTrue(root.getStyleClass().contains("jungle-game"));
        assertTrue(backgrounds.stream().anyMatch(background -> background.getSize().isCover()
                && background.getImage().getUrl().endsWith("/jungle-menu.png")));

        Bounds canvas = view.gridCanvas.getBoundsInParent();
        assertEquals((width - totalWidth) / 2 + viewportPadding + frameWidth, canvas.getMinX(), 0.01);
        assertEquals((height - totalHeight) / 2 + viewportPadding + frameWidth, canvas.getMinY(), 0.01);
        Bounds panel = root.lookup("#powerUpPanel").getBoundsInParent();
        assertEquals(canvas.getMaxX() + panelGap + 2 * frameWidth, panel.getMinX(), 0.01);
        assertEquals(canvas.getMinY(), panel.getMinY(), 0.01);
        assertEquals(panelWidth, panel.getWidth(), 0.01);
        assertEquals(contentHeight, panel.getHeight(), 0.01);

        Bounds boardFrame = root.lookup("#boardFrame").getBoundsInParent();
        Bounds panelFrame = root.lookup("#powerUpFrame").getBoundsInParent();
        assertFrame(boardFrame, canvas.getMinX(), canvas.getMinY(), boardWidth, contentHeight,
                frameWidth, viewportPadding, width, height);
        assertFrame(panelFrame, panel.getMinX(), panel.getMinY(), panelWidth, contentHeight,
                frameWidth, viewportPadding, width, height);
        assertEquals(panelGap, panelFrame.getMinX() - boardFrame.getMaxX(), 0.01);

        assertEquals(view.gridCanvas.getLayoutY() + boardHeight, view.scoreLabel.getLayoutY(), 0.01);
        assertTrue(view.scoreLabel.getLayoutY() + view.scoreLabel.getHeight() <= height + 0.01);
        Label timer = assertInstanceOf(Label.class, round.scene().lookup("#classicTimer"));
        assertEquals(view.scoreLabel.getLayoutY(), timer.getLayoutY(), 0.01);
        assertTrue(timer.getLayoutX() + 0.01 >= view.scoreLabel.getLayoutX() + view.scoreLabel.getWidth());
        assertTrue(timer.getLayoutX() + timer.getWidth() <= view.gridCanvas.getLayoutX() + boardWidth + 0.01);
    }

    private void assertFrame(Bounds frame, double contentX, double contentY,
                             double contentWidth, double contentHeight, double frameWidth,
                             double viewportPadding, double viewportWidth, double viewportHeight) {
        assertEquals(contentX - frameWidth, frame.getMinX(), 0.01);
        assertEquals(contentY - frameWidth, frame.getMinY(), 0.01);
        assertEquals(contentWidth + 2 * frameWidth, frame.getWidth(), 0.01);
        assertEquals(contentHeight + 2 * frameWidth, frame.getHeight(), 0.01);
        assertTrue(frame.getMinX() >= viewportPadding - .01);
        assertTrue(frame.getMinY() >= viewportPadding - .01);
        assertTrue(frame.getMaxX() <= viewportWidth - viewportPadding + .01);
        assertTrue(frame.getMaxY() <= viewportHeight - viewportPadding + .01);
    }

    private void assertResultOverlay(Round round, Label title, String message, String detailText) {
        Pane root = (Pane) round.scene().getRoot();
        StackPane overlay = assertInstanceOf(StackPane.class, root.lookup("#roundEndMenu"));
        overlay.layout();
        assertTrue(overlay.isVisible());
        assertWoodTrim(overlay, "newGame");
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

    private void assertWoodTrim(StackPane overlay, String primaryId) {
        overlay.applyCss();
        Region card = assertInstanceOf(Region.class, overlay.getChildren().getFirst());
        assertTrue(card.getStyleClass().contains("wood-frame"));
        assertTrue(card.getBackground().getFills().size() > 1);
        for (String id : new String[]{primaryId, "quit"}) {
            Button button = assertInstanceOf(Button.class, overlay.lookup("#" + id));
            assertTrue(button.getStyleClass().contains("wood-frame"));
            assertEquals(7, button.getBorder().getImages().getFirst().getInsets().getTop());
        }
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
