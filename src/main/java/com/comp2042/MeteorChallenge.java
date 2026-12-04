package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Warning and impact timing for a falling hazard, measured in gameplay seconds. */
public final class MeteorChallenge {
    /** Stages of a single falling hazard. */
    public enum Phase {
        /** No target has been announced. */
        WAITING,
        /** The target is visible and the impact has yet to begin. */
        WARNING,
        /** The target cell is dangerous to the player. */
        IMPACT
    }

    /** Default Classic warning duration in gameplay seconds. */
    public static final double WARNING_SECONDS = 2.5;
    /** Impact duration in gameplay seconds. */
    public static final double IMPACT_SECONDS = 0.75;

    /** Board width in cells. */
    private final int width;
    /** Board height in cells. */
    private final int height;
    /** Configured warning duration. */
    private final double warningSeconds;
    /** Whether the hazard timer advances. */
    private boolean enabled;
    /** Seconds between the end of an impact and the next warning. */
    private double interval;
    /** Source for choosing a target. */
    private final Random random;
    /** Current hazard stage. */
    private Phase phase = Phase.WAITING;
    /** Gameplay seconds left in the current stage. */
    private double remaining;
    /** Warned or impacted cell, or null while waiting. */
    private Point target;

    /**
     * Creates a hazard using Classic timing.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param enabled whether to advance the hazard
     * @param difficulty Classic difficulty that determines the waiting interval
     * @param random source for choosing a target
     */
    public MeteorChallenge(int width, int height, boolean enabled, char difficulty, Random random) {
        this(width, height, enabled, switch (difficulty) {
            case 'E' -> 8;
            case 'H' -> 4;
            default -> 6;
        }, WARNING_SECONDS, random);
    }

    /**
     * Creates a hazard with a configurable warning and waiting interval.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param enabled whether to advance the hazard
     * @param interval gameplay seconds between an impact ending and the next warning
     * @param warningSeconds warning duration in gameplay seconds
     * @param random source for choosing a target
     * @throws IllegalArgumentException if either duration is nonpositive or nonfinite
     */
    MeteorChallenge(int width, int height, boolean enabled, double interval,
                    double warningSeconds, Random random) {
        this.width = width;
        this.height = height;
        this.random = random;
        requirePositiveTime(warningSeconds);
        this.warningSeconds = warningSeconds;
        configure(enabled, interval);
        reset();
    }

    /**
     * Advances the timer and chooses targets outside the supplied walls.
     *
     * @param seconds elapsed gameplay seconds
     * @param obstacles walls excluded from targeting
     * @throws IllegalArgumentException if elapsed time is negative or nonfinite
     */
    public void advance(double seconds, Obstacle obstacles) {
        advance(seconds, obstacles, Set.of(), null);
    }

    /**
     * Advances the timer and checks for new impacts on the player's head.
     *
     * @param seconds elapsed gameplay seconds
     * @param obstacles walls excluded from targeting
     * @param reservedTargets additional cells excluded from targeting
     * @param playerHead player position, or null to skip impact checks
     * @return whether a new impact struck the player's head during this call
     * @throws IllegalArgumentException if elapsed time is negative or nonfinite
     */
    boolean advance(double seconds, Obstacle obstacles, Set<Point> reservedTargets, Point playerHead) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Elapsed time must be finite and nonnegative");
        }
        if (!enabled) {
            return false;
        }
        boolean hit = false;
        double elapsed = seconds;
        while (elapsed > 0) {
            if (elapsed < remaining - 1e-9) {
                remaining -= elapsed;
                break;
            }
            elapsed = Math.max(0, elapsed - remaining);
            switch (phase) {
                case WAITING -> {
                    target = selectTarget(obstacles, reservedTargets);
                    if (target == null) {
                        remaining = interval;
                    } else {
                        phase = Phase.WARNING;
                        remaining = warningSeconds;
                    }
                }
                case WARNING -> {
                    phase = Phase.IMPACT;
                    remaining = IMPACT_SECONDS;
                    hit |= target.equals(playerHead);
                }
                case IMPACT -> reset();
            }
        }
        return hit;
    }

    /**
     * Selects one of the board cells available to the hazard.
     *
     * @param obstacles walls excluded from targeting
     * @param reservedTargets additional cells excluded from targeting
     * @return a randomly selected target, or null when all cells are blocked
     */
    private Point selectTarget(Obstacle obstacles, Set<Point> reservedTargets) {
        var blocked = new HashSet<>(obstacles.getObstacles());
        blocked.addAll(reservedTargets);
        var candidates = new ArrayList<Point>();
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                Point cell = new Point(x, y);
                if (!blocked.contains(cell)) {
                    candidates.add(cell);
                }
            }
        }
        return candidates.isEmpty() ? null : candidates.get(random.nextInt(candidates.size()));
    }

    /**
     * Sets the waiting interval and resets the hazard when availability changes.
     *
     * @param enabled whether the hazard should advance
     * @param interval gameplay seconds between an impact ending and the next warning
     * @throws IllegalArgumentException if the interval is nonpositive or nonfinite
     */
    public void configure(boolean enabled, double interval) {
        requirePositiveTime(interval);
        boolean enabledChanged = this.enabled != enabled;
        this.enabled = enabled;
        this.interval = interval;
        if (enabledChanged) {
            reset();
        } else if (phase == Phase.WAITING) {
            remaining = Math.min(remaining, interval);
        }
    }

    /**
     * Checks whether this hazard can advance.
     *
     * @return whether the hazard is enabled
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Gets the current stage of the hazard.
     *
     * @return waiting, warning, or impact stage
     */
    public Phase getPhase() {
        return phase;
    }

    /**
     * Gets the target for rendering or reservation.
     *
     * @return an independent copy of the target, or null while waiting
     */
    public Point getTarget() {
        return target == null ? null : new Point(target);
    }

    /**
     * Gets the current stage timer.
     *
     * @return gameplay seconds remaining in the current stage
     */
    public double getRemainingSeconds() {
        return remaining;
    }

    /**
     * Gets the configured warning duration.
     *
     * @return total warning duration in gameplay seconds
     */
    public double getWarningSeconds() {
        return warningSeconds;
    }

    /**
     * Checks whether the hazard is impacting a cell.
     *
     * @param position cell to check
     * @return whether the position is the target of an enabled hazard in its impact stage
     */
    public boolean isDangerous(Point position) {
        return enabled && phase == Phase.IMPACT && target.equals(position);
    }

    /** Clears the target and starts the configured waiting interval. */
    public void reset() {
        reset(interval);
    }

    /**
     * Clears the target and starts a custom initial delay.
     *
     * @param initialDelay gameplay seconds before the next warning
     * @throws IllegalArgumentException if the delay is nonpositive or nonfinite
     */
    void reset(double initialDelay) {
        requirePositiveTime(initialDelay);
        phase = Phase.WAITING;
        remaining = initialDelay;
        target = null;
    }

    /**
     * Validates a hazard duration.
     *
     * @param seconds gameplay seconds to validate
     * @throws IllegalArgumentException if the duration is nonpositive or nonfinite
     */
    private static void requirePositiveTime(double seconds) {
        if (!Double.isFinite(seconds) || seconds <= 0) {
            throw new IllegalArgumentException("Hazard timing must be positive and finite");
        }
    }
}
