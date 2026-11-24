package com.comp2042;

import java.math.BigDecimal;
import java.util.Random;
import javafx.scene.paint.Color;

public class Game {
    public static final int CLASSIC_HAZARD_SCORE = 150;
    public static final int CLASSIC_NORMAL_OBSTACLES = 10;
    public static final int CLASSIC_HARD_OBSTACLES = 14;
    public static final double CLASSIC_SPEED_FACTOR = 0.8;
    private final Color color = Color.web("feffe4");
    private final int width;
    private final int height;
    private int score;
    private int maxScore;
    private final double multiplier;
    private long scoreTenths;
    private final boolean powerUp;
    private final char difficulty;
    private final GameMode mode;
    private final PowerUpState powerUps = new PowerUpState();
    private final MeteorChallenge meteors;
    private boolean classicHazardsStarted;

    public Game(int x, int y, boolean powerUp, char difficulty) {
        this(x, y, powerUp, difficulty, GameMode.CLASSIC);
    }

    public Game(int x, int y, boolean powerUp, char difficulty, GameMode mode) {
        this.width = x;
        this.height = y;
        this.powerUp = powerUp;
        this.difficulty = difficulty;
        this.mode = mode;
        maxScore = x * y - 2;
        multiplier = y > 50 ? 10 : 20;
        meteors = new MeteorChallenge(x, y,
                false, difficulty, new Random());
    }

    public boolean gameWon() {
        return mode == GameMode.CLASSIC && score == maxScore;
    }

    public void incScore() {
        score++;
    }

    public void decMaxScore(int num) {
        maxScore -= num;
    }

    public void incMaxScore(int num) {
        maxScore += num;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void resetScore() {
        powerUps.reset();
        classicHazardsStarted = false;
        score = 0;
        scoreTenths = 0;
        maxScore = width * height - 2;
        updateMeteorRules();
        meteors.reset();
    }

    public Color getColor() {
        return color;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public void addPoints(int points) {
        scoreTenths += Math.round(points * powerUps.getScoreMultiplier() * 10);
        updateMeteorRules();
    }

    private void updateMeteorRules() {
        if (mode == GameMode.UNLIMITED) {
            double interval = Math.max(2, 6 - 0.5 * (getStage() - 3));
            meteors.configure(getStage() >= 3, interval);
        } else {
            meteors.configure(classicHazardsStarted && difficulty == 'H', difficulty == 'H' ? 4 : 6);
        }
    }

    public double getScorePoints() {
        return scoreTenths / 10.0;
    }

    public String getScoreText() {
        return BigDecimal.valueOf(scoreTenths, 1).stripTrailingZeros().toPlainString();
    }

    public MeteorChallenge getMeteors() {
        return meteors;
    }

    public PowerUpState getPowerUps() {
        return powerUps;
    }

    public boolean isPowerUp() {
        return powerUp;
    }

    public GameMode getMode() {
        return mode;
    }

    public char getDifficulty() {
        return difficulty;
    }

    public int getStage() {
        return mode == GameMode.UNLIMITED ? Math.max(1, 1 + (int) (scoreTenths / 500)) : 1;
    }

    public long getNextStageScore() {
        return getStage() * 50L;
    }

    public boolean areObstaclesEnabled() {
        return mode == GameMode.UNLIMITED ? getStage() >= 2 : classicHazardsStarted;
    }

    public boolean isClassicSilverDue() {
        return mode == GameMode.CLASSIC && difficulty != 'E'
                && !classicHazardsStarted && scoreTenths >= CLASSIC_HAZARD_SCORE * 10L;
    }

    public void activateClassicHazards() {
        if (isClassicSilverDue()) {
            classicHazardsStarted = true;
            updateMeteorRules();
        }
    }

    public int getClassicObstacleCount() {
        return difficulty == 'H' ? CLASSIC_HARD_OBSTACLES
                : difficulty == 'N' ? CLASSIC_NORMAL_OBSTACLES : 0;
    }

    public int getMaxSnakeLength() {
        return mode == GameMode.UNLIMITED ? Math.min(40, maxScore + 1) : Integer.MAX_VALUE;
    }

    public double getSpeed() {
        if (mode == GameMode.UNLIMITED) {
            return Math.min(20, 8.5 + 0.75 * (getStage() - 1));
        }
        return Math.round((difficulty == 'H' ? 13 : 8.5) * CLASSIC_SPEED_FACTOR * 10) / 10.0;
    }

    public boolean isNoBorder() {
        return mode == GameMode.CLASSIC && difficulty == 'E';
    }
}
