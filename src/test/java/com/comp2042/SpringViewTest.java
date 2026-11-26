package com.comp2042;

import java.awt.Point;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class SpringViewTest {
    private record Round(Game game, Snake snake, GameView view, Scene scene) { }

    @Test
    void unlimitedUsesTheSpringArtworkAndClassicKeepsItsPlainBoard() throws Exception {
        onFxThread(() -> {
            Round spring = round(GameMode.UNLIMITED);
            Round classic = round(GameMode.CLASSIC);
            var springPixels = spring.view().gridCanvas.snapshot(null, null).getPixelReader();
            var classicPixels = classic.view().gridCanvas.snapshot(null, null).getPixelReader();

            assertNotEquals(spring.game().getColor(), springPixels.getColor(200, 100));
            assertNotEquals(springPixels.getColor(200, 100), springPixels.getColor(15, 15),
                    "Spring should show pale border decoration around the clear center");
            assertEquals(classic.game().getColor(), classicPixels.getColor(200, 100));
            assertNull(classic.scene().getRoot().lookup("#phaseTimer"));
            return null;
        });
    }

    @Test
    void sidebarShowsActivationProgressDeadlineAndUrgencyWithoutMovement() throws Exception {
        onFxThread(() -> {
            Round round = round(GameMode.UNLIMITED);
            Label progress = (Label) round.scene().getRoot().lookup("#phaseProgress");
            Label timer = (Label) round.scene().getRoot().lookup("#phaseTimer");
            assertEquals("Unlimited / Spring\nRound 1\nCoins: 0 / 30", progress.getText());
            assertEquals("Collect a coin\nto begin", timer.getText());
            assertFalse(allText(round.scene().getRoot()).contains("Stage 3"));

            round.game().getSpring().collectCoin();
            round.view().refreshStatus();
            assertTrue(progress.getText().contains("Coins: 1 / 30"));
            assertEquals("Next coin: 10.0 s", timer.getText());

            round.game().getSpring().advance(7.5, 0);
            round.view().refreshStatus();
            assertEquals("Next coin: 2.5 s", timer.getText());
            assertTrue(timer.getStyle().contains("#ff9477"));

            round.game().getSpring().collectCoin();
            round.view().refreshStatus();
            assertEquals("Next coin: 10.0 s", timer.getText());
            assertFalse(timer.getStyle().contains("#ff9477"));
            return null;
        });
    }

    @Test
    void expiryShowsTimeUpAndANewSpringRestoresTheReadyDisplay() throws Exception {
        onFxThread(() -> {
            Round round = round(GameMode.UNLIMITED);
            round.game().getSpring().collectCoin();
            round.game().getSpring().advance(10, 0);
            round.view().refreshStatus();
            round.view().gameOver(round.snake());
            assertEquals("TIME UP", round.view().gameOverLabel.getText());
            assertTrue(round.view().gameOverLabel.isVisible());
            assertEquals("TIME UP", ((Label) round.scene().getRoot().lookup("#phaseTimer")).getText());

            round.game().getSpring().nextRound();
            round.view().refreshStatus();
            round.view().gameOver(round.snake());
            assertFalse(round.view().gameOverLabel.isVisible());
            assertEquals("GAME OVER", round.view().gameOverLabel.getText());
            assertTrue(((Label) round.scene().getRoot().lookup("#phaseProgress"))
                    .getText().contains("Round 2\nCoins: 0 / 30"));
            assertEquals("Collect a coin\nto begin",
                    ((Label) round.scene().getRoot().lookup("#phaseTimer")).getText());
            return null;
        });
    }

    @Test
    void springBoardSidebarAndScoreFitBothDefaultAndEnlargedWindows() throws Exception {
        onFxThread(() -> {
            Round round = round(GameMode.UNLIMITED);
            Pane root = (Pane) round.scene().getRoot();
            for (double scale : new double[]{1, 2}) {
                root.resize(596 * scale, 440 * scale);
                root.applyCss();
                root.layout();
                assertEquals(400 * scale, round.view().gridCanvas.getWidth(), .01);
                assertEquals(400 * scale, round.view().gridCanvas.getHeight(), .01);
                var panel = root.lookup("#powerUpPanel");
                assertTrue(panel.getBoundsInParent().getMaxX() <= root.getWidth() + .01);
                assertTrue(panel.getBoundsInParent().getMaxY() <= root.getHeight() + .01);
                assertTrue(round.view().scoreLabel.getBoundsInParent().getMaxY() <= root.getHeight() + .01);
                var pixels = round.view().gridCanvas.snapshot(null, null).getPixelReader();
                assertNotEquals(round.game().getColor(), pixels.getColor((int) (200 * scale), (int) (100 * scale)));
            }
            return null;
        });
    }

    private Round round(GameMode mode) {
        Game game = new Game(20, 20, true, 'N', mode);
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = new Snake(20, 20, false, obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles) {
            @Override public Point getPos() { return new Point(2, 2); }
        };
        GameView view = new GameView(game);
        Scene scene = new Scene(new StackPane(), 596, 440);
        view.makeScene(scene, snake, coin);
        view.drawGrid(coin, snake, obstacles, view.gc, false, 0);
        return new Round(game, snake, view, scene);
    }

    private String allText(javafx.scene.Node node) {
        if (node instanceof Label label) return label.getText();
        if (node instanceof javafx.scene.Parent parent) {
            return parent.getChildrenUnmodifiable().stream().map(this::allText)
                    .reduce("", (left, right) -> left + " " + right);
        }
        return "";
    }
}
