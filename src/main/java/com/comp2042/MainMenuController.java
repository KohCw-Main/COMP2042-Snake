package com.comp2042;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Builds the menu screens, starts games, and connects Unlimited runs to the leaderboard. */
public class MainMenuController {

    /** Board width in cells. */
    private static final int X_VALUE = 20;
    /** Board height in cells. */
    private static final int Y_VALUE = 20;
    /** Local date and time format for leaderboard entries. */
    private static final DateTimeFormatter SCORE_DATE = DateTimeFormatter
            .ofPattern("dd MMM yyyy HH:mm").withZone(ZoneId.systemDefault());

    /** Store used to read and record Unlimited scores. */
    private final LeaderboardStore leaderboard;
    /** Manager for the menu and game windows. */
    private final ViewManager viewManager;
    /** Selected Classic difficulty. */
    private char difficulty = 'N';
    /** Whether the next game can spawn power-ups. */
    private boolean powerUpsEnabled = true;
    /** Mode selected for the next game. */
    private GameMode mode = GameMode.CLASSIC;
    /** Root shared by the main menu and its submenus. */
    private VBox menu;
    /** Open help overlay, if any. */
    private ModeGuide guideOverlay;
    /** Scene for the most recently prepared game. */
    private Scene gameScene;

    /** Creates a controller with the default leaderboard store and window manager. */
    public MainMenuController() {
        this(new LeaderboardStore());
    }

    /**
     * Creates a controller using the application's window manager.
     *
     * @param leaderboard store for Unlimited scores
     */
    MainMenuController(LeaderboardStore leaderboard) {
        this(leaderboard, Main.getViewManager());
    }

    /**
     * Creates a controller with the supplied score store and window manager.
     *
     * @param leaderboard store for Unlimited scores
     * @param viewManager manager that provides the menu and game windows
     */
    MainMenuController(LeaderboardStore leaderboard, ViewManager viewManager) {
        this.leaderboard = leaderboard;
        this.viewManager = viewManager;
    }

    /**
     * Creates or resets the menu root to the main screen.
     *
     * @return the menu root
     */
    public VBox createMenu() {
        if (menu == null) {
            menu = new VBox(18) {
                /** {@inheritDoc} */
                @Override
                protected void layoutChildren() {
                    super.layoutChildren();
                    if (guideOverlay != null) {
                        guideOverlay.resizeRelocate(0, 0, getWidth(), getHeight());
                    }
                }
            };
            menu.getStyleClass().add("jungle-menu");
            menu.setAlignment(Pos.CENTER);
            menu.setPadding(new Insets(20));
            menu.setPrefSize(550, 400);
            menu.getStylesheets().add(Main.gameStylesheet());
        }
        showMainMenu();
        return menu;
    }

    /** Displays Play, the power-up toggle, and Quit. */
    private void showMainMenu() {
        Button powerUps = MainMenuButton.create("powerUps", powerUpText(), () -> { });
        powerUps.setOnAction(event -> {
            powerUpsEnabled = !powerUpsEnabled;
            powerUps.setText(powerUpText());
        });
        showScreen("Snake Game",
                MainMenuButton.create("play", "Play", this::showModeSelection),
                powerUps,
                MainMenuButton.create("quit", "Quit", this::handleQuit));
    }

    /**
     * Formats the power-up toggle label.
     *
     * @return button text showing whether power-ups are enabled
     */
    private String powerUpText() {
        return "Power-ups: " + (powerUpsEnabled ? "On" : "Off");
    }

    /** Displays the Classic and Unlimited options. */
    private void showModeSelection() {
        showScreen("Snake Game",
                MainMenuButton.create("classicMode", "Classic mode", this::showClassicMenu),
                MainMenuButton.create("unlimitedMode", "Unlimited mode", this::showUnlimitedMenu),
                MainMenuButton.create("back", "Back", this::showMainMenu));
    }

    /** Selects Classic mode and displays its difficulty options. */
    private void showClassicMenu() {
        mode = GameMode.CLASSIC;
        showModeScreen("Classic",
                MainMenuButton.create("easy", "Easy", () -> startClassic('E')),
                MainMenuButton.create("normal", "Normal", () -> startClassic('N')),
                MainMenuButton.create("hard", "Hard", () -> startClassic('H')),
                MainMenuButton.create("back", "Back", this::showModeSelection));
    }

