package com.comp2042;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.comp2042.FxTestSupport.onFxThread;
import static org.junit.jupiter.api.Assertions.*;

class GameModeMenuTest {
    @TempDir
    Path directory;

    @Test
    void playOpensTheModeScreenAndBackReturnsToTheCleanMainMenu() throws Exception {
        onFxThread(() -> {
            MenuProbe controller = controller();
            VBox menu = menu(controller);

            click(menu, "play");
            assertButtons(menu, "Classic mode", "Unlimited mode", "Back");
            assertEquals(1, menu.getChildren().stream().filter(Label.class::isInstance).count());

            click(menu, "back");
            assertEquals("Snake Game", title(menu).getText());
            assertButtons(menu, "Play", "Power-ups: On", "Quit");
            assertTrue(controller.launches.isEmpty());
            return null;
        });
    }

    @Test
    void classicShowsThreeDifficultyButtonsAndEachStartsTheSelectedGame() throws Exception {
        onFxThread(() -> {
            MenuProbe controller = controller();
            VBox menu = menu(controller);
            Font mainTitleFont = title(menu).getFont();
            var mainTitleColor = title(menu).getTextFill();
            click(menu, "play");
            click(menu, "classicMode");

            assertEquals("Classic", title(menu).getText());
            assertEquals(mainTitleFont, title(menu).getFont());
            assertEquals(mainTitleColor, title(menu).getTextFill());
            assertButtons(menu, "Easy", "Normal", "Hard", "Back");
            assertEquals(5, menu.getChildren().size());

            String[] ids = {"easy", "normal", "hard"};
            char[] difficulties = {'E', 'N', 'H'};
            for (int i = 0; i < ids.length; i++) {
                click(menu, ids[i]);
                Game game = controller.launches.get(i);
                assertEquals(GameMode.CLASSIC, game.getMode());
                assertEquals(difficulties[i], game.getDifficulty());
                assertEquals(i == 2 ? 10.4 : 6.8, game.getSpeed());
                assertEquals(i == 0, game.isNoBorder());
                assertTrue(game.isPowerUp());
                assertFalse(game.areObstaclesEnabled());
                assertFalse(game.getMeteors().isEnabled());
            }

            click(menu, "back");
            assertButtons(menu, "Classic mode", "Unlimited mode", "Back");
            return null;
        });
    }

    @Test
    void unlimitedShowsItsOwnActionsAndStartsAnUnlimitedGame() throws Exception {
        onFxThread(() -> {
            MenuProbe controller = controller();
            VBox menu = menu(controller);
            Font mainTitleFont = title(menu).getFont();
            var mainTitleColor = title(menu).getTextFill();
            click(menu, "play");
            click(menu, "unlimitedMode");

            assertEquals("Unlimited", title(menu).getText());
            assertEquals(mainTitleFont, title(menu).getFont());
            assertEquals(mainTitleColor, title(menu).getTextFill());
            assertButtons(menu, "New game", "Leaderboard", "Back");
            assertEquals(4, menu.getChildren().size());

            click(menu, "newGame");
            assertEquals(1, controller.launches.size());
            Game game = controller.launches.getFirst();
            assertEquals(GameMode.UNLIMITED, game.getMode());
            assertEquals(1, game.getStage());
            assertEquals(8.5, game.getSpeed());
            assertFalse(game.areObstaclesEnabled());
            assertFalse(game.getMeteors().isEnabled());

            click(menu, "back");
            assertButtons(menu, "Classic mode", "Unlimited mode", "Back");
            return null;
        });
    }

    @Test
    void powerUpSettingSurvivesNavigationAndAppliesToBothModes() throws Exception {
        onFxThread(() -> {
            MenuProbe controller = controller();
            VBox menu = menu(controller);
            click(menu, "powerUps");
            click(menu, "play");
            click(menu, "classicMode");
            click(menu, "hard");
            assertFalse(controller.launches.getLast().isPowerUp());

            click(menu, "back");
            click(menu, "unlimitedMode");
            click(menu, "newGame");
            assertEquals(GameMode.UNLIMITED, controller.launches.getLast().getMode());
            assertFalse(controller.launches.getLast().isPowerUp());

            click(menu, "back");
            click(menu, "back");
            assertEquals("Power-ups: Off", ((Button) menu.lookup("#powerUps")).getText());
            click(menu, "powerUps");
            click(menu, "play");
            click(menu, "classicMode");
            click(menu, "easy");
            assertTrue(controller.launches.getLast().isPowerUp());
            return null;
        });
    }

    @Test
    void leaderboardReadsTheSavedTopTenAndBackReturnsToUnlimited() throws Exception {
        LeaderboardStore store = new LeaderboardStore(directory.resolve("scores.csv"));
        for (int i = 1; i <= 12; i++) {
            store.recordScore(i * 100 + 0.5);
        }
        onFxThread(() -> {
            MenuProbe controller = new MenuProbe(new LeaderboardStore(directory.resolve("scores.csv")));
            VBox menu = menu(controller);
            click(menu, "play");
            click(menu, "unlimitedMode");
            click(menu, "leaderboard");

            assertEquals("Leaderboard", title(menu).getText());
            VBox scores = (VBox) menu.lookup("#leaderboardScores");
            assertNotNull(scores);
            assertEquals(10, scores.getChildren().size());
            assertTrue(text(scores.getChildren().getFirst()).contains("1200.5"));
            assertTrue(text(scores.getChildren().getLast()).contains("300.5"));
            assertTrue(controller.launches.isEmpty());

            click(menu, "back");
            assertEquals("Unlimited", title(menu).getText());
            assertButtons(menu, "New game", "Leaderboard", "Back");
            return null;
        });
    }

    private MenuProbe controller() {
        return new MenuProbe(new LeaderboardStore(directory.resolve("scores.csv")));
    }

    private static VBox menu(MainMenuController controller) {
        VBox menu = controller.createMenu();
        new Scene(menu, 550, 400);
        menu.applyCss();
        menu.layout();
        return menu;
    }

    private static void click(VBox menu, String id) {
        Button button = (Button) menu.lookup("#" + id);
        assertNotNull(button, "Missing button: " + id);
        button.fire();
        menu.applyCss();
        menu.layout();
    }

    private static Label title(VBox menu) {
        return (Label) menu.lookup("#title");
    }

    private static void assertButtons(VBox menu, String... expected) {
        assertEquals(List.of(expected), menu.getChildren().stream()
                .filter(Button.class::isInstance).map(Button.class::cast).map(Button::getText).toList());
    }

    private static String text(Node node) {
        if (node instanceof Label label) {
            return label.getText();
        }
        if (node instanceof Parent parent) {
            return parent.getChildrenUnmodifiable().stream()
                    .map(GameModeMenuTest::text).reduce("", (left, right) -> left + " " + right);
        }
        return "";
    }

    private static final class MenuProbe extends MainMenuController {
        private final List<Game> launches = new ArrayList<>();

        MenuProbe(LeaderboardStore store) {
            super(store);
        }

        @Override
        public void handleStart() {
            launches.add(createGame());
        }
    }
}
