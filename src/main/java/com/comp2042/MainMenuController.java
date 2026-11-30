package com.comp2042;

import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainMenuController {

    private static final int X_VALUE = 20;
    private static final int Y_VALUE = 20;
    private static final DateTimeFormatter SCORE_DATE = DateTimeFormatter
            .ofPattern("dd MMM yyyy HH:mm").withZone(ZoneId.systemDefault());

    private final LeaderboardStore leaderboard;
    private final ViewManager viewManager;
    private char difficulty = 'N';
    private boolean powerUpsEnabled = true;
    private GameMode mode = GameMode.CLASSIC;
    private VBox menu;
    private Scene gameScene;

    public MainMenuController() {
        this(new LeaderboardStore());
    }

    MainMenuController(LeaderboardStore leaderboard) {
        this(leaderboard, Main.getViewManager());
    }

    MainMenuController(LeaderboardStore leaderboard, ViewManager viewManager) {
        this.leaderboard = leaderboard;
        this.viewManager = viewManager;
    }

    public VBox createMenu() {
        if (menu == null) {
            menu = new VBox(18);
            menu.getStyleClass().add("jungle-menu");
            menu.setAlignment(Pos.CENTER);
            menu.setPadding(new Insets(20));
            menu.setPrefSize(550, 400);
            menu.getStylesheets().add(
                    Main.class.getResource("/resources/views/styling.css").toExternalForm());
        }
        showMainMenu();
        return menu;
    }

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

    private String powerUpText() {
        return "Power-ups: " + (powerUpsEnabled ? "On" : "Off");
    }

    private void showModeSelection() {
        showScreen("Snake Game",
                MainMenuButton.create("classicMode", "Classic mode", this::showClassicMenu),
                MainMenuButton.create("unlimitedMode", "Unlimited mode", this::showUnlimitedMenu),
                MainMenuButton.create("back", "Back", this::showMainMenu));
    }

    private void showClassicMenu() {
        mode = GameMode.CLASSIC;
        showScreen("Classic",
                MainMenuButton.create("easy", "Easy", () -> startClassic('E')),
                MainMenuButton.create("normal", "Normal", () -> startClassic('N')),
                MainMenuButton.create("hard", "Hard", () -> startClassic('H')),
                MainMenuButton.create("back", "Back", this::showModeSelection));
    }

    private void startClassic(char selectedDifficulty) {
        mode = GameMode.CLASSIC;
        difficulty = selectedDifficulty;
        handleStart();
    }

    private void showUnlimitedMenu() {
        mode = GameMode.UNLIMITED;
        showScreen("Unlimited",
                MainMenuButton.create("newGame", "New game", this::handleStart),
                MainMenuButton.create("leaderboard", "Leaderboard", this::showLeaderboard),
                MainMenuButton.create("back", "Back", this::showModeSelection));
    }

    private void showLeaderboard() {
        VBox board = new VBox(5);
        board.getStyleClass().add("leaderboard-board");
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
                            SCORE_DATE.format(entry.playedAt())));
                }
            }
        } catch (IOException failure) {
            scores.getChildren().add(new Label("Scores unavailable"));
        }
        board.getChildren().add(scores);
        showScreen("Leaderboard", board,
                MainMenuButton.create("back", "Back", this::showUnlimitedMenu));
    }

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

    private void showScreen(String heading, Node... content) {
        Label title = new Label(heading);
        title.setId("title");
        menu.getChildren().setAll(title);
        menu.getChildren().addAll(content);
    }

    Game createGame() {
        return new Game(X_VALUE, Y_VALUE, powerUpsEnabled,
                mode == GameMode.CLASSIC ? difficulty : 'N', mode);
    }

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

    public void handleQuit() {
        Platform.exit();
    }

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
        gameScene = new Scene(gamePane, game.getWidth() * game.getMultiplier()
                + GameView.PANEL_GAP + GameView.PANEL_WIDTH,
                game.getHeight() * game.getMultiplier() + GameView.SCORE_HEIGHT);
        gameScene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                controller.handle(event);
            }
        });
        gameScene.setOnKeyPressed(controller::handle);
        gameView.makeScene(gameScene, snek, coin);
        controller.startRound();
    }

    private void returnToModeMenu(GameMode playedMode) {
        switch (playedMode) {
            case CLASSIC -> showClassicMenu();
            case UNLIMITED -> showUnlimitedMenu();
        }
        viewManager.getPrimaryStage().show();
    }

    private void saveUnlimitedScore(double score) {
        try {
            leaderboard.recordScore(score);
        } catch (IOException failure) {
            System.err.println("Unable to save Unlimited score: " + failure.getMessage());
        }
    }

    public ViewManager getViewManager() {
        return viewManager;
    }

    public static int getxValue() {
        return X_VALUE;
    }

    public static int getyValue() {
        return Y_VALUE;
    }
}
