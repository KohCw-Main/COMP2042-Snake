package com.comp2042;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import org.junit.jupiter.api.Test;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class GameModeMenuTest {
    @Test
    void modeSelectionControlsChallengesAndRestoresTheClassicDifficulty() throws Exception {
        onFxThread(() -> {
            MainMenuController controller = new MainMenuController();
            var menu = controller.createMenu();
            new Scene(menu);
            menu.applyCss();
            menu.layout();
            Button mode = (Button) menu.lookup("#gameModeChoice");
            Button difficulty = (Button) menu.lookup("#difficultyChoice");
            Button powerUps = (Button) menu.lookup("#powerUps");

            assertEquals("Mode: Classic", mode.getText());
            assertEquals(GameMode.CLASSIC, controller.createGame().getMode());
            assertTrue(difficulty.isVisible());
            assertTrue(difficulty.isManaged());
            assertEquals('N', controller.createGame().getDifficulty());

            difficulty.fire();

            assertEquals('H', controller.createGame().getDifficulty());
            assertFalse(controller.createGame().getMeteors().isEnabled());

            mode.fire();
            powerUps.fire();

            Game unlimited = controller.createGame();
            assertEquals("Mode: Unlimited", mode.getText());
            assertEquals(GameMode.UNLIMITED, unlimited.getMode());
            assertEquals(1, unlimited.getStage());
            assertEquals(8.5, unlimited.getSpeed());
            assertFalse(unlimited.getMeteors().isEnabled());
            assertFalse(unlimited.isPowerUp());
            assertFalse(difficulty.isVisible());
            assertFalse(difficulty.isManaged());

            mode.fire();

            Game classic = controller.createGame();
            assertEquals(GameMode.CLASSIC, classic.getMode());
            assertEquals('H', classic.getDifficulty());
            assertFalse(classic.getMeteors().isEnabled());
            assertFalse(classic.isPowerUp());
            assertTrue(difficulty.isVisible());
            assertTrue(difficulty.isManaged());
            return null;
        });
    }
}
