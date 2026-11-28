package com.comp2042;

import java.awt.Point;
import java.util.Random;

/** Two staggered barrages and the survival countdown for one Unlimited Autumn phase. */
public final class AutumnChallenge {
    public static final double SURVIVAL_SECONDS = 30;

    private static final double METEOR_WAIT_SECONDS = 2;
    private static final double LEAF_WAIT_SECONDS = 1.5;
    private static final double METEOR_WARNING_SECONDS = 1.2;
    private static final double LEAF_WARNING_SECONDS = 1;
    private static final double FIRST_METEOR_SECONDS = 1;
    private static final double FIRST_LEAF_SECONDS = 1.8;

    private final MeteorChallenge meteors;
    private final MeteorChallenge leaves;
    private boolean started;
    private double remainingSeconds = SURVIVAL_SECONDS;

    public AutumnChallenge(int width, int height, Random random) {
        meteors = new MeteorChallenge(width, height, false, METEOR_WAIT_SECONDS,
                METEOR_WARNING_SECONDS, random);
        leaves = new MeteorChallenge(width, height, false, LEAF_WAIT_SECONDS,
                LEAF_WARNING_SECONDS, random);
    }

    /** Starts the survival clock and both warning schedules. */
    public void activate() {
        if (started) {
            return;
        }
        meteors.configure(true, METEOR_WAIT_SECONDS);
        meteors.reset(FIRST_METEOR_SECONDS);
        leaves.configure(true, LEAF_WAIT_SECONDS);
        leaves.reset(FIRST_LEAF_SECONDS);
        started = true;
    }

    /** Advances running gameplay and stops at the first impact that hits the head. */
    public boolean advance(double seconds, Obstacle obstacles, Point playerHead) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Elapsed time must be finite and nonnegative");
        }
        double elapsed = Math.min(seconds, remainingSeconds);
        while (elapsed > 0 && isActive()) {
            // Process one transition time at a time so warnings can reserve different cells.
            double step = Math.min(elapsed, Math.min(meteors.getRemainingSeconds(), leaves.getRemainingSeconds()));
            boolean meteorHit = meteors.advance(step, obstacles, leaves.getTarget(), playerHead);
            boolean leafHit = leaves.advance(step, obstacles, meteors.getTarget(), playerHead);
            elapsed -= step;
            remainingSeconds = Math.max(0, remainingSeconds - step);
            if (remainingSeconds <= 1e-9) {
                remainingSeconds = 0;
            }
            if (meteorHit || leafHit) {
                return true;
            }
        }
        return false;
    }

    public boolean isDangerous(Point position) {
        return isActive() && (meteors.isDangerous(position) || leaves.isDangerous(position));
    }

    public boolean isActive() {
        return started && !isComplete();
    }

    public boolean isComplete() {
        return remainingSeconds == 0;
    }

    public double getRemainingSeconds() {
        return remainingSeconds;
    }

    public MeteorChallenge getMeteors() {
        return meteors;
    }

    public MeteorChallenge getLeaves() {
        return leaves;
    }

    /** Clears both schedules and prepares a fresh Autumn phase. */
    public void reset() {
        started = false;
        remainingSeconds = SURVIVAL_SECONDS;
        meteors.configure(false, METEOR_WAIT_SECONDS);
        leaves.configure(false, LEAF_WAIT_SECONDS);
    }
}