    /**
     * Starts a Classic game at the selected difficulty.
     *
     * @param selectedDifficulty Easy ({@code E}), Normal ({@code N}), or Hard ({@code H})
     */
    private void startClassic(char selectedDifficulty) {
        mode = GameMode.CLASSIC;
        difficulty = selectedDifficulty;
        handleStart();
    }

    /** Selects Unlimited mode and displays its game and leaderboard options. */
    private void showUnlimitedMenu() {
        mode = GameMode.UNLIMITED;
        showModeScreen("Unlimited",
                MainMenuButton.create("newGame", "New game", this::handleStart),
                MainMenuButton.create("leaderboard", "Leaderboard", this::showLeaderboard),
                MainMenuButton.create("back", "Back", this::showModeSelection));
    }

    /** Displays the highest Unlimited scores or a message when no scores can be displayed. */
    private void showLeaderboard() {
        VBox board = new VBox(5);
        board.getStyleClass().addAll("leaderboard-board", "wood-frame");
        board.setAlignment(Pos.CENTER);
        board.setMaxWidth(408);
        board.setMinWidth(0);
        board.setMinHeight(72);

        VBox scores = new VBox(1);
        scores.setId("leaderboardScores");
        scores.setAlignment(Pos.CENTER);
        try {
            var entries = leaderboard.load();
            if (entries.isEmpty()) {
                Label empty = new Label("No scores yet");
                empty.setId("leaderboardEmpty");
                scores.getChildren().add(empty);
            } else {
                GridPane headings = leaderboardRow("Rank", "Score", "Date");
                headings.getStyleClass().add("leaderboard-headings");
                board.getChildren().add(headings);
                for (int i = 0; i < entries.size(); i++) {
                    var entry = entries.get(i);
                    scores.getChildren().add(leaderboardRow(Integer.toString(i + 1), entry.scoreText(),
                            formatScoreDate(entry.playedAt())));
                }
            }
        } catch (IOException failure) {
            scores.getChildren().add(new Label("Scores unavailable"));
        }
        board.getChildren().add(scores);
        showScreen("Leaderboard", board,
                MainMenuButton.create("back", "Back", this::showUnlimitedMenu));
    }

    /**
     * Formats a leaderboard date in the player's time zone.
     *
     * @param timestamp when the run was recorded
     * @return the formatted date, or a fallback for an unrepresentable date
     */
    private static String formatScoreDate(Instant timestamp) {
        try {
            return SCORE_DATE.format(timestamp);
        } catch (DateTimeException invalidDate) {
            return "Date unavailable";
        }
    }

