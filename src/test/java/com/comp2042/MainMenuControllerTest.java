package com.comp2042;

import java.nio.file.Path;
import java.util.List;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class MainMenuControllerTest {
    @TempDir
    Path directory;

    @Test
    void menuWindowCanBeResized() throws Exception {
        onFxThread(() -> {
            ViewManager windows = new ViewManager();
            try {
                windows.initalizeMainMenu();
                assertTrue(windows.getPrimaryStage().isResizable());
                VBox menu = (VBox) windows.getPrimaryStage().getScene().getRoot();
                menu.applyCss();
                var background = menu.getBackground().getImages().getFirst();
                assertTrue(background.getImage().getUrl().endsWith("/jungle-menu.png"));
                assertTrue(background.getSize().isCover());
                ((Button) menu.lookup("#play")).fire();
                ((Button) menu.lookup("#classicMode")).fire();
                menu.applyCss();
                assertSame(background.getImage(), menu.getBackground().getImages().getFirst().getImage());
            } finally {
                windows.getPrimaryStage().close();
                windows.stopMusic();
            }
            return null;
        });
    }

    @Test
    void mainMenuContainsOnlyTheTitleAndThreeOrderedButtons() throws Exception {
        onFxThread(() -> {
            MenuProbe controller = new MenuProbe(new LeaderboardStore(directory.resolve("scores.csv")));
            VBox menu = controller.createMenu();
            new Scene(menu, 550, 400);
            menu.applyCss();
            menu.layout();

            assertEquals("Snake Game", ((Label) menu.lookup("#title")).getText());
            List<Button> buttons = menu.getChildren().stream()
                    .filter(Button.class::isInstance).map(Button.class::cast).toList();
            assertEquals(List.of("Play", "Power-ups: On", "Quit"),
                    buttons.stream().map(Button::getText).toList());
            assertEquals(4, menu.getChildren().size());
            assertTrue(controller.createGame().isPowerUp());
            for (int i = 0; i < buttons.size(); i++) {
                Button button = buttons.get(i);
                assertTrue(button.getStyleClass().contains("wood-frame"));
                assertEquals(7, button.getBorder().getImages().getFirst().getInsets().getTop());
                assertTrue(button.getBoundsInParent().getMinX() >= 0);
                assertTrue(button.getBoundsInParent().getMaxX() <= menu.getWidth());
                assertTrue(button.getBoundsInParent().getMinY() >= 0);
                assertTrue(button.getBoundsInParent().getMaxY() <= menu.getHeight());
                if (i > 0) {
                    assertTrue(buttons.get(i - 1).getBoundsInParent().getMaxY()
                            < button.getBoundsInParent().getMinY());
                }
            }
            return null;
        });
    }

    @Test
    void powerUpButtonTogglesBothTheSettingAndItsTextAndQuitUsesTheExitAction() throws Exception {
        onFxThread(() -> {
            MenuProbe controller = new MenuProbe(new LeaderboardStore(directory.resolve("scores.csv")));
            VBox menu = controller.createMenu();
            new Scene(menu);
            Button powerUps = (Button) menu.lookup("#powerUps");

            powerUps.fire();
            assertEquals("Power-ups: Off", powerUps.getText());
            assertFalse(controller.createGame().isPowerUp());

            powerUps.fire();
            assertEquals("Power-ups: On", powerUps.getText());
            assertTrue(controller.createGame().isPowerUp());

            ((Button) menu.lookup("#quit")).fire();
            assertTrue(controller.quitRequested);
            return null;
        });
    }

    private static final class MenuProbe extends MainMenuController {
        private boolean quitRequested;

        MenuProbe(LeaderboardStore store) {
            super(store);
        }

        @Override
        public void handleQuit() {
            quitRequested = true;
        }
    }
}
