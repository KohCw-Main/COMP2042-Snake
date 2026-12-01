package com.comp2042;

import java.awt.Point;
import java.util.List;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class SummerViewTest {
    private record Round(Game game, Snake snake, Coin coin, Obstacle obstacles,
                         GameView view, Scene scene) { }

    @Test
    void summerUsesItsOwnArtworkAndMovementObjective() throws Exception {
        onFxThread(() -> {
            Round round = round();
            var springColor = round.view().gridCanvas.snapshot(null, null)
                    .getPixelReader().getColor(200, 100);

            enterSummer(round);

            var summerColor = round.view().gridCanvas.snapshot(null, null)
                    .getPixelReader().getColor(200, 100);
            assertNotEquals(springColor, summerColor);
            assertTrue(label(round, "phaseProgress").getText().contains("Unlimited / Summer"));
            assertTrue(label(round, "phaseProgress").getText().contains("Moves: 0 / 200"));
            assertEquals("Obstacles in\n3.0 s", label(round, "phaseTimer").getText());
            assertFalse(allText(round.scene().getRoot()).contains("Collect a coin"));
            assertTrue(allText(round.scene().getRoot()).contains("Break clears blocks\non contact"));
            assertFalse(allText(round.scene().getRoot()).contains("Spring bonus"));
            assertEquals(6.5, round.game().getSpeed());
            return null;
        });
    }

    @Test
    void sidebarFollowsPreviewMovementAndDynamicBreakVisibility() throws Exception {
        onFxThread(() -> {
            Round round = round();
            Node breakRow = round.scene().getRoot().lookup("#breakRow");
            assertFalse(breakRow.isVisible());
            assertFalse(breakRow.isManaged());
            enterSummer(round);
            assertTrue(breakRow.isVisible());
            assertTrue(breakRow.isManaged());

            round.view().refreshStatus();
            assertEquals("Obstacles in\n3.0 s", label(round, "phaseTimer").getText());
            round.game().getSummer().recordMove();
            round.game().getSummer().advance(SummerChallenge.PREVIEW_SECONDS);
            round.view().refreshStatus();
            assertTrue(label(round, "phaseProgress").getText().contains("Moves: 1 / 200"));
            assertEquals("Dodge the blocks", label(round, "phaseTimer").getText());

            round.game().resetScore();
            redraw(round);
            assertTrue(label(round, "phaseProgress").getText().contains("Unlimited / Spring"));
            assertFalse(breakRow.isVisible());
            assertFalse(breakRow.isManaged());
            assertEquals("Collect a coin\nto begin", label(round, "phaseTimer").getText());
            return null;
        });
    }

    @Test
    void warningIsTranslucentUntilPlacedAndAppearsBelowTheSnake() throws Exception {
        onFxThread(() -> {
            Round round = round();
            round.game().beginNextPhase();
            assertEquals(Season.SUMMER, round.game().getSeason());
            round.game().getSummer().reset();
            redraw(round);
            var original = round.view().gridCanvas.snapshot(null, null).getPixelReader();
            Color clearCell = original.getColor(70, 70);
            Color headPixel = original.getColor(210, 210);
            Point planned = new Point(3, 3);
            round.game().getSummer().activate("Test layout", List.of(planned, round.snake().getHead()));

            redraw(round);

            var warned = round.view().gridCanvas.snapshot(null, null).getPixelReader();
            assertNotEquals(clearCell, warned.getColor(70, 70));
            assertNotEquals(Color.BLACK, warned.getColor(70, 70));
            assertEquals(headPixel, warned.getColor(210, 210), "Snake must be drawn above the warning");
            assertTrue(round.obstacles().getObstacles().isEmpty());
            assertEquals(1, round.view().gc.getTransform().getMxx(), 1e-9);
            assertEquals(1, round.view().gc.getTransform().getMyy(), 1e-9);

            round.game().getSummer().advance(SummerChallenge.PREVIEW_SECONDS);
            redraw(round);
            assertNotEquals(Color.BLACK, round.view().gridCanvas.snapshot(null, null)
                    .getPixelReader().getColor(70, 70), "An unplaced cell stays a warning");
            round.obstacles().getObstacles().add(planned);
            round.game().getSummer().markPlaced(List.of(planned));
            redraw(round);
            assertEquals(Color.BLACK, round.view().gridCanvas.snapshot(null, null)
                    .getPixelReader().getColor(70, 70));
            return null;
        });
    }

    @Test
    void expiredSpringStateCannotShowTimeUpDuringSummer() throws Exception {
        onFxThread(() -> {
            Round round = round();
            enterSummer(round);
            round.game().getSpring().collectCoin();
            round.game().getSpring().advance(SpringChallenge.COIN_SECONDS, 0);

            round.view().gameOver(round.snake());

            assertEquals("GAME OVER", round.view().gameOverLabel.getText());
            assertFalse(round.view().gameOverLabel.isVisible());
            return null;
        });
    }

    @Test
    void fivePowerupRowsAndSummerProgressFitAtBothSizes() throws Exception {
        onFxThread(() -> {
            Round round = round();
            enterSummer(round);
            for (double scale : new double[]{1, 2}) {
                Pane root = (Pane) round.scene().getRoot();
                root.resize(GameView.preferredWidth(round.game()) * scale,
                        GameView.preferredHeight(round.game()) * scale);
                redraw(round);
                assertEquals(400 * scale, round.view().gridCanvas.getWidth(), .01);
                assertEquals(400 * scale, round.view().gridCanvas.getHeight(), .01);
                Region panel = (Region) root.lookup("#powerUpPanel");
                assertTrue(panel.getBoundsInParent().getMaxX() <= root.getWidth() + .01);
                assertTrue(panel.getBoundsInParent().getMaxY() <= root.getHeight() + .01);
                assertTrue(round.view().scoreLabel.getBoundsInParent().getMaxY() <= root.getHeight() + .01);
                assertChildrenFit(panel, panel);
            }
            return null;
        });
    }

    private Round round() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = game.createSnake(obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles) {
            @Override public Point getPos() { return new Point(2, 2); }
        };
        GameView view = new GameView(game);
        Scene scene = new Scene(new StackPane(), GameView.preferredWidth(game), GameView.preferredHeight(game));
        view.makeScene(scene, snake, coin);
        Round round = new Round(game, snake, coin, obstacles, view, scene);
        redraw(round);
        return round;
    }

    private void enterSummer(Round round) {
        round.game().beginNextPhase();
        assertEquals(Season.SUMMER, round.game().getSeason());
        round.game().getSummer().activate("Test layout", List.of(new Point(3, 3)));
        redraw(round);
    }

    private void redraw(Round round) {
        round.view().drawGrid(round.coin(), round.snake(), round.obstacles(), round.view().gc, false, 0);
        round.scene().getRoot().applyCss();
        round.scene().getRoot().layout();
    }

    private Label label(Round round, String id) {
        return (Label) round.scene().getRoot().lookup("#" + id);
    }

    private String allText(Node node) {
        if (node instanceof Label label) return label.getText();
        if (node instanceof Parent parent) {
            return parent.getChildrenUnmodifiable().stream().map(this::allText)
                    .reduce("", (left, right) -> left + " " + right);
        }
        return "";
    }

    private void assertChildrenFit(Parent parent, Region panel) {
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (!child.isManaged() || !child.isVisible()) continue;
            var bounds = panel.sceneToLocal(child.localToScene(child.getBoundsInLocal()));
            assertTrue(bounds.getMinX() >= -.5 && bounds.getMinY() >= -.5
                    && bounds.getMaxX() <= panel.getWidth() + .5
                    && bounds.getMaxY() <= panel.getHeight() + .5,
                    () -> "Clipped Summer sidebar node: " + child.getClass().getSimpleName() + " " + bounds);
            if (child instanceof Parent nested) assertChildrenFit(nested, panel);
        }
    }
}
