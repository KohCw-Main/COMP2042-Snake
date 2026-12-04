package com.comp2042;

import java.io.IOException;

import javafx.application.Application;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/** JavaFX entry point for the Snake application. */
public class Main extends Application {

    /** Window and soundtrack manager created when JavaFX starts. */
    private static ViewManager viewManager;

    /** Registers bundled fonts and resolves the stylesheet on first use by a view. */
    private static final class GameStyle {
        /** Resource directory shared by the stylesheet and its assets. */
        private static final String VIEW_RESOURCES = "/resources/views/";
        /** Reports a font that cannot be loaded. */
        private static final System.Logger LOGGER = System.getLogger(Main.class.getName());
        /** URL of the stylesheet that both menu and gameplay views use. */
        private static final String STYLESHEET = Main.class.getResource(VIEW_RESOURCES + "styling.css").toExternalForm();

        static {
            registerFont("SFPixelate.ttf");
            registerFont("SFPixelateShaded-Bold.ttf");
        }

        /** Prevents instantiation of the stylesheet holder. */
        private GameStyle() { }

        /**
         * Registers a font using its classpath stream, including from paths with spaces.
         *
         * @param name font file name within the view assets
         */
        private static void registerFont(String name) {
            String resource = VIEW_RESOURCES + "res/" + name;
            try (var stream = Main.class.getResourceAsStream(resource)) {
                if (stream == null || Font.loadFont(stream, 12) == null) {
                    LOGGER.log(System.Logger.Level.WARNING, "Could not load font " + resource);
                }
            } catch (IOException failure) {
                LOGGER.log(System.Logger.Level.WARNING, "Could not read font " + resource, failure);
            }
        }
    }

    /** Creates the application instance for the JavaFX launcher. */
    public Main() { }

    /**
     * Prepares the game's shared fonts and stylesheet for the JavaFX view.
     *
     * @return the stylesheet resource URL
     */
    static String gameStylesheet() {
        return GameStyle.STYLESHEET;
    }

    /**
     * Creates the window manager and opens the main menu.
     *
     * @param primaryStage primary stage supplied by JavaFX
     */
    @Override
    public void start(Stage primaryStage) {
        viewManager = new ViewManager();
        viewManager.initalizeMainMenu();
    }

    /** Releases the soundtrack when JavaFX shuts down. */
    @Override
    public void stop() {
        if (viewManager != null) {
            viewManager.stopMusic();
        }
    }

    /**
     * Launches the Snake application through JavaFX.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Returns the shared window manager.
     *
     * @return the manager, or {@code null} before the application starts
     */
    public static ViewManager getViewManager() {
        return viewManager;
    }
}
