package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Random;

/** Warning and impact timing in gameplay seconds, independent of JavaFX. */
public final class MeteorChallenge {
    public enum Phase {
        WAITING, WARNING, IMPACT
    }

    public static final double WARNING_SECONDS = 2.5;
    public static final double IMPACT_SECONDS = 0.75;

    private final int width;
    private final int height;
    private boolean enabled;
    private double interval;
    private final Random random;
    private Phase phase = Phase.WAITING;
    private double remaining;
    private Point target;

    public MeteorChallenge(int width, int height, boolean enabled, char difficulty, Random random) {
        this.width = width;
        this.height = height;
        this.enabled = enabled;
        this.random = random;
        interval = switch (difficulty) {
            case 'E' -> 8;
            case 'H' -> 4;
            default -> 6;
        };
        remaining = interval;
    }

    public void advance(double seconds, Obstacle obstacles) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Elapsed time must be finite and nonnegative");
        }
        if (!enabled) {
            return;
        }
        double elapsed = seconds;
        while (elapsed > 0) {
            if (elapsed < remaining - 1e-9) {
                remaining -= elapsed;
                return;
            }
            elapsed = Math.max(0, elapsed - remaining);
            switch (phase) {
                case WAITING -> {
                    target = selectTarget(obstacles);
                    if (target == null) {
                        remaining = interval;
                    } else {
                        phase = Phase.WARNING;
                        remaining = WARNING_SECONDS;
                    }
                }
                case WARNING -> {
                    phase = Phase.IMPACT;
                    remaining = IMPACT_SECONDS;
                }
                case IMPACT -> reset();
            }
        }
    }

    private Point selectTarget(Obstacle obstacles) {
        var blocked = new java.util.HashSet<>(obstacles.getObstacles());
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
        if (!Double.isFinite(interval) || interval <= 0) {
            throw new IllegalArgumentException("Meteor interval must be positive and finite");
        }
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

    public boolean isDangerous(Point position) {
        return enabled && phase == Phase.IMPACT && target.equals(position);
    }

    public void reset() {
        phase = Phase.WAITING;
        remaining = interval;
        target = null;
    }
}
