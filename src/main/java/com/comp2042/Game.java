package com.comp2042;

import java.math.BigDecimal;
import java.awt.Point;
import java.util.List;
import java.util.Random;
import javafx.scene.paint.Color;

/** Holds the board rules, points, and challenge state for a single Snake run. */
public class Game {
    /** Score milestone for Classic phase two. */
    public static final int CLASSIC_HAZARD_SCORE = 150;
    /** Target number of walls introduced in Normal. */
    public static final int CLASSIC_NORMAL_OBSTACLES = 10;
    /** Target number of walls introduced in Hard. */
    public static final int CLASSIC_HARD_OBSTACLES = 14;
    /** Scale applied to the Classic difficulty's movement rate. */
    public static final double CLASSIC_SPEED_FACTOR = 0.8;
    /** Standard segment count in Unlimited. */
    public static final int UNLIMITED_SNAKE_LENGTH = 4;
    /** Fallback board color used by the view. */
    private final Color color = Color.web("feffe4");
    /** Number of board columns. */
    private final int width;
    /** Number of board rows. */
    private final int height;
    /** Collected coin count used for Classic completion. */
    private int score;
    /** Coin count needed to fill the current Classic board. */
    private int maxScore;
    /** Unscaled cell size in pixels. */
    private final double multiplier;
    /** Total points in tenths for exact accumulation and display. */
    private long scoreTenths;
    /** Whether pickups are enabled for this run. */
    private final boolean powerUp;
    /** Classic difficulty code. */
    private final char difficulty;
    /** Ruleset selected for the run. */
    private final GameMode mode;
    /** Currently active power-up effects. */
    private final PowerUpState powerUps = new PowerUpState();
    /** Classic Hard meteor schedule. */
    private final MeteorChallenge meteors;
    /** Spring coin goal, countdown, and seasonal cycle number. */
    private final SpringChallenge spring = new SpringChallenge();
    /** Summer wall preview and movement goal. */
    private final SummerChallenge summer = new SummerChallenge();
    /** Autumn barrage schedules and survival goal. */
    private final AutumnChallenge autumn;
    /** Winter rival and coin-race state. */
    private final WinterChallenge winter;
    /** Current Unlimited season. */
    private Season season = Season.SPRING;
    /** Whether the current Classic run has reached its second phase. */
    private boolean classicPhaseTwo;

    /**
     * Creates a Classic game with the selected board size and settings.
     *
     * @param x number of board columns
     * @param y number of board rows
     * @param powerUp whether pickups can spawn
     * @param difficulty Classic difficulty code: E, N, or H
     */
    public Game(int x, int y, boolean powerUp, char difficulty) {
        this(x, y, powerUp, difficulty, GameMode.CLASSIC);
    }

    /**
     * Creates a new game and initializes the challenge models.
     *
     * @param x number of board columns
     * @param y number of board rows
     * @param powerUp whether pickups can spawn
     * @param difficulty Classic difficulty code: E, N, or H
     * @param mode ruleset selected for the run
     */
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

    /**
     * Checks the Classic win condition.
     *
     * @return whether the coin count equals the Classic board's target
     */
    public boolean gameWon() {
        return mode == GameMode.CLASSIC && score == maxScore;
    }

    /** Counts a collected coin toward filling the board. */
    public void incScore() {
        score++;
    }

    /**
     * Lowers the Classic win target when walls occupy playable cells.
     *
     * @param num number of cells removed from play
     */
    public void decMaxScore(int num) {
        maxScore -= num;
    }

    /**
     * Raises the Classic win target when cells become available again.
     *
     * @param num number of cells restored to play
     */
    public void incMaxScore(int num) {
        maxScore += num;
    }

    /**
     * Returns the logical grid width.
     *
     * @return number of board columns
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the logical grid height.
     *
     * @return number of board rows
     */
    public int getHeight() {
        return height;
    }

    /** Resets scores, phases, hazards, and effects for a fresh round with the same settings. */
    public void resetScore() {
        classicPhaseTwo = false;
        score = 0;
        scoreTenths = 0;
        spring.reset();
        season = Season.SPRING;
        maxScore = width * height - 2;
        resetSeasonEffects();
    }

