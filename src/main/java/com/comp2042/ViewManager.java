package com.comp2042;


import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;



public class ViewManager {

    private Stage primaryStage = new Stage();

    private Stage gameStage;

    private Image snakeLogo = new Image("resources/views/res/SnakeLogoWhite.png");

    public ViewManager() {
    }

    public void initalizeMainMenu() {
        Scene mainScene = new Scene(new MainMenuController().createMenu());

        // Enables edge dragging, full screen and resizeable features.
        primaryStage.setScene(mainScene);
        primaryStage.setResizable(true);
        primaryStage.setMinWidth(440);
        primaryStage.setMinHeight(420);
        primaryStage.getIcons().add(snakeLogo);
        primaryStage.setTitle("Snake Game");
        primaryStage.show();
    }

    public Stage getPrimaryStage() {
        return primaryStage;
    }

    public void initGameStage() {
        gameStage = new Stage();
        gameStage.setTitle("Snake Game");
        gameStage.getIcons().add(snakeLogo);
        gameStage.setResizable(true);
        gameStage.setMinWidth(560);
        gameStage.setMinHeight(400);
        gameStage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        gameStage.setFullScreenExitHint("Press F11 or Escape to leave fullscreen");
    }

    public Stage getGameStage() {
        return gameStage;
    }
}
