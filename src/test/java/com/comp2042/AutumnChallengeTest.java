package com.comp2042;

import java.awt.Point;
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
    void startsTwoStaggeredWarningsAndAvoidsSharedTargetsAndWalls() {
        obstacles.getObstacles().add(new Point(0, 0));
        autumn.activate();
        MeteorChallenge meteors = autumn.getMeteors();
        MeteorChallenge leaves = autumn.getLeaves();

        autumn.advance(1, obstacles, null);
        assertEquals(MeteorChallenge.Phase.WARNING, meteors.getPhase());
        assertEquals(1.2, meteors.getRemainingSeconds(), TOLERANCE);
        assertEquals(MeteorChallenge.Phase.WAITING, leaves.getPhase());
        assertEquals(new Point(0, 1), meteors.getTarget());

        autumn.advance(0.8, obstacles, null);
        assertEquals(MeteorChallenge.Phase.WARNING, leaves.getPhase());
        assertEquals(1, leaves.getRemainingSeconds(), TOLERANCE);
        assertEquals(new Point(0, 2), leaves.getTarget());
        assertFalse(autumn.isDangerous(meteors.getTarget()));
        assertFalse(autumn.isDangerous(leaves.getTarget()));

        autumn.advance(1, obstacles, null);
        assertTrue(autumn.isDangerous(meteors.getTarget()));
        assertTrue(autumn.isDangerous(leaves.getTarget()));
        assertFalse(autumn.isDangerous(new Point(0, 0)));

        autumn.advance(0.15, obstacles, null);
        assertEquals(MeteorChallenge.Phase.WAITING, meteors.getPhase());
        assertEquals(2, meteors.getRemainingSeconds(), TOLERANCE);
        assertEquals(MeteorChallenge.Phase.IMPACT, leaves.getPhase());
    }

    @Test
    void reportsAnImpactEvenIfAnUpdateWouldHavePassedTheImpactAndPhaseEnd() {
        autumn.activate();
        Point head = new Point(0, 0);

        assertTrue(autumn.advance(60, obstacles, head));
        assertTrue(autumn.isDangerous(head));
        assertFalse(autumn.isComplete());
        assertEquals(27.8, autumn.getRemainingSeconds(), TOLERANCE);
        assertFalse(autumn.advance(0.1, obstacles, head));
    }

    @Test
    void completesAfterThirtyRunningSecondsAndResetsBothBarrages() {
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
        assertFalse(autumn.getMeteors().isEnabled());
        assertFalse(autumn.getLeaves().isEnabled());
        assertNull(autumn.getMeteors().getTarget());
        assertNull(autumn.getLeaves().getTarget());
        assertEquals(30, autumn.getRemainingSeconds(), TOLERANCE);
    }
}
