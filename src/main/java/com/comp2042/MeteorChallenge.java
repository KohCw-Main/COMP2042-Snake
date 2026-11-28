package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Warning and impact timing for a falling hazard, measured in gameplay seconds. */
public final class MeteorChallenge {
    public enum Phase {
        WAITING, WARNING, IMPACT
    }

    public static final double WARNING_SECONDS = 2.5;
    public static final double IMPACT_SECONDS = 0.75;

    private final int width;
    private final int height;
    private final double warningSeconds;
    private boolean enabled;
    private double interval;
    private final Random random;
    private Phase phase = Phase.WAITING;
    private double remaining;
    private Point target;

    public MeteorChallenge(int width, int height, boolean enabled, char difficulty, Random random) {
        this(width, height, enabled, switch (difficulty) {
            case 'E' -> 8;
            case 'H' -> 4;
            default -> 6;
        }, WARNING_SECONDS, random);
    }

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

    public void advance(double seconds, Obstacle obstacles) {
        advance(seconds, obstacles, Set.of(), null);
    }

    /** Reports whether a new impact struck the head during this call. */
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

    public boolean isEnabled() {
        return enabled;
    }

    public Phase getPhase() {
        return phase;
    }

    public Point getTarget() {
        return target == null ? null : new Point(target);
    }

    public double getRemainingSeconds() {
        return remaining;
    }

    public double getWarningSeconds() {
        return warningSeconds;
    }

    public boolean isDangerous(Point position) {
        return enabled && phase == Phase.IMPACT && target.equals(position);
    }

    public void reset() {
        reset(interval);
    }

    void reset(double initialDelay) {
        requirePositiveTime(initialDelay);
        phase = Phase.WAITING;
        remaining = initialDelay;
        target = null;
    }

    private static void requirePositiveTime(double seconds) {
        if (!Double.isFinite(seconds) || seconds <= 0) {
            throw new IllegalArgumentException("Hazard timing must be positive and finite");
        }
    }
}
