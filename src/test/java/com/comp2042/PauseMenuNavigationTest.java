package com.comp2042;

import java.nio.file.Path;
import java.util.List;

import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class PauseMenuNavigationTest {
    @TempDir
    Path directory;

    @ParameterizedTest
    @EnumSource(GameMode.class)
    void pauseQuitClosesTheGameAndReturnsToItsSubmenu(GameMode mode) throws Exception {
        onFxThread(() -> {
            ViewManager windows = new ViewManager();
            Stage primary = windows.getPrimaryStage();
            LeaderboardStore leaderboard = new LeaderboardStore(directory.resolve("scores.csv"));
            VBox menu = new MainMenuController(leaderboard, windows).createMenu();
            try {
                primary.setScene(new Scene(menu));
                primary.show();
                button(menu, "play").fire();
                boolean classic = mode == GameMode.CLASSIC;
                button(menu, classic ? "classicMode" : "unlimitedMode").fire();
                button(menu, classic ? "easy" : "newGame").fire();

                Stage game = windows.getGameStage();
                assertTrue(game.isShowing());
                assertFalse(primary.isShowing());
                Event.fireEvent(game.getScene(), new KeyEvent(KeyEvent.KEY_PRESSED,
                        "", "", KeyCode.ESCAPE, false, false, false, false));
                Button quit = button(game.getScene().getRoot(), "quit");
                assertEquals("Quit", quit.getText());
                for (Node node = quit; node != null; node = node.getParent()) {
                    assertTrue(node.isVisible(), "Pause Quit should be visible");
                }
                quit.fire();

                assertFalse(game.isShowing());
                assertTrue(primary.isShowing());
                assertSame(menu, primary.getScene().getRoot());
                assertEquals(classic ? "Classic" : "Unlimited", ((Label) menu.lookup("#title")).getText());
                List<String> expected = classic ? List.of("Easy", "Normal", "Hard", "Back")
                        : List.of("New game", "Leaderboard", "Back");
                assertEquals(expected, menu.getChildren().stream()
                        .filter(Button.class::isInstance).map(Button.class::cast).map(Button::getText).toList());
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

    private static Button button(Parent root, String id) {
        return assertInstanceOf(Button.class, root.lookup("#" + id), "Missing button: " + id);
    }
}
