package com.comp2042;

import javafx.scene.control.Button;

/** Creates the shared wood-framed buttons used in game menus. */
final class MainMenuButton {
    /** Prevents instantiation of the button factory. */
    private MainMenuButton() { }

    /**
     * Creates a menu button with the shared size and styling.
     *
     * @param id node identifier for the button
     * @param text visible button label
     * @param action operation invoked when the button fires
     * @return the configured button
     */
    static Button create(String id, String text, Runnable action) {
        Button button = new Button(text);
        button.setId(id);
        button.setOnAction(event -> action.run());
        button.getStyleClass().addAll("startAndQuitBtn", "wood-frame");
        button.setMinSize(290, 44);
        button.setPrefSize(290, 44);
        button.setMaxSize(290, 44);
        return button;
    }
}
