package com.comp2042;

import javafx.scene.control.Button;

final class MainMenuButton {
    private MainMenuButton() { }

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
