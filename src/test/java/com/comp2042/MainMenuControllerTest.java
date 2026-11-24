package com.comp2042;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class MainMenuControllerTest {
    @Test
    void menuWindowCanBeResized() throws Exception {
        onFxThread(() -> {
            ViewManager windows = new ViewManager();
            try {
                windows.initalizeMainMenu();
                assertTrue(windows.getPrimaryStage().isResizable());
            } finally {
                windows.getPrimaryStage().close();
            }
            return null;
        });
    }

    @Test
    void appliesMenuDefaultsAndAllDifficultyAndPowerUpSelections() throws Exception {
        onFxThread(() -> {
            MainMenuController controller = new MainMenuController();
            var menu = controller.createMenu();
            new Scene(menu);
            menu.applyCss();
            menu.layout();
            Button difficulty = (Button) menu.lookup("#difficultyChoice");
            Button powerUps = (Button) menu.lookup("#powerUps");

            assertEquals("Difficulty: Normal", difficulty.getText());
            assertTrue(controller.createGame().isPowerUp());

            for (String choice : new String[]{"Normal", "Hard", "Easy"}) {
                assertEquals("Difficulty: " + choice, difficulty.getText());
                for (boolean enabled : new boolean[]{true, false}) {
                    Game game = controller.createGame();
                    assertEquals(choice.equals("Easy"), game.isNoBorder());
                    assertEquals(choice.equals("Hard") ? 10.4 : 6.8, game.getSpeed());
                    assertEquals(enabled, game.isPowerUp());
                    powerUps.fire();
                }
                difficulty.fire();
            }
            assertEquals("Difficulty: Normal", difficulty.getText());
            assertEquals("Power-ups: On", powerUps.getText());
            assertTrue(difficulty.getBoundsInParent().getMaxY()
                    < powerUps.getBoundsInParent().getMinY());
            return null;
        });
    }
}