    /**
     * Creates a leaderboard row with consistently sized columns.
     *
     * @param rank rank label
     * @param score score label
     * @param date date label
     * @return the row containing the three labels
     */
    private GridPane leaderboardRow(String rank, String score, String date) {
        GridPane row = new GridPane();
        for (int percent : new int[]{17, 31, 52}) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(percent);
            row.getColumnConstraints().add(column);
        }
        Label dateLabel = new Label(date);
        dateLabel.getStyleClass().add("leaderboard-date");
        row.addRow(0, new Label(rank), new Label(score), dateLabel);
        return row;
    }

    /**
     * Displays a menu screen with a text heading.
     *
     * @param heading screen title
     * @param content child nodes displayed below the title
     */
    private void showScreen(String heading, Node... content) {
        showScreen(title(heading), content);
    }

    /**
     * Displays the current mode's options and guide control.
     *
     * @param heading mode title
     * @param content child nodes displayed below the title
     */
    private void showModeScreen(String heading, Node... content) {
        GameMode guideMode = mode;
        Button help = new Button("?");
        help.setId("modeHelp");
        help.getStyleClass().addAll("mode-help-button", "wood-frame");
        help.setAccessibleText("Show " + heading + " guide");
        help.setTooltip(new Tooltip(help.getAccessibleText()));
        help.setOnAction(event -> showGuide(heading + " guide", guideMode, help));
        HBox header = new HBox(10, title(heading), help);
        header.setAlignment(Pos.CENTER);
        showScreen(header, content);
    }

    /**
     * Creates a title label styled by the menu stylesheet.
     *
     * @param heading text to display
     * @return the configured title label
     */
    private static Label title(String heading) {
        Label title = new Label(heading);
        title.setId("title");
        return title;
    }

    /**
     * Replaces the current menu content with the supplied screen.
     *
     * @param heading heading node for the screen
     * @param content child nodes displayed below the heading
     */
    private void showScreen(Node heading, Node... content) {
        guideOverlay = null;
        menu.getChildren().setAll(heading);
        menu.getChildren().addAll(content);
    }

    /**
     * Opens a mode guide and restores focus to the help button when it closes.
     *
     * @param heading guide title
     * @param guideMode mode whose instructions to display
     * @param help button that opened the guide
     */
    private void showGuide(String heading, GameMode guideMode, Button help) {
        if (guideOverlay != null) {
            return;
        }
        List<Node> activeControls = menu.getChildren().stream().filter(node -> !node.isDisable()).toList();
        guideOverlay = new ModeGuide(heading, guideMode, () -> {
            menu.getChildren().remove(guideOverlay);
            guideOverlay = null;
            activeControls.forEach(node -> node.setDisable(false));
            help.requestFocus();
        });
        activeControls.forEach(node -> node.setDisable(true));
        guideOverlay.setManaged(false);
        menu.getChildren().add(guideOverlay);
        guideOverlay.resizeRelocate(0, 0, menu.getWidth(), menu.getHeight());
        guideOverlay.focusClose();
    }

    /**
     * Builds a fresh game model from the selected menu options.
     *
     * @return the configured game model
     */
    Game createGame() {
        return new Game(X_VALUE, Y_VALUE, powerUpsEnabled,
                mode == GameMode.CLASSIC ? difficulty : 'N', mode);
    }

    /** Opens the selected game, hides the main menu, and switches the soundtrack. */
    public void handleStart() {
        viewManager.initGameStage();
        Stage gameStage = viewManager.getGameStage();
        Game game = createGame();
        launchSnake(gameStage, game);
        gameStage.setScene(gameScene);
        gameStage.show();
        viewManager.getPrimaryStage().hide();
        viewManager.playGameMusic(gameStage, game);
    }

    /** Requests application shutdown through JavaFX. */
    public void handleQuit() {
        Platform.exit();
    }

    /**
     * Sets up the game scene, input, and initial board.
     *
     * @param gameStage window that will host the game
     * @param game game model for the new round
     */
    private void launchSnake(Stage gameStage, Game game) {
        Obstacle obstacle = new Obstacle(game.getWidth(), game.getHeight());
        Snake snek = game.createSnake(obstacle);
        Coin coin = new Coin(game.getWidth(), game.getHeight(), snek, obstacle);
        GameView gameView = new GameView(game);
        GameController controller = new GameController(snek, coin, game, gameView,
                obstacle, gameStage, this::saveUnlimitedScore,
                state -> viewManager.playGameMusic(gameStage, state),
                () -> returnToModeMenu(game.getMode()));

        StackPane gamePane = new StackPane();
        gameScene = new Scene(gamePane, GameView.preferredWidth(game), GameView.preferredHeight(game));
        gameScene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                controller.handle(event);
            }
        });
        gameScene.setOnKeyPressed(controller::handle);
        gameView.makeScene(gameScene, snek, coin);
        controller.startRound();
    }

    /**
     * Shows the menu for the mode just played.
     *
     * @param playedMode mode whose menu to restore
     */
    private void returnToModeMenu(GameMode playedMode) {
        switch (playedMode) {
            case CLASSIC -> showClassicMenu();
            case UNLIMITED -> showUnlimitedMenu();
        }
        viewManager.getPrimaryStage().show();
    }

    /**
     * Records a completed Unlimited run in the leaderboard.
     *
     * @param score score earned by the player
     */
    private void saveUnlimitedScore(double score) {
        try {
            leaderboard.recordScore(score);
        } catch (IOException failure) {
            System.err.println("Unable to save Unlimited score: " + failure.getMessage());
        }
    }

    /**
     * Returns the window manager used by this controller.
     *
     * @return the window manager
     */
    public ViewManager getViewManager() {
        return viewManager;
    }

    /**
     * Returns the board width.
     *
     * @return board width in cells
     */
    public static int getxValue() {
        return X_VALUE;
    }

    /**
     * Returns the board height.
     *
     * @return board height in cells
     */
    public static int getyValue() {
        return Y_VALUE;
    }
}
