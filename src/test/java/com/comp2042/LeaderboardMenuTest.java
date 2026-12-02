package com.comp2042;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import javafx.event.Event;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class LeaderboardMenuTest {
    @TempDir
    Path directory;

    @Test
    void anUnrenderableDateKeepsItsScoreAndDoesNotHideOtherScores() throws Exception {
        Path file = directory.resolve("scores.csv");
        Files.write(file, List.of("25," + Instant.MAX, "12,2026-01-01T12:00:00Z"));

        onFxThread(() -> {
            VBox menu = new MainMenuController(new LeaderboardStore(file)).createMenu();
            new Scene(menu);
            openUnlimited(menu);
            button(menu, "leaderboard").fire();

            assertEquals(List.of("1", "25", "Date unavailable"), scoreRow(menu, 0));
            List<String> secondScore = scoreRow(menu, 1);
            assertEquals(List.of("2", "12"), secondScore.subList(0, 2));
            assertFalse(secondScore.get(2).isBlank());
            assertNotEquals("Date unavailable", secondScore.get(2));
            return null;
        });
    }

    @Test
    void quittingAnUnlimitedRunSavesItsScoreToTheMenuLeaderboardOnce() throws Exception {
        Path file = directory.resolve("scores.csv");
        onFxThread(() -> {
            ViewManager windows = new ViewManager();
            Stage primary = windows.getPrimaryStage();
            VBox menu = new MainMenuController(new LeaderboardStore(file), windows).createMenu();
            try {
                primary.setScene(new Scene(menu));
                primary.show();
                openUnlimited(menu);
                button(menu, "newGame").fire();

                Stage game = windows.getGameStage();
                press(game.getScene(), KeyCode.LEFT);
                press(game.getScene(), KeyCode.ESCAPE);
                button(game.getScene().getRoot(), "quit").fire();

                assertTrue(primary.isShowing());
                assertFalse(game.isShowing());
                button(menu, "leaderboard").fire();
                assertEquals(List.of("1", "0"), scoreRow(menu, 0).subList(0, 2));
                assertEquals(List.of(0.0), new LeaderboardStore(file).load().stream()
                        .map(LeaderboardStore.Entry::score).toList());
            } finally {
                Stage game = windows.getGameStage();
                if (game != null) {
                    game.close();
                }
                primary.close();
                windows.stopMusic();
            }
            return null;
        });
    }

    private static void openUnlimited(Parent menu) {
        button(menu, "play").fire();
        button(menu, "unlimitedMode").fire();
    }

    private static Button button(Parent root, String id) {
        return assertInstanceOf(Button.class, root.lookup("#" + id));
    }

    private static List<String> scoreRow(Parent menu, int index) {
        VBox scores = assertInstanceOf(VBox.class, menu.lookup("#leaderboardScores"));
        GridPane row = assertInstanceOf(GridPane.class, scores.getChildren().get(index));
        return row.getChildren().stream().map(node -> assertInstanceOf(Label.class, node).getText()).toList();
    }

    private static void press(Scene scene, KeyCode code) {
        Event.fireEvent(scene, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code,
                false, false, false, false));
    }
}
