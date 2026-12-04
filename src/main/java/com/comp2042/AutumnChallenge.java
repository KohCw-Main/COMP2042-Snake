package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Staggered meteor and leaf barrages and the survival countdown for Unlimited Autumn. */
public final class AutumnChallenge {
    /** Active gameplay seconds needed to complete Autumn. */
    public static final double SURVIVAL_SECONDS = 30;

    /** Seconds a meteor waits between an impact ending and its next warning. */
    private static final double METEOR_WAIT_SECONDS = 2;
    /** Seconds a leaf waits between an impact ending and its next warning. */
    private static final double LEAF_WAIT_SECONDS = 1.5;
    /** Seconds a meteor's warning lasts. */
    private static final double METEOR_WARNING_SECONDS = 0.9;
    /** Seconds a leaf's warning lasts. */
    private static final double LEAF_WARNING_SECONDS = 0.7;
    /** Number of staggered waves per barrage cycle. */
    private static final int SPAWN_SLOTS = 7;
    /** Zero-based wave that includes two projectiles. */
    private static final int PAIRED_SLOT = SPAWN_SLOTS / 2;
    /** Delay before the first meteor warning. */
    private static final double FIRST_METEOR_SECONDS = 1;
    /** Delay before the first leaf warning. */
    private static final double FIRST_LEAF_SECONDS = 1.8;
    /** Seconds a crater blocks its cell after the meteor impact ends. */
    private static final double CRATER_SECONDS = 2;
    /** Floating-point tolerance for phase completion and crater expiration. */
    private static final double TIME_TOLERANCE = 1e-9;

    /** Timers for the meteor projectiles. */
    private final List<MeteorChallenge> meteors;
    /** Timers for the leaf projectiles. */
    private final List<MeteorChallenge> leaves;
    /** All projectile timers in the order used to resolve transitions. */
    private final List<MeteorChallenge> barrages;
    /** Crater cells mapped to their expiration time since the start of Autumn. */
    private final Map<Point, Double> craterExpirations = new LinkedHashMap<>();
    /** Whether the barrage schedule has started since the last reset. */
    private boolean started;
    /** Gameplay seconds left until Autumn is complete. */
    private double remainingSeconds = SURVIVAL_SECONDS;

    /**
     * Creates an inactive Autumn phase.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param random source for choosing projectile targets
     */
    public AutumnChallenge(int width, int height, Random random) {
        meteors = createBarrages(width, height, METEOR_WAIT_SECONDS, METEOR_WARNING_SECONDS, random);
        leaves = createBarrages(width, height, LEAF_WAIT_SECONDS,
                LEAF_WARNING_SECONDS, random);
        var allBarrages = new ArrayList<>(meteors);
        allBarrages.addAll(leaves);
        barrages = List.copyOf(allBarrages);
    }

    /**
     * Creates the projectile timers for one hazard type.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param waitSeconds cooldown between projectiles in a timer
     * @param warningSeconds duration of a projectile warning
     * @param random source for choosing projectile targets
     * @return inactive timers for all projectiles in the barrage cycle
     */
    private static List<MeteorChallenge> createBarrages(int width, int height, double waitSeconds,
                                                        double warningSeconds, Random random) {
        var group = new ArrayList<MeteorChallenge>(SPAWN_SLOTS + 1);
        for (int index = 0; index <= SPAWN_SLOTS; index++) {
            group.add(new MeteorChallenge(width, height, false, waitSeconds, warningSeconds, random));
        }
        return List.copyOf(group);
    }

    /** Starts staggered waves of each hazard, with an extra target in the middle wave. */
    public void activate() {
        if (started) {
            return;
        }
        startBarrages(meteors, METEOR_WAIT_SECONDS, FIRST_METEOR_SECONDS);
        startBarrages(leaves, LEAF_WAIT_SECONDS, FIRST_LEAF_SECONDS);
        started = true;
    }

    /**
     * Enables and staggers the timers for one hazard type.
     *
     * @param group projectile timers for this hazard type
     * @param waitSeconds cooldown for a completed impact
     * @param firstDelay seconds before the first warning
     */
    private static void startBarrages(List<MeteorChallenge> group, double waitSeconds, double firstDelay) {
        double spacing = (waitSeconds + group.getFirst().getWarningSeconds()
                + MeteorChallenge.IMPACT_SECONDS) / SPAWN_SLOTS;
        for (int index = 0; index < group.size(); index++) {
            int slot = index > PAIRED_SLOT ? index - 1 : index;
            MeteorChallenge barrage = group.get(index);
            barrage.configure(true, waitSeconds);
            barrage.reset(firstDelay + slot * spacing);
        }
    }

