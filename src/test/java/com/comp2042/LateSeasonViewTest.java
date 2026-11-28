package com.comp2042;

import java.awt.Point;
import java.util.List;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class LateSeasonViewTest {
    @Test
    void autumnShowsBothKindsOfImpactAndTheSurvivalCountdown() throws Exception {
        onFxThread(() -> {
            Round round = round();
            round.game().beginNextPhase();
            round.game().beginNextPhase();
            AutumnChallenge autumn = round.game().getAutumn();
            redraw(round);
            var before = round.view().gridCanvas.snapshot(null, null).getPixelReader();
            MeteorChallenge firstLeaf = autumn.getLeaves().getFirst();
            double leafImpactTime = firstLeaf.getRemainingSeconds() + firstLeaf.getWarningSeconds();
            // Keep targets on one row so falling sprites cannot cover another target's test pixel.
            Obstacle targetExclusions = new Obstacle(20, 20);
            for (int x = 0; x < 20; x++) {
                for (int y = 1; y < 20; y++) {
                    targetExclusions.getObstacles().add(new Point(x, y));
                }
            }
            autumn.advance(leafImpactTime, targetExclusions, null);
            redraw(round);

            assertTrue(label(round, "phaseProgress").getText().contains("Unlimited / Autumn"));
            assertTrue(label(round, "phaseTimer").getText().contains("Survive: 27.5 s"));
            Point meteor = autumn.getMeteors().getFirst().getTarget();
            Point leaf = firstLeaf.getTarget();
            assertNotEquals(meteor, leaf);
            var pixels = round.view().gridCanvas.snapshot(null, null).getPixelReader();
            assertEquals(Color.web("#f26124"), pixels.getColor(meteor.x * 20 + 3, meteor.y * 20 + 3));
            assertEquals(Color.web("#9a3152"), pixels.getColor(leaf.x * 20 + 3, leaf.y * 20 + 3));
            for (var group : List.of(autumn.getMeteors(), autumn.getLeaves())) {
                var warnings = group.stream()
                        .filter(barrage -> barrage.getPhase() == MeteorChallenge.Phase.WARNING)
                        .map(MeteorChallenge::getTarget)
                        .toList();
                assertFalse(warnings.isEmpty());
                for (Point warning : warnings) {
                    int x = warning.x * 20 + 3;
                    int y = warning.y * 20 + 3;
                    assertNotEquals(before.getColor(x, y), pixels.getColor(x, y));
                }
            }
            return null;
        });
    }

    @Test
    void winterShowsTheRivalAndCoinRaceWhenTheRivalWins() throws Exception {
        onFxThread(() -> {
            Round round = round();
            round.game().beginNextPhase();
            round.game().beginNextPhase();
            round.game().beginNextPhase();
            WinterChallenge winter = round.game().getWinter();
            assertTrue(winter.activate(round.snake(), round.obstacles()));
            redraw(round);

            assertTrue(label(round, "phaseProgress").getText().contains("Unlimited / Winter"));
            assertTrue(label(round, "phaseTimer").getText().contains("Lead by 5 to advance"));
            for (int count = 0; count < WinterChallenge.LOSING_DEFICIT; count++) {
                Point adjacentCoin = winter.getHead();
                adjacentCoin.translate(1, 0);
                assertEquals(WinterChallenge.MoveResult.COLLECTED_COIN,
                        winter.move(adjacentCoin, round.snake(), round.obstacles()));
            }
            redraw(round);
            round.view().gameOver(round.snake());

            assertTrue(label(round, "phaseProgress").getText().contains("You: 0  Rival: 2"));
            assertEquals("RIVAL WINS", round.view().gameOverLabel.getText());
            assertTrue(round.view().gameOverLabel.isVisible());
            Point head = winter.getHead();
            Color headColor = round.view().gridCanvas.snapshot(null, null).getPixelReader()
                    .getColor(head.x * 20 + 10, head.y * 20 + 10);
            assertTrue(headColor.getBlue() > headColor.getGreen());
            assertTrue(headColor.getBrightness() < 0.8);
            return null;
        });
    }

    private record Round(Game game, Snake snake, Coin coin, Obstacle obstacles,
                         GameView view, Scene scene) { }

    private Round round() {
        Game game = new Game(20, 20, true, 'N', GameMode.UNLIMITED);
        Obstacle obstacles = new Obstacle(20, 20);
        Snake snake = game.createSnake(obstacles);
        Coin coin = new Coin(20, 20, snake, obstacles);
        GameView view = new GameView(game);
        Scene scene = new Scene(new StackPane(), 596, 440);
        view.makeScene(scene, snake, coin);
        return new Round(game, snake, coin, obstacles, view, scene);
    }

    private void redraw(Round round) {
        round.view().drawGrid(round.coin(), round.snake(), round.obstacles(), round.view().gc, false, 0);
    }

    private Label label(Round round, String id) {
        return (Label) round.scene().getRoot().lookup("#" + id);
    }
}
