package com.comp2042;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

final class ModeGuide extends StackPane {
    private static final System.Logger LOGGER = System.getLogger(ModeGuide.class.getName());
    private final Button closeButton;

    ModeGuide(String heading, GameMode mode, Runnable close) {
        setId("modeGuide");
        getStyleClass().add("game-menu-overlay");
        setPadding(new Insets(16));

        Label title = new Label(heading);
        title.getStyleClass().add("game-menu-title");
        title.setId("modeGuideHeading");
        Label text = new Label(readGuide(mode));
        text.setId("modeGuideText");
        text.setWrapText(true);
        text.setMinWidth(0);
        text.setMaxWidth(Double.MAX_VALUE);

        ScrollPane scroll = new ScrollPane(text);
        scroll.getStyleClass().add("mode-guide-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinHeight(0);
        scroll.setPrefViewportHeight(260);
        scroll.setFocusTraversable(true);
        scroll.setAccessibleText(heading + " instructions");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        closeButton = MainMenuButton.create("closeGuide", "Close", close);
        VBox card = new VBox(title, scroll, closeButton);
        card.setId("modeGuideCard");
        card.getStyleClass().addAll("game-menu-card", "wood-frame");
        card.setAlignment(Pos.CENTER);
        card.setMaxSize(490, Region.USE_PREF_SIZE);
        getChildren().add(card);

        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE
                    || (event.getCode() == KeyCode.ENTER && event.getTarget() == closeButton)) {
                event.consume();
                closeButton.fire();
            }
        });
    }

    void focusClose() {
        closeButton.requestFocus();
    }

    private static String readGuide(GameMode mode) {
        String resource = switch (mode) {
            case CLASSIC -> "/resources/guides/classic.txt";
            case UNLIMITED -> "/resources/guides/unlimited.txt";
        };
        try (var stream = ModeGuide.class.getResourceAsStream(resource)) {
            if (stream != null) {
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8).strip();
            }
            LOGGER.log(System.Logger.Level.WARNING, "Missing guide resource " + resource);
        } catch (IOException exception) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not read guide resource " + resource, exception);
        }
        return "This guide is unavailable.";
    }
}