    /**
     * Returns the fallback color for the board.
     *
     * @return the default board color
     */
    public Color getColor() {
        return color;
    }

    /**
     * Returns the board's base cell size before window scaling.
     *
     * @return pixels per grid cell
     */
    public double getMultiplier() {
        return multiplier;
    }

    /**
     * Applies the active score multiplier and updates Classic milestone rules.
     *
     * @param points base points to award
     */
    public void addPoints(int points) {
        scoreTenths += Math.round(points * powerUps.getScoreMultiplier() * 10);
        if (mode == GameMode.CLASSIC && difficulty == 'E' && hasReachedClassicMilestone()) {
            classicPhaseTwo = true;
        }
        updateMeteorRules();
    }

    /** Enables Classic meteors for Hard phase two and applies its spawn interval. */
    private void updateMeteorRules() {
        if (mode == GameMode.UNLIMITED) {
            meteors.configure(false, 6);
        } else {
            meteors.configure(classicPhaseTwo && difficulty == 'H', difficulty == 'H' ? 4 : 6);
        }
    }

    /**
     * Converts the accumulated score to points.
     *
     * @return total score points
     */
    public double getScorePoints() {
        return scoreTenths / 10.0;
    }

    /**
     * Formats the current score for display.
     *
     * @return the score as decimal text without trailing zeros
     */
    public String getScoreText() {
        return BigDecimal.valueOf(scoreTenths, 1).stripTrailingZeros().toPlainString();
    }

    /**
     * Exposes the Classic meteor schedule.
     *
     * @return the current Classic meteor model
     */
    public MeteorChallenge getMeteors() {
        return meteors;
    }

    /**
     * Exposes active effects to the controller and view.
     *
     * @return the mutable power-up state
     */
    public PowerUpState getPowerUps() {
        return powerUps;
    }

    /**
     * Reports the configured pickup setting.
     *
     * @return whether pickup spawning is enabled
     */
    public boolean isPowerUp() {
        return powerUp;
    }

    /**
     * Returns the selected ruleset.
     *
     * @return the current game mode
     */
    public GameMode getMode() {
        return mode;
    }

    /**
     * Returns the configured Classic difficulty.
     *
     * @return difficulty code E, N, or H
     */
    public char getDifficulty() {
        return difficulty;
    }

    /**
     * Returns the cycle number shown in the Unlimited sidebar.
     *
     * @return the Unlimited cycle number, or one in Classic
     */
    public int getStage() {
        return mode == GameMode.UNLIMITED ? spring.getRoundNumber() : 1;
    }

    /**
     * Exposes the Spring coin goal and countdown.
     *
     * @return the mutable Spring model
     */
    public SpringChallenge getSpring() {
        return spring;
    }

    /**
     * Exposes the Summer maze and movement goal.
     *
     * @return the mutable Summer model
     */
    public SummerChallenge getSummer() {
        return summer;
    }

    /**
     * Exposes the Autumn barrages and survival countdown.
     *
     * @return the mutable Autumn model
     */
    public AutumnChallenge getAutumn() {
        return autumn;
    }

    /**
     * Exposes the Winter rival and coin counts.
     *
     * @return the mutable Winter model
     */
    public WinterChallenge getWinter() {
        return winter;
    }

    /**
     * Returns the seasonal phase stored for Unlimited.
     *
     * @return the current season
     */
    public Season getSeason() {
        return season;
    }

    /**
     * Checks whether the current seasonal challenge is underway.
     *
     * @return whether the current season's challenge is active
     */
    public boolean isPhaseActive() {
        return switch (season) {
            case SPRING -> spring.isActive();
            case SUMMER -> summer.isActive();
            case AUTUMN -> autumn.isActive();
            case WINTER -> winter.isActive();
        };
    }

    /**
     * Checks whether the current seasonal objective has been reached.
     *
     * @return whether the current season's challenge is complete
     */
    public boolean isPhaseComplete() {
        return switch (season) {
            case SPRING -> spring.isComplete();
            case SUMMER -> summer.isComplete();
            case AUTUMN -> autumn.isComplete();
            case WINTER -> winter.isComplete();
        };
    }

