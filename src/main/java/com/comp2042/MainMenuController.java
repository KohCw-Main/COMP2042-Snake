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
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainMenuController {

    private static final int X_VALUE = 20;
    private static final int Y_VALUE = 20;
    private static final DateTimeFormatter SCORE_DATE = DateTimeFormatter
            .ofPattern("dd MMM yyyy HH:mm").withZone(ZoneId.systemDefault());

    private final LeaderboardStore leaderboard;
    private final ViewManager viewManager = Main.getViewManager();
    private char difficulty = 'N';
    private boolean powerUpsEnabled = true;
    private GameMode mode = GameMode.CLASSIC;
    private VBox menu;
    private Scene gameScene;

    public MainMenuController() {
        this(new LeaderboardStore());
    }

    MainMenuController(LeaderboardStore leaderboard) {
        this.leaderboard = leaderboard;
    }

    public VBox createMenu() {
        if (menu == null) {
            menu = new VBox(18);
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
        Button powerUps = menuButton("powerUps", powerUpText(), () -> { });
        powerUps.setOnAction(event -> {
            powerUpsEnabled = !powerUpsEnabled;
            powerUps.setText(powerUpText());
        });
        showScreen("Snake Game",
                menuButton("play", "Play", this::showModeSelection),
                powerUps,
                menuButton("quit", "Quit", this::handleQuit));
    }

    private String powerUpText() {
        return "Power-ups: " + (powerUpsEnabled ? "On" : "Off");
    }

    private void showModeSelection() {
        showScreen("Snake Game",
                menuButton("classicMode", "Classic mode", this::showClassicMenu),
                menuButton("unlimitedMode", "Unlimited mode", this::showUnlimitedMenu),
                menuButton("back", "Back", this::showMainMenu));
    }

    private void showClassicMenu() {
        mode = GameMode.CLASSIC;
        showScreen("Classic",
                menuButton("easy", "Easy", () -> startClassic('E')),
                menuButton("normal", "Normal", () -> startClassic('N')),
                menuButton("hard", "Hard", () -> startClassic('H')),
                menuButton("back", "Back", this::showModeSelection));
    }

    private void startClassic(char selectedDifficulty) {
        mode = GameMode.CLASSIC;
        difficulty = selectedDifficulty;
        handleStart();
    }

    private void showUnlimitedMenu() {
        mode = GameMode.UNLIMITED;
        showScreen("Unlimited",
                menuButton("newGame", "New game", this::handleStart),
                menuButton("leaderboard", "Leaderboard", this::showLeaderboard),
                menuButton("back", "Back", this::showModeSelection));
    }

    private void showLeaderboard() {
        VBox scores = new VBox(8);
        scores.setId("leaderboardScores");
        scores.setAlignment(Pos.TOP_CENTER);
        try {
            var entries = leaderboard.load();
            if (entries.isEmpty()) {
                Label empty = scoreLabel("No scores yet");
                empty.setId("leaderboardEmpty");
                scores.getChildren().add(empty);
            } else {
                for (int i = 0; i < entries.size(); i++) {
                    var entry = entries.get(i);
                    scores.getChildren().add(scoreLabel((i + 1) + ".   " + entry.scoreText()
                            + "   " + SCORE_DATE.format(entry.playedAt())));
                }
            }
        } catch (IOException failure) {
            scores.getChildren().add(scoreLabel("Scores unavailable"));
        }
        ScrollPane scoreList = new ScrollPane(scores);
        scoreList.setFitToWidth(true);
        scoreList.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scoreList.setPrefSize(350, 180);
        scoreList.setMinHeight(120);
        scoreList.setMaxSize(350, 180);
        showScreen("Leaderboard", scoreList,
                menuButton("back", "Back", this::showUnlimitedMenu));
    }

    private Label scoreLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-family: Arial; -fx-font-size: 14px;");
        return label;
    }

    private void showScreen(String heading, Node... content) {
        Label title = new Label(heading);
        title.setId("title");
        menu.getChildren().setAll(title);
        menu.getChildren().addAll(content);
    }

    private Button menuButton(String id, String text, Runnable action) {
        Button button = new Button(text);
        button.setId(id);
        button.setOnAction(event -> action.run());
        button.getStyleClass().add("startAndQuitBtn");
        button.setStyle("-fx-background-size: 100% 100%;");
        button.setMinSize(290, 44);
        button.setPrefSize(290, 44);
        button.setMaxSize(290, 44);
        return button;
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
        viewManager.playGameMusic(gameStage, game.getMode(), game.getSeason());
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
                season -> viewManager.playGameMusic(gameStage, game.getMode(), season));

        StackPane gamePane = new StackPane();
        gameScene = new Scene(gamePane, game.getWidth() * game.getMultiplier()
                + GameView.PANEL_GAP + GameView.PANEL_WIDTH,
                game.getHeight() * game.getMultiplier() + GameView.SCORE_HEIGHT);
        gameScene.setOnKeyPressed(controller::handle);
        gameView.makeScene(gameScene, snek, coin);
        controller.startRound();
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
