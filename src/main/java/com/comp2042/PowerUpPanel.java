package com.comp2042;

import java.util.Locale;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Shows power-up effects, current objectives, and hazard timing alongside the game board. */
final class PowerUpPanel extends VBox {
    /** Round supplying the current effects and objective state. */
    private final Game game;
    /** Shield pickup and sidebar image. */
    private final Image shieldIcon = icon("shield");
    /** Wrap pickup and sidebar image. */
    private final Image wrapIcon = icon("wrap");
    /** Slow pickup and sidebar image. */
    private final Image slowIcon = icon("slow");
    /** Break pickup and sidebar image. */
    private final Image breakIcon = icon("break");
    /** Image shared by the score pickup variants. */
    private final Image scoreIcon = icon("score");

    /** Label showing whether a shield is ready or has just been used. */
    private final Label shieldStatus = label("Inactive", 12);
    /** Label showing the timed or permanent wrapping rule. */
    private final Label wrapStatus = label("Inactive", 12);
    /** Label showing the Slow countdown. */
    private final Label slowStatus = label("Inactive", 12);
    /** Label showing the Break countdown. */
    private final Label breakStatus = label("Inactive", 12);
    /** Label showing the active score multiplier and countdown. */
    private final Label scoreStatus = label("Inactive", 12);
    /** Current action hint or seasonal bonus description. */
    private final Label instructions = label("", 11);
    /** Description of the difficulty or seasonal round and progress. */
    private final Label modeStatus = label("", 11);
    /** Status of the current hazard or seasonal objective. */
    private final Label meteorStatus = label("", 11);
    /** Whether gameplay is waiting for input after a shielded hit. */
    private boolean shieldBlocked;
    /** Row containing the shield icon and effect status. */
    private final HBox shieldRow;
    /** Row containing the Wrap icon and effect status. */
    private final HBox wrapRow;
    /** Row containing the Slow icon and effect status. */
    private final HBox slowRow;
    /** Row containing the Break icon and effect status. */
    private final HBox breakRow;
    /** Row containing the score icon and effect status. */
    private final HBox scoreRow;

    /**
     * Builds the sidebar and displays the initial state of the round.
     *
     * @param game round whose rules and effects are shown
     */
    PowerUpPanel(Game game) {
        this.game = game;
        setId("powerUpPanel");
        setSpacing(14);
        setPadding(new Insets(14));
        setStyle("-fx-background-color: #24342d;");
        Label title = label("POWER-UPS", 17);
        shieldRow = row("Shield", shieldIcon, shieldStatus,
                "Absorbs one collision, then pauses so you can turn.");
        wrapRow = row("Wrap", wrapIcon, wrapStatus,
                "Cross the board edges for 10 seconds.");
        slowRow = row("Slow (50%)", slowIcon, slowStatus,
                "Move at half speed for 15 seconds.");
        breakRow = row("Break", breakIcon, breakStatus,
                "Destroy blocks you touch for 5 seconds.");
        breakRow.setId("breakRow");
        if (game.getMode() == GameMode.UNLIMITED) {
            modeStatus.setId("phaseProgress");
            meteorStatus.setId("phaseTimer");
            breakRow.setVisible(false);
            breakRow.setManaged(false);
        }
        scoreRow = row("Score", scoreIcon, scoreStatus,
                "Multiply coin points for 30 seconds. An equal or stronger pickup refreshes the timer.");
        instructions.setWrapText(true);
        getChildren().addAll(title, modeStatus, shieldRow, wrapRow, slowRow, breakRow,
                scoreRow, meteorStatus, instructions);
        update();
    }

    /**
     * Loads a pixel-art pickup icon.
     *
     * @param name resource name without its file extension
     * @return the loaded image, sized for pickup rendering
     */
    private static Image icon(String name) {
        return new Image("resources/views/res/" + name + ".png", 64, 64, true, false);
    }

    /**
     * Builds a row with an icon, effect name, status, and tooltip.
     *
     * @param name displayed effect name
     * @param image icon for the effect
     * @param status label whose contents change during play
     * @param description effect description shown in the tooltip
     * @return the composed effect row
     */
    private HBox row(String name, Image image, Label status, String description) {
        ImageView icon = new ImageView(image);
        icon.setFitWidth(32);
        icon.setFitHeight(32);
        icon.setPreserveRatio(true);
        icon.setSmooth(false);
        VBox text = new VBox(5, label(name, 14), status);
        HBox row = new HBox(8, icon, text);
        row.setAlignment(Pos.CENTER_LEFT);
        Tooltip.install(row, new Tooltip(description));
        return row;
    }

