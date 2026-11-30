package com.comp2042;

import java.math.BigDecimal;
import java.awt.Point;
import java.util.List;
import java.util.Random;
import javafx.scene.paint.Color;

public class Game {
    public static final int CLASSIC_HAZARD_SCORE = 150;
    public static final int CLASSIC_NORMAL_OBSTACLES = 10;
    public static final int CLASSIC_HARD_OBSTACLES = 14;
    public static final double CLASSIC_SPEED_FACTOR = 0.8;
    public static final int UNLIMITED_SNAKE_LENGTH = 4;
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
    private final SpringChallenge spring = new SpringChallenge();
    private final SummerChallenge summer = new SummerChallenge();
    private final AutumnChallenge autumn;
    private final WinterChallenge winter;
    private Season season = Season.SPRING;
    private boolean classicPhaseTwo;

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
        autumn = new AutumnChallenge(x, y, new Random());
        winter = new WinterChallenge(x, y);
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
        classicPhaseTwo = false;
        score = 0;
        scoreTenths = 0;
        spring.reset();
        season = Season.SPRING;
        maxScore = width * height - 2;
        resetSeasonEffects();
    }

    public Color getColor() {
        return color;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public void addPoints(int points) {
        scoreTenths += Math.round(points * powerUps.getScoreMultiplier() * 10);
        if (mode == GameMode.CLASSIC && difficulty == 'E' && hasReachedClassicMilestone()) {
            classicPhaseTwo = true;
        }
        updateMeteorRules();
    }

    private void updateMeteorRules() {
        if (mode == GameMode.UNLIMITED) {
            meteors.configure(false, 6);
        } else {
            meteors.configure(classicPhaseTwo && difficulty == 'H', difficulty == 'H' ? 4 : 6);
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
        return mode == GameMode.UNLIMITED ? spring.getRoundNumber() : 1;
    }

    public SpringChallenge getSpring() {
        return spring;
    }

    public SummerChallenge getSummer() {
        return summer;
    }

    public AutumnChallenge getAutumn() {
        return autumn;
    }

    public WinterChallenge getWinter() {
        return winter;
    }

    public Season getSeason() {
        return season;
    }

    public boolean isPhaseActive() {
        return switch (season) {
            case SPRING -> spring.isActive();
            case SUMMER -> summer.isActive();
            case AUTUMN -> autumn.isActive();
            case WINTER -> winter.isActive();
        };
    }

    public boolean isPhaseComplete() {
        return switch (season) {
            case SPRING -> spring.isComplete();
            case SUMMER -> summer.isComplete();
            case AUTUMN -> autumn.isComplete();
            case WINTER -> winter.isComplete();
        };
    }

    /** Reserves seasonal hazards and occupied rival cells from pickup placement. */
    public List<Point> getReservedCells() {
        if (mode != GameMode.UNLIMITED) {
            return List.of();
        }
        return switch (season) {
            case SUMMER -> summer.getPendingCells();
            case AUTUMN -> autumn.getCraterCells();
            case WINTER -> winter.getOccupiedCells();
            default -> List.of();
        };
    }

    /** Advances the seasonal cycle, keeping the snake and total score. */
    public void beginNextPhase() {
        season = switch (season) {
            case SPRING -> Season.SUMMER;
            case SUMMER -> Season.AUTUMN;
            case AUTUMN -> Season.WINTER;
            case WINTER -> Season.SPRING;
        };
        if (season == Season.SPRING) {
            spring.nextRound();
        }
        resetSeasonEffects();
        if (season == Season.AUTUMN) {
            autumn.activate();
        }
    }

    /** Starts the next Spring phase without clearing the run's total score. */
    public void beginNextSpring() {
        season = Season.SPRING;
        spring.nextRound();
        resetSeasonEffects();
    }

    private void resetSeasonEffects() {
        summer.reset();
        autumn.reset();
        winter.reset();
        powerUps.reset();
        updateMeteorRules();
        meteors.reset();
    }

    /** Creates the mode's initial snake: four segments in Unlimited, two in Classic. */
    public Snake createSnake(Obstacle obstacles) {
        return new Snake(width, height, isNoBorder(), obstacles,
                mode == GameMode.UNLIMITED ? UNLIMITED_SNAKE_LENGTH : 2);
    }

    public boolean areObstaclesEnabled() {
        return isClassicPhaseTwo() && difficulty != 'E';
    }

    /** Easy advances on score alone. Normal and Hard advance when the silver coin is collected. */
    public boolean isClassicPhaseTwo() {
        return mode == GameMode.CLASSIC && classicPhaseTwo;
    }

    public boolean isClassicSilverDue() {
        return mode == GameMode.CLASSIC && difficulty != 'E'
                && !classicPhaseTwo && hasReachedClassicMilestone();
    }

    public void activateClassicHazards() {
        if (isClassicSilverDue()) {
            classicPhaseTwo = true;
            updateMeteorRules();
        }
    }

    private boolean hasReachedClassicMilestone() {
        return scoreTenths >= CLASSIC_HAZARD_SCORE * 10L;
    }

    public int getClassicObstacleCount() {
        return difficulty == 'H' ? CLASSIC_HARD_OBSTACLES
                : difficulty == 'N' ? CLASSIC_NORMAL_OBSTACLES : 0;
    }

    public int getMaxSnakeLength() {
        if (mode == GameMode.CLASSIC) {
            return Integer.MAX_VALUE;
        }
        return season == Season.AUTUMN ? UNLIMITED_SNAKE_LENGTH - 1 : UNLIMITED_SNAKE_LENGTH;
    }

    public double getSpeed() {
        if (mode == GameMode.UNLIMITED) {
            return season == Season.SUMMER ? 6.5 : 8.5;
        }
        return Math.round((difficulty == 'H' ? 13 : 8.5) * CLASSIC_SPEED_FACTOR * 10) / 10.0;
    }

    public boolean isNoBorder() {
        return mode == GameMode.CLASSIC && difficulty == 'E';
    }
}
