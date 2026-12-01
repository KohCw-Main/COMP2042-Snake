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

/** Scaled together with the board so effects remain visible at the default size. */
final class PowerUpPanel extends VBox {
    private final Game game;
    private final Image shieldIcon = icon("shield");
    private final Image wrapIcon = icon("wrap");
    private final Image slowIcon = icon("slow");
    private final Image breakIcon = icon("break");
    private final Image scoreIcon = icon("score");

    private final Label shieldStatus = label("Inactive", 12);
    private final Label wrapStatus = label("Inactive", 12);
    private final Label slowStatus = label("Inactive", 12);
    private final Label breakStatus = label("Inactive", 12);
    private final Label scoreStatus = label("Inactive", 12);
    private final Label instructions = label("", 11);
    private final Label modeStatus = label("", 11);
    private final Label meteorStatus = label("", 11);
    private boolean shieldBlocked;
    private final HBox shieldRow;
    private final HBox wrapRow;
    private final HBox slowRow;
    private final HBox breakRow;
    private final HBox scoreRow;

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
                "Multiply coin points for 30 seconds. Keep the strongest multiplier and refresh its timer.");
        instructions.setWrapText(true);
        getChildren().addAll(title, modeStatus, shieldRow, wrapRow, slowRow, breakRow,
                scoreRow, meteorStatus, instructions);
        update();
    }

    private static Image icon(String name) {
        return new Image("resources/views/res/" + name + ".png", 64, 64, true, false);
    }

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

    private static Label label(String text, int size) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: " + size + "px; -fx-text-fill: #f5f4d9;");
        return label;
    }

    Image imageFor(PowerUpType type) {
        return switch (type) {
            case SHIELD -> shieldIcon;
            case WRAP -> wrapIcon;
            case SLOW -> slowIcon;
            case BREAK -> breakIcon;
            case SCORE_1_1, SCORE_1_5, SCORE_2 -> scoreIcon;
        };
    }

    void setShieldBlocked(boolean blocked) {
        shieldBlocked = blocked;
        update();
    }

    private String timerText(double seconds) {
        return String.format(Locale.ROOT, "%.1f s", seconds);
    }

    private void updateRow(HBox row, Label status, String text, boolean active) {
        status.setText(text);
        row.setOpacity(active ? 1 : 0.45);
    }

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
            text = game.getDifficulty() == 'H' ? "Fill the entire board\nto win!" : "Fill the entire board\nto win!";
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
           meteorStatus.setText("Collect coins before\n the timer ends\n\n"
        + "Countdown: " + timerText(spring.getRemainingSeconds()));
            if (spring.getRemainingSeconds() <= 3) {
                color = "#ff9477";
            }
        }
        setHazardStatusColor(color);
    }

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

    private void updateAutumnStatus() {
        meteorStatus.setText("Survive: " + timerText(game.getAutumn().getRemainingSeconds())
                + "\n\nSkyfall");
        setHazardStatusColor("#b7c9b8");
    }

    private void updateWinterStatus() {
        WinterChallenge winter = game.getWinter();
        meteorStatus.setText(winter.hasLost() ? "Rival wins"
                : "Lead by " + WinterChallenge.WINNING_LEAD + " to advance\nFall "
                        + WinterChallenge.LOSING_DEFICIT + " behind and lose");
        setHazardStatusColor(winter.getPlayerCoins() < winter.getRivalCoins()
                ? "#ff9477" : "#b7c9b8");
    }

    private void setHazardStatusColor(String color) {
        String style = "-fx-font-size: 11px; -fx-text-fill: " + color + ";";
        if (!style.equals(meteorStatus.getStyle())) {
            meteorStatus.setStyle(style);
        }
    }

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