    /**
     * Advances running gameplay up to completion or the first impact that hits the head.
     *
     * @param seconds elapsed gameplay seconds, excluding pauses
     * @param obstacles walls excluded when choosing targets
     * @param playerHead player position to check for new impacts, or null to skip the check
     * @return whether a new impact hit the player head
     * @throws IllegalArgumentException if the duration is negative or nonfinite
     */
    public boolean advance(double seconds, Obstacle obstacles, Point playerHead) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Elapsed time must be finite and nonnegative");
        }
        double elapsed = Math.min(seconds, remainingSeconds);
        while (elapsed > 0 && isActive()) {
            // Process one transition time at a time so warnings can reserve different cells.
            double step = elapsed;
            var reservedTargets = new HashSet<Point>();
            for (MeteorChallenge barrage : barrages) {
                step = Math.min(step, barrage.getRemainingSeconds());
                Point target = barrage.getTarget();
                if (target != null) {
                    reservedTargets.add(target);
                }
            }
            elapsed -= step;
            remainingSeconds = Math.max(0, remainingSeconds - step);
            if (remainingSeconds <= TIME_TOLERANCE) {
                remainingSeconds = 0;
            }
            double phaseSeconds = SURVIVAL_SECONDS - remainingSeconds;
            craterExpirations.values().removeIf(expiration -> expiration <= phaseSeconds + TIME_TOLERANCE);
            reservedTargets.addAll(craterExpirations.keySet());

            boolean hit = false;
            for (MeteorChallenge barrage : barrages) {
                Point previousTarget = barrage.getTarget();
                boolean wasImpact = barrage.getPhase() == MeteorChallenge.Phase.IMPACT;
                hit |= barrage.advance(step, obstacles, reservedTargets, playerHead);
                Point target = barrage.getTarget();
                if (target != null) {
                    reservedTargets.add(target);
                } else if (wasImpact && meteors.contains(barrage)) {
                    // The target remains reserved when an impact becomes a crater.
                    craterExpirations.put(previousTarget, phaseSeconds + CRATER_SECONDS);
                } else if (previousTarget != null) {
                    reservedTargets.remove(previousTarget);
                }
            }
            if (hit) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if a cell is dangerous to enter.
     *
     * @param position cell to check
     * @return whether an impact or crater occupies the cell during active Autumn
     */
    public boolean isDangerous(Point position) {
        return isActive() && (craterExpirations.containsKey(position)
                || barrages.stream().anyMatch(barrage -> barrage.isDangerous(position)));
    }

    /**
     * Checks whether Autumn is running.
     *
     * @return whether Autumn has started and its survival countdown remains above zero
     */
    public boolean isActive() {
        return started && !isComplete();
    }

    /**
     * Checks the survival goal.
     *
     * @return whether the survival countdown has reached zero
     */
    public boolean isComplete() {
        return remainingSeconds == 0;
    }

    /**
     * Gets the remaining survival time.
     *
     * @return gameplay seconds left to survive
     */
    public double getRemainingSeconds() {
        return remainingSeconds;
    }

    /**
     * Gets the meteor state for rendering.
     *
     * @return unmodifiable list of live meteor timers
     */
    public List<MeteorChallenge> getMeteors() {
        return meteors;
    }

    /**
     * Gets the leaf state for rendering.
     *
     * @return unmodifiable list of live leaf timers
     */
    public List<MeteorChallenge> getLeaves() {
        return leaves;
    }

    /**
     * Gets the temporary walls left after meteor impacts.
     *
     * @return copies of current crater cells, or an empty list outside active Autumn
     */
    public List<Point> getCraterCells() {
        return isActive() ? craterExpirations.keySet().stream().map(Point::new).toList() : List.of();
    }

    /** Clears the schedules and prepares a fresh Autumn phase. */
    public void reset() {
        started = false;
        remainingSeconds = SURVIVAL_SECONDS;
        craterExpirations.clear();
        for (MeteorChallenge meteor : meteors) {
            meteor.configure(false, METEOR_WAIT_SECONDS);
        }
        for (MeteorChallenge leaf : leaves) {
            leaf.configure(false, LEAF_WAIT_SECONDS);
        }
    }
}
