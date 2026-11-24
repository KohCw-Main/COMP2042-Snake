package com.comp2042;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class MainMenuController {

    private static final int X_VALUE = 20;
    private static final int Y_VALUE = 20;

    private final String[] difficulties = {"Easy", "Normal", "Hard"};
    private int difficultyIndex = 1;
    private boolean powerUpsEnabled = true;

    public VBox createMenu() {
        Label title = new Label("Snake Game");
        title.setId("title");

        Button difficulty = new Button("Difficulty: " + difficulties[difficultyIndex]);
        difficulty.setId("difficultyChoice");
        difficulty.setOnAction(event -> {
            difficultyIndex = (difficultyIndex + 1) % difficulties.length;
            difficulty.setText("Difficulty: " + difficulties[difficultyIndex]);
        });

        Button powerUps = new Button("Power-ups: On");
        powerUps.setId("powerUps");
        powerUps.setOnAction(event -> {
            powerUpsEnabled = !powerUpsEnabled;
            powerUps.setText("Power-ups: " + (powerUpsEnabled ? "On" : "Off"));
        });

        Button start = new Button("Start");
        start.setOnAction(event -> handleStart());
        for (Button button : new Button[]{difficulty, powerUps, start}) {
            button.getStyleClass().add("startAndQuitBtn");
            button.setStyle("-fx-background-size: 100% 100%;");
            button.setMinSize(290, 44);
            button.setPrefSize(290, 44);
            button.setMaxSize(290, 44);
        }

        VBox menu = new VBox(18, title, difficulty, powerUps, start);
        menu.setAlignment(Pos.CENTER);
        menu.setPrefSize(550, 400);
        menu.getStylesheets().add(
                Main.class.getResource("/resources/views/styling.css").toExternalForm());
        return menu;
    }

    Game createGame() {
        return new Game(X_VALUE, Y_VALUE, powerUpsEnabled,
                difficulties[difficultyIndex].charAt(0));
    }

    private Scene gameScene;

    private ViewManager viewManager = Main.getViewManager();

    public void handleStart() {
        viewManager.initGameStage();

        Stage gameStage = viewManager.getGameStage();
        launchSnake(gameStage);
        gameStage.setScene(gameScene);
        viewManager.getPrimaryStage().close();
        gameStage.show();
    }

    private void launchSnake(Stage gameStage) {
        Game game = createGame();
        Obstacle obstacle = new Obstacle(game.getWidth(), game.getHeight());
        Snake snek = new Snake(game.getWidth(), game.getHeight(), game.isNoBorder(), obstacle);
        Coin coin = new Coin(game.getWidth(), game.getHeight(), snek, obstacle);

        GameView gameView = new GameView(game);
        GameController controller = new GameController(snek, coin, game, gameView, obstacle, gameStage);

        StackPane gamePane = new StackPane();
        gameScene = new Scene(gamePane, game.getWidth() * game.getMultiplier(), game.getHeight() * game.getMultiplier());

        gameScene.setOnKeyPressed(controller::handle);

        gameView.makeScene(gameScene, snek, coin);
        gamePane.getChildren().addAll(gameView.gridCanvas, gameView.gameOverLabel, gameView.gameWonLabel, gameView.scoreLabel);
        gamePane.setPadding(new Insets(20));
        gamePane.setAlignment(gameView.gameOverLabel, Pos.TOP_CENTER);
        gamePane.setAlignment(gameView.gameWonLabel, Pos.TOP_CENTER);
        gamePane.setAlignment(gameView.scoreLabel, Pos.BOTTOM_CENTER);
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