    /**
     * Returns seasonal cells that pickups and coins must avoid.
     *
     * @return planned Summer walls, live Autumn craters, Winter rival cells, or an empty list
     */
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

    /** Advances the seasonal cycle, resets phase effects, and preserves the total score. */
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

    /** Clears temporary challenges and effects and reapplies the current Classic meteor rules. */
    private void resetSeasonEffects() {
        summer.reset();
        autumn.reset();
        winter.reset();
        powerUps.reset();
        updateMeteorRules();
        meteors.reset();
    }

    /**
     * Creates a four-segment Unlimited snake or a two-segment Classic snake.
     *
     * @param obstacles the current board's shared obstacles
     * @return a new snake positioned for the selected ruleset
     * @throws IllegalArgumentException if the board is too narrow for the starting snake
     */
    public Snake createSnake(Obstacle obstacles) {
        return new Snake(width, height, isNoBorder(), obstacles,
                mode == GameMode.UNLIMITED ? UNLIMITED_SNAKE_LENGTH : 2);
    }

    /**
     * Checks whether Classic wall obstacles are enabled.
     *
     * @return whether Normal or Hard has entered phase two
     */
    public boolean areObstaclesEnabled() {
        return isClassicPhaseTwo() && difficulty != 'E';
    }

    /**
     * Reports Classic phase progress. Easy advances at the score milestone. Normal and Hard advance after silver is collected.
     *
     * @return whether the Classic run has entered phase two
     */
    public boolean isClassicPhaseTwo() {
        return mode == GameMode.CLASSIC && classicPhaseTwo;
    }

    /**
     * Checks whether Normal or Hard has met the silver coin conditions.
     *
     * @return whether the score milestone has been reached before phase two
     */
    public boolean isClassicSilverDue() {
        return mode == GameMode.CLASSIC && difficulty != 'E'
                && !classicPhaseTwo && hasReachedClassicMilestone();
    }

    /** Enters phase two when the Classic silver coin conditions are satisfied. */
    public void activateClassicHazards() {
        if (isClassicSilverDue()) {
            classicPhaseTwo = true;
            updateMeteorRules();
        }
    }

    /**
     * Checks the Classic milestone against the exact stored score.
     *
     * @return whether the score is at least the Classic milestone
     */
    private boolean hasReachedClassicMilestone() {
        return scoreTenths >= CLASSIC_HAZARD_SCORE * 10L;
    }

    /**
     * Returns the configured wall count for the selected difficulty.
     *
     * @return 14 for Hard, 10 for Normal, or zero for Easy
     */
    public int getClassicObstacleCount() {
        return difficulty == 'H' ? CLASSIC_HARD_OBSTACLES
                : difficulty == 'N' ? CLASSIC_NORMAL_OBSTACLES : 0;
    }

    /**
     * Returns the current limit used when growing the snake.
     *
     * @return three segments in Autumn, four in other Unlimited phases, or the integer maximum in Classic
     */
    public int getMaxSnakeLength() {
        if (mode == GameMode.CLASSIC) {
            return Integer.MAX_VALUE;
        }
        return season == Season.AUTUMN ? UNLIMITED_SNAKE_LENGTH - 1 : UNLIMITED_SNAKE_LENGTH;
    }

    /**
     * Returns the base movement rate before power-up effects.
     *
     * @return moves per second for the current mode, phase, and difficulty
     */
    public double getSpeed() {
        if (mode == GameMode.UNLIMITED) {
            return season == Season.SUMMER ? 6.5 : 8.5;
        }
        return Math.round((difficulty == 'H' ? 13 : 8.5) * CLASSIC_SPEED_FACTOR * 10) / 10.0;
    }

    /**
     * Checks whether the ruleset permanently enables edge wrapping.
     *
     * @return whether the selected mode is Classic Easy
     */
    public boolean isNoBorder() {
        return mode == GameMode.CLASSIC && difficulty == 'E';
    }
}
