package com.comp2042;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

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

    @ParameterizedTest
    @EnumSource(GameMode.class)
    void helpOpensTheModeGuideAndBothCloseActionsRestoreTheSubmenu(GameMode mode) throws Exception {
        onFxThread(() -> {
            MenuProbe controller = controller();
            VBox menu = menu(controller);
            boolean classic = mode == GameMode.CLASSIC;
            String modeTitle = classic ? "Classic" : "Unlimited";
            String startId = classic ? "easy" : "newGame";
            List<String> actionIds = classic ? List.of("easy", "normal", "hard", "back")
                    : List.of("newGame", "leaderboard", "back");
            assertNull(menu.lookup("#modeHelp"));
            click(menu, "play");
            assertNull(menu.lookup("#modeHelp"));
            click(menu, classic ? "classicMode" : "unlimitedMode");

            Label heading = title(menu);
            assertEquals(modeTitle, heading.getText());
            Button help = assertInstanceOf(Button.class, menu.lookup("#modeHelp"));
            HBox headingRow = assertInstanceOf(HBox.class, heading.getParent());
            assertSame(headingRow, help.getParent());
            assertNull(menu.lookup("#modeGuide"));
            List<Button> actions = actionIds.stream()
                    .map(id -> assertInstanceOf(Button.class, menu.lookup("#" + id))).toList();

            click(menu, "modeHelp");

            Region guide = assertInstanceOf(Region.class, menu.lookup("#modeGuide"));
            assertTrue(guide.isVisible());
            Node card = guide.lookup("#modeGuideCard");
            assertNotNull(card);
            Label rules = assertInstanceOf(Label.class, menu.lookup("#modeGuideText"));
            String rulesPath = classic ? "/resources/guides/classic.txt" : "/resources/guides/unlimited.txt";
            try (var guideFile = getClass().getResourceAsStream(rulesPath)) {
                assertNotNull(guideFile);
                String expected = new String(guideFile.readAllBytes(), StandardCharsets.UTF_8).strip();
                assertFalse(expected.isBlank());
                assertEquals(expected, rules.getText());
            }
            assertEquals(help.getFont().getFamily(), rules.getFont().getFamily());
            menu.resize(424, 380);
            menu.layout();
            guide.layout();
            assertEquals(menu.getWidth(), guide.getWidth(), .01);
            assertEquals(menu.getHeight(), guide.getHeight(), .01);
            var cardBounds = card.localToParent(card.getLayoutBounds());
            assertTrue(cardBounds.getMinX() >= 0 && cardBounds.getMaxX() <= guide.getWidth(), cardBounds::toString);
            assertTrue(cardBounds.getMinY() >= 0 && cardBounds.getMaxY() <= guide.getHeight(), cardBounds::toString);
            assertTrue(actions.stream().allMatch(Button::isDisabled));
            click(menu, startId);
            click(menu, "back");
            assertTrue(controller.launches.isEmpty());
            assertSame(guide, menu.lookup("#modeGuide"));

            Event.fireEvent(guide, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE,
                    false, false, false, false));

            assertNull(menu.lookup("#modeGuide"));
            assertSame(heading, title(menu));
            assertTrue(actions.stream().noneMatch(Button::isDisabled));

            click(menu, "modeHelp");
            click(menu, "closeGuide");

            assertNull(menu.lookup("#modeGuide"));
            assertEquals(modeTitle, title(menu).getText());
            assertSame(heading, title(menu));
            assertTrue(actions.stream().noneMatch(Button::isDisabled));
            assertTrue(controller.launches.isEmpty());
            click(menu, startId);
            assertEquals(List.of(mode), controller.launches.stream().map(Game::getMode).toList());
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
    void leaderboardShowsAllTenScoresAndReloadsThemOnReopening() throws Exception {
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
            VBox scores = assertInstanceOf(VBox.class, menu.lookup("#leaderboardScores"));
            assertEquals(10, scores.getChildren().size());
            assertEquals("1", scoreCells(scores.getChildren().getFirst()).getFirst().getText());
            assertEquals("1200.5", scoreCells(scores.getChildren().getFirst()).get(1).getText());
            assertEquals("300.5", scoreCells(scores.getChildren().getLast()).get(1).getText());
            assertEquals("SF Pixelate", scoreCells(scores.getChildren().getLast()).get(1).getFont().getFamily());
            assertTrue(menu.lookupAll(".scroll-pane").isEmpty());
            VBox board = assertInstanceOf(VBox.class, scores.getParent());
            assertTrue(board.getStyleClass().contains("wood-frame"));
            assertFalse(board.getBackground().getFills().isEmpty());
            assertEquals(9, board.getBorder().getImages().getFirst().getInsets().getTop());
            assertTrue(controller.launches.isEmpty());

            menu.resize(424, 380);
            menu.layout();
            for (Node child : menu.getChildren()) {
                assertTrue(child.getBoundsInParent().getMinY() >= 0);
                assertTrue(child.getBoundsInParent().getMaxY() <= menu.getHeight());
            }

            click(menu, "back");
            assertEquals("Unlimited", title(menu).getText());
            assertButtons(menu, "New game", "Leaderboard", "Back");

            store.recordScore(1900.75);
            click(menu, "leaderboard");
            VBox updatedScores = assertInstanceOf(VBox.class, menu.lookup("#leaderboardScores"));
            assertEquals(10, updatedScores.getChildren().size());
            assertEquals("1900.75", scoreCells(updatedScores.getChildren().getFirst()).get(1).getText());
            assertEquals("400.5", scoreCells(updatedScores.getChildren().getLast()).get(1).getText());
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

    private static List<Label> scoreCells(Node row) {
        return assertInstanceOf(GridPane.class, row).getChildren().stream()
                .map(node -> assertInstanceOf(Label.class, node)).toList();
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