    /**
     * Creates a label using the sidebar's text color.
     *
     * @param text initial label contents
     * @param size font size in pixels
     * @return the styled label
     */
    private static Label label(String text, int size) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: " + size + "px; -fx-text-fill: #f5f4d9;");
        return label;
    }

    /**
     * Selects the board image for a pickup.
     *
     * @param type effect granted by the pickup
     * @return the matching image, shared by all score variants when applicable
     */
    Image imageFor(PowerUpType type) {
        return switch (type) {
            case SHIELD -> shieldIcon;
            case WRAP -> wrapIcon;
            case SLOW -> slowIcon;
            case BREAK -> breakIcon;
            case SCORE_1_1, SCORE_1_5, SCORE_2 -> scoreIcon;
        };
    }

    /**
     * Updates the sidebar hint when a shield blocks a collision.
     *
     * @param blocked whether play is waiting to resume after the hit
     */
    void setShieldBlocked(boolean blocked) {
        shieldBlocked = blocked;
        update();
    }

    /**
     * Formats a timer to one decimal place using a consistent locale.
     *
     * @param seconds remaining gameplay time in seconds
     * @return a countdown string with its unit
     */
    private String timerText(double seconds) {
        return String.format(Locale.ROOT, "%.1f s", seconds);
    }

    /**
     * Refreshes an effect row and dims it when inactive.
     *
     * @param row row whose opacity indicates activity
     * @param status label to update
     * @param text new status text
     * @param active whether the effect is active
     */
    private void updateRow(HBox row, Label status, String text, boolean active) {
        status.setText(text);
        row.setOpacity(active ? 1 : 0.45);
    }

    /** Updates the Classic meteor status or delegates to the active seasonal status. */
    private void updateMeteorStatus() {
        if (game.getMode() == GameMode.UNLIMITED) {
            switch (game.getSeason()) {
                case SPRING -> updateSpringStatus();
                case SUMMER -> updateSummerStatus();
                case AUTUMN -> updateAutumnStatus();
                case WINTER -> updateWinterStatus();
            }
            return;
        }
        MeteorChallenge meteors = game.getMeteors();
        String text;
        String color = "#b7c9b8";
        if (!meteors.isEnabled()) {
            text = "Fill the entire board\nto win!";
        } else {
            switch (meteors.getPhase()) {
                case WARNING -> {
                    text = "METEOR WARNING\nImpact in " + timerText(meteors.getRemainingSeconds());
                    color = "#ffd16a";
                }
                case IMPACT -> {
                    text = "METEOR IMPACT\nClear in " + timerText(meteors.getRemainingSeconds());
                    color = "#ff9477";
                }
                default -> text = "METEORS\nNext in " + timerText(meteors.getRemainingSeconds());
            }
        }
        meteorStatus.setText(text);
        setHazardStatusColor(color);
    }

    /** Displays Spring's coin deadline and highlights urgent or expired time. */
    private void updateSpringStatus() {
        SpringChallenge spring = game.getSpring();
        String color = "#b7c9b8";
        if (spring.isExpired()) {
            meteorStatus.setText("TIME UP");
            color = "#ff9477";
        } else if (spring.isComplete()) {
            meteorStatus.setText("Spring complete");
        } else if (!spring.isActive()) {
            meteorStatus.setText("Collect a coin\nto begin");
        } else {
            meteorStatus.setText("Collect coins before\nthe timer ends\n\n"
                    + "Countdown: " + timerText(spring.getRemainingSeconds()));
            if (spring.getRemainingSeconds() <= 3) {
                color = "#ff9477";
            }
        }
        setHazardStatusColor(color);
    }

    /** Displays Summer's movement goal, preview timer, or maze instruction. */
    private void updateSummerStatus() {
        SummerChallenge summer = game.getSummer();
        if (!summer.isActive() && !summer.isComplete()) {
            meteorStatus.setText("Move " + SummerChallenge.MOVE_GOAL + " units");
        } else if (summer.isPreviewing()) {
            meteorStatus.setText("Obstacles in\n" + timerText(summer.getPreviewSeconds()));
        } else {
            meteorStatus.setText("Navigate through\nthe maze");
        }
        setHazardStatusColor("#b7c9b8");
    }

    /** Displays the time remaining to survive Autumn's barrages. */
    private void updateAutumnStatus() {
        meteorStatus.setText("Survive: " + timerText(game.getAutumn().getRemainingSeconds())
                + "\n\nSkyfall");
        setHazardStatusColor("#b7c9b8");
    }

    /** Displays the Winter race objective or loss and highlights a deficit. */
    private void updateWinterStatus() {
        WinterChallenge winter = game.getWinter();
        meteorStatus.setText(winter.hasLost() ? "Rival wins"
                : "Lead by " + WinterChallenge.WINNING_LEAD + " to advance\nFall "
                        + WinterChallenge.LOSING_DEFICIT + " behind and lose");
        setHazardStatusColor(winter.getPlayerCoins() < winter.getRivalCoins()
                ? "#ff9477" : "#b7c9b8");
    }

    /**
     * Applies a hazard text color when the style changes.
     *
     * @param color CSS color value for the hazard label
     */
    private void setHazardStatusColor(String color) {
        String style = "-fx-font-size: 11px; -fx-text-fill: " + color + ";";
        if (!style.equals(meteorStatus.getStyle())) {
            meteorStatus.setStyle(style);
        }
    }

    /** Refreshes progress, effect rows, and instructions from the current game state. */
    void update() {
        PowerUpState effects = game.getPowerUps();
        if (game.getMode() == GameMode.UNLIMITED) {
            boolean summer = game.getSeason() == Season.SUMMER;
            breakRow.setVisible(summer);
            breakRow.setManaged(summer);
            setSpacing(summer ? 10 : 14);
            String round = "\nRound " + game.getStage();
            modeStatus.setText(switch (game.getSeason()) {
                case SPRING -> "Unlimited / Spring" + round
                        + "\nCoins: " + game.getSpring().getCoins() + " / " + SpringChallenge.COIN_GOAL;
                case SUMMER -> "Unlimited / Summer" + round
                        + "\nMoves: " + game.getSummer().getMoves() + " / " + SummerChallenge.MOVE_GOAL;
                case AUTUMN -> "Unlimited / Autumn" + round;
                case WINTER -> "Unlimited / Winter" + round + "\nYou: " + game.getWinter().getPlayerCoins()
                        + "  Rival: " + game.getWinter().getRivalCoins();
            });
        } else {
            String difficulty = switch (game.getDifficulty()) {
                case 'E' -> "Easy";
                case 'H' -> "Hard";
                default -> "Normal";
            };
            String hazardHint = "";
            if (game.getDifficulty() != 'E' && !game.areObstaclesEnabled()) {
                hazardHint = game.isClassicSilverDue() ? "\nSilver: blocks next"
                        : "\nSilver at " + Game.CLASSIC_HAZARD_SCORE + " points";
            }
            modeStatus.setText("Classic / " + difficulty + hazardHint);
        }
        updateMeteorStatus();
        updateRow(shieldRow, shieldStatus,
                effects.hasShield() ? "1 hit left" : shieldBlocked ? "Used" : "Inactive",
                effects.hasShield() || shieldBlocked);
        boolean wrapping = game.isNoBorder() || effects.hasWrap();
        updateRow(wrapRow, wrapStatus, game.isNoBorder() ? "Always on"
                : effects.hasWrap() ? timerText(effects.getWrapSeconds()) : "Inactive", wrapping);
        updateRow(slowRow, slowStatus, effects.getSlowSeconds() > 0
                ? timerText(effects.getSlowSeconds()) : "Inactive", effects.getSlowSeconds() > 0);
        updateRow(breakRow, breakStatus, effects.hasBreak()
                ? timerText(effects.getBreakSeconds()) : "Inactive", effects.hasBreak());
        String scoreText = effects.getScoreSeconds() > 0
                ? String.format(Locale.ROOT, "%.1fx  %.1fs",
                        effects.getScoreMultiplier(), effects.getScoreSeconds())
                : "Inactive";
        updateRow(scoreRow, scoreStatus, scoreText, effects.getScoreSeconds() > 0);
        instructions.setText(shieldBlocked ? "Shield used.\nArrow key to resume" : phaseHint());
    }

    /**
     * Determines the sidebar hint for the current mode and phase.
     *
     * @return a pickup instruction, setting status, or seasonal bonus
     */
    private String phaseHint() {
        if (game.getMode() == GameMode.CLASSIC) {
            return game.isPowerUp() ? "Collect power-ups to\nactivate effects." : "Special pickups off";
        }
        return switch (game.getSeason()) {
            case SPRING -> game.isPowerUp() ? "Spring bonus:\nIncreased power-ups spawn rate" : "Special pickups off";
            case SUMMER -> game.isPowerUp() ? "Summer bonus:\nIncreased break spawn rate" : "Special pickups off";
            case AUTUMN -> game.isPowerUp() ? "Autumn bonus:\nIncreased Slow Time\n spawn rate" : "Special pickups off";
            case WINTER -> "Winter bonus:\nCoins give double points";
        };
    }
}
