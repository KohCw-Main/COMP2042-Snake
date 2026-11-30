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
    public static final double SURVIVAL_SECONDS = 30;

    private static final double METEOR_WAIT_SECONDS = 2;
    private static final double LEAF_WAIT_SECONDS = 1.5;
    private static final double METEOR_WARNING_SECONDS = 0.9;
    private static final double LEAF_WARNING_SECONDS = 0.7;
    private static final int SPAWN_SLOTS = 7;
    private static final int PAIRED_SLOT = SPAWN_SLOTS / 2;
    private static final double FIRST_METEOR_SECONDS = 1;
    private static final double FIRST_LEAF_SECONDS = 1.8;
    private static final double CRATER_SECONDS = 2;
    private static final double TIME_TOLERANCE = 1e-9;

    private final List<MeteorChallenge> meteors;
    private final List<MeteorChallenge> leaves;
    private final List<MeteorChallenge> barrages;
    private final Map<Point, Double> craterExpirations = new LinkedHashMap<>();
    private boolean started;
    private double remainingSeconds = SURVIVAL_SECONDS;

    public AutumnChallenge(int width, int height, Random random) {
        meteors = createBarrages(width, height, METEOR_WAIT_SECONDS, METEOR_WARNING_SECONDS, random);
        leaves = createBarrages(width, height, LEAF_WAIT_SECONDS,
                LEAF_WARNING_SECONDS, random);
        var allBarrages = new ArrayList<>(meteors);
        allBarrages.addAll(leaves);
        barrages = List.copyOf(allBarrages);
    }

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

    /** Advances running gameplay and stops at the first impact that hits the head. */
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

    public boolean isDangerous(Point position) {
        return isActive() && (craterExpirations.containsKey(position)
                || barrages.stream().anyMatch(barrage -> barrage.isDangerous(position)));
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

    public List<MeteorChallenge> getMeteors() {
        return meteors;
    }

    public List<MeteorChallenge> getLeaves() {
        return leaves;
    }

    /** Returns copies of the temporary walls left after meteor impacts. */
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
