package com.comp2042;

import java.awt.Point;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.comp2042.FxTestSupport.onFxThread;
import static com.comp2042.SpringChallenge.COIN_GOAL;
import static com.comp2042.SpringChallenge.COIN_SECONDS;
import static org.junit.jupiter.api.Assertions.*;

class SpringViewTest {
    private record Round(Game game, Snake snake, GameView view, Scene scene) { }

    @Test
    void unlimitedUsesTheSpringArtwork() throws Exception {
        onFxThread(() -> {
            Round spring = round(GameMode.UNLIMITED);
            var springPixels = spring.view().gridCanvas.snapshot(null, null).getPixelReader();

            assertNotEquals(spring.game().getColor(), springPixels.getColor(200, 100));
            assertNotEquals(springPixels.getColor(200, 100), springPixels.getColor(15, 15),
                    "Spring should show pale border decoration around the clear center");
            return null;
        });
    }

    @ParameterizedTest
    @CsvSource({"E,SPRING", "N,AUTUMN", "H,WINTER"})
    void classicDifficultyUsesItsCorrespondingSeasonArtwork(char difficulty, Season artwork) throws Exception {
        onFxThread(() -> {
            Game unlimited = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
            for (int phase = 0; phase < artwork.ordinal(); phase++) {
                unlimited.beginNextPhase();
            }
            assertEquals(artwork, unlimited.getSeason());
            Round seasonal = round(unlimited);
            Round classic = round(new Game(20, 20, true, difficulty, GameMode.CLASSIC));
            var seasonalPixels = seasonal.view().gridCanvas.snapshot(null, null).getPixelReader();
            var classicPixels = classic.view().gridCanvas.snapshot(null, null).getPixelReader();

            assertEquals(seasonalPixels.getColor(200, 100), classicPixels.getColor(200, 100));
            assertEquals(seasonalPixels.getColor(15, 15), classicPixels.getColor(15, 15));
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
            assertTrue(progress.getText().contains("Unlimited / Spring"));
            assertTrue(progress.getText().contains("Coins: 0 / " + COIN_GOAL));
            assertEquals("Collect a coin\nto begin", timer.getText());
            assertFalse(allText(round.scene().getRoot()).contains("Stage 3"));

            round.game().getSpring().collectCoin();
            round.view().refreshStatus();
            assertTrue(progress.getText().contains("Coins: 1 / " + COIN_GOAL));
            assertTrue(timer.getText().contains("Collect coins before\nthe timer ends"));
            assertTrue(timer.getText().contains(deadlineText(COIN_SECONDS)));

            round.game().getSpring().advance(COIN_SECONDS - 2.5, 0);
            round.view().refreshStatus();
            assertTrue(timer.getText().contains(deadlineText(2.5)));
            assertTrue(timer.getStyle().contains("#ff9477"));

            round.game().getSpring().collectCoin();
            round.view().refreshStatus();
            assertTrue(timer.getText().contains(deadlineText(COIN_SECONDS)));
            assertFalse(timer.getStyle().contains("#ff9477"));
            return null;
        });
    }

    @Test
    void expiryShowsTimeUpAndANewSpringRestoresTheReadyDisplay() throws Exception {
        onFxThread(() -> {
            Round round = round(GameMode.UNLIMITED);
            round.game().getSpring().collectCoin();
            round.game().getSpring().advance(COIN_SECONDS, 0);
            round.view().refreshStatus();
            round.view().gameOver(round.snake());
            assertEquals("TIME UP", round.view().gameOverLabel.getText());
            assertTrue(round.view().gameOverLabel.isVisible());
            assertEquals("TIME UP", ((Label) round.scene().getRoot().lookup("#phaseTimer")).getText());

            round.game().beginNextSpring();
            round.view().refreshStatus();
            round.view().gameOver(round.snake());
            assertFalse(round.view().gameOverLabel.isVisible());
            assertEquals("GAME OVER", round.view().gameOverLabel.getText());
            String progress = ((Label) round.scene().getRoot().lookup("#phaseProgress")).getText();
            assertTrue(progress.contains("Coins: 0 / " + COIN_GOAL));
            assertEquals(2, round.game().getSpring().getRoundNumber());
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
                root.resize(GameView.preferredWidth(round.game()) * scale,
                        GameView.preferredHeight(round.game()) * scale);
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
        return round(new Game(20, 20, true, 'N', mode));
    }

    private Round round(Game game) {
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = game.createSnake(obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles) {
            @Override public Point getPos() { return new Point(2, 2); }
        };
        GameView view = new GameView(game);
        Scene scene = new Scene(new StackPane(), GameView.preferredWidth(game), GameView.preferredHeight(game));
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

    private String deadlineText(double seconds) {
        return String.format(java.util.Locale.ROOT, "Countdown: %.1f s", seconds);
    }
}
