package com.comp2042;

import java.awt.Point;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AutumnChallengeTest {
    private static final double TOLERANCE = 1e-9;
    private final Obstacle obstacles = new Obstacle(5, 5);
    private final AutumnChallenge autumn = new AutumnChallenge(5, 5, new Random() {
        @Override
        public int nextInt(int bound) {
            return 0;
        }
    });

    @Test
    void overlappingWarningsAvoidSharedTargetsAndWalls() {
        obstacles.getObstacles().add(new Point(0, 0));
        autumn.activate();
        MeteorChallenge firstMeteor = autumn.getMeteors().getFirst();
        MeteorChallenge secondMeteor = autumn.getMeteors().get(1);
        MeteorChallenge leaves = autumn.getLeaves().getFirst();

        autumn.advance(1, obstacles, null);
        assertEquals(MeteorChallenge.Phase.WARNING, firstMeteor.getPhase());
        assertEquals(0.9, firstMeteor.getRemainingSeconds(), TOLERANCE);
        assertEquals(MeteorChallenge.Phase.WAITING, secondMeteor.getPhase());
        assertEquals(MeteorChallenge.Phase.WAITING, leaves.getPhase());
        assertEquals(new Point(0, 1), firstMeteor.getTarget());

        autumn.advance(0.8, obstacles, null);
        assertEquals(MeteorChallenge.Phase.WARNING, leaves.getPhase());
        assertEquals(0.7, leaves.getRemainingSeconds(), TOLERANCE);
        assertEquals(new Point(0, 2), secondMeteor.getTarget());
        assertEquals(new Point(0, 3), leaves.getTarget());
        assertFalse(autumn.isDangerous(firstMeteor.getTarget()));
        assertFalse(autumn.isDangerous(leaves.getTarget()));

        autumn.advance(0.7, obstacles, null);
        assertTrue(autumn.isDangerous(firstMeteor.getTarget()));
        assertTrue(autumn.isDangerous(leaves.getTarget()));
        assertFalse(autumn.isDangerous(new Point(0, 0)));

        autumn.advance(0.15, obstacles, null);
        assertEquals(MeteorChallenge.Phase.WAITING, firstMeteor.getPhase());
        assertEquals(2, firstMeteor.getRemainingSeconds(), TOLERANCE);
        assertEquals(MeteorChallenge.Phase.IMPACT, leaves.getPhase());
    }

    @Test
    void meteorsLandInSevenWavesWithTwoImpactsInTheMiddleWave() {
        assertBarrageSchedule(autumn.getMeteors(), 1.9, 3.65 / 7, 0.9);
    }

    @Test
    void leavesLandInSevenWavesWithTwoImpactsInTheMiddleWave() {
        assertBarrageSchedule(autumn.getLeaves(), 2.5, 2.95 / 7, 0.7);
    }

    @Test
    void reportsAnImpactEvenIfAnUpdateWouldHavePassedTheImpactAndPhaseEnd() {
        autumn.activate();
        Point head = new Point(0, 0);

        assertTrue(autumn.advance(60, obstacles, head));
        assertTrue(autumn.isDangerous(head));
        assertFalse(autumn.isComplete());
        assertEquals(28.1, autumn.getRemainingSeconds(), TOLERANCE);
        assertFalse(autumn.advance(0.1, obstacles, head));
    }

    @Test
    void completesAfterThirtyRunningSecondsAndResetsEveryBarrage() {
        assertFalse(autumn.advance(100, obstacles, null));
        assertFalse(autumn.isActive());
        assertEquals(30, autumn.getRemainingSeconds(), TOLERANCE);

        autumn.activate();
        autumn.advance(29.9, obstacles, null);
        assertTrue(autumn.isActive());
        assertEquals(0.1, autumn.getRemainingSeconds(), TOLERANCE);
        autumn.advance(0.1, obstacles, null);
        assertTrue(autumn.isComplete());
        assertFalse(autumn.isActive());

        autumn.reset();
        assertFalse(autumn.isComplete());
        for (List<MeteorChallenge> group : List.of(autumn.getMeteors(), autumn.getLeaves())) {
            for (MeteorChallenge barrage : group) {
                assertFalse(barrage.isEnabled());
                assertNull(barrage.getTarget());
            }
        }
        assertEquals(30, autumn.getRemainingSeconds(), TOLERANCE);
    }

    private void assertBarrageSchedule(List<MeteorChallenge> group, double firstImpact,
                                      double spacing, double warningSeconds) {
        autumn.activate();
        assertEquals(8, group.size());
        autumn.advance(firstImpact, obstacles, null);

        // The final entry checks that the first wave repeats after one full cycle.
        for (int impacts : new int[]{1, 1, 1, 2, 1, 1, 1, 1}) {
            var newlyHit = group.stream()
                    .filter(barrage -> barrage.getPhase() == MeteorChallenge.Phase.IMPACT)
                    .filter(barrage -> barrage.getRemainingSeconds() >= MeteorChallenge.IMPACT_SECONDS - TOLERANCE)
                    .toList();
            assertEquals(impacts, newlyHit.size());
            var targets = new HashSet<Point>();
            for (MeteorChallenge barrage : newlyHit) {
                assertEquals(warningSeconds, barrage.getWarningSeconds(), TOLERANCE);
                assertTrue(autumn.isDangerous(barrage.getTarget()));
                assertTrue(targets.add(barrage.getTarget()), "Paired targets must be distinct");
            }
            autumn.advance(spacing, obstacles, null);
        }
    }
}
