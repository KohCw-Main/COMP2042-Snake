package com.comp2042;


import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;



/** Owns the menu and game windows and routes their soundtrack. */
public class ViewManager {

    /** Background music shared by the menu and game windows. */
    private final BackgroundMusic music = new BackgroundMusic();
    /** Main menu window. */
    private Stage primaryStage = new Stage();

    /** Window for the most recently opened game. */
    private Stage gameStage;

    /** Icon shared by both windows. */
    private Image snakeLogo = new Image("resources/views/res/SnakeLogoWhite.png");

    /** Creates the window manager and restores menu music whenever the menu opens. */
    public ViewManager() {
        primaryStage.addEventHandler(WindowEvent.WINDOW_SHOWN, event -> music.playMenu());
    }

    /** Creates and displays the main menu with its soundtrack and window settings. */
    public void initalizeMainMenu() {
        music.playMenu();
        Scene mainScene = new Scene(new MainMenuController(new LeaderboardStore(), this).createMenu());

        // Enables edge dragging, full screen and resizeable features.
        primaryStage.setScene(mainScene);
        primaryStage.setResizable(true);
        primaryStage.setMinWidth(440);
        primaryStage.setMinHeight(420);
        primaryStage.getIcons().add(snakeLogo);
        primaryStage.setTitle("Snake Game");
        primaryStage.show();
    }

    /**
     * Returns the main menu window.
     *
     * @return the menu stage
     */
    public Stage getPrimaryStage() {
        return primaryStage;
    }

    /** Creates a game window with resize and fullscreen settings. */
    public void initGameStage() {
        gameStage = new Stage();
        gameStage.setTitle("Snake Game");
        gameStage.getIcons().add(snakeLogo);
        gameStage.setResizable(true);
        gameStage.setMinWidth(560);
        gameStage.setMinHeight(400);
        gameStage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        gameStage.setFullScreenExitHint("Press F11 to leave fullscreen");
    }

    /**
     * Returns the most recently created game window.
     *
     * @return the game stage, or {@code null} before a game window is created
     */
    public Stage getGameStage() {
        return gameStage;
    }

    /**
     * Routes music for the current visible game while the menu is hidden.
     *
     * @param stage game window requesting playback
     * @param game game state that determines the soundtrack
     */
    void playGameMusic(Stage stage, Game game) {
        if (stage == gameStage && stage.isShowing() && !primaryStage.isShowing()) {
            music.playGame(game);
        }
    }

    /** Closes the background music service. */
    void stopMusic() {
        music.close();
    }
}
