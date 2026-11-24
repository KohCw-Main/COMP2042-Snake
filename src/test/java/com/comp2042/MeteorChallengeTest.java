package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class MeteorChallengeTest {
    private static final class FirstCell extends Random {
        @Override
        public int nextInt(int bound) {
            return 0;
        }
    }

    @Test
    void warningBecomesBriefImpactThenClearsWithoutChangingObstacles() {
        Obstacle obstacles = new Obstacle(5, 5);
        obstacles.getObstacles().add(new Point(0, 0));
        var original = new ArrayList<>(obstacles.getObstacles());
        MeteorChallenge meteors = new MeteorChallenge(5, 5, true, 'N', new FirstCell());

        meteors.advance(6, obstacles);

        assertEquals(MeteorChallenge.Phase.WARNING, meteors.getPhase());
        assertEquals(2.5, meteors.getRemainingSeconds(), 1e-9);
        Point target = meteors.getTarget();
        assertEquals(new Point(0, 1), target);
        assertFalse(meteors.isDangerous(target));

        meteors.advance(2.5, obstacles);

        assertEquals(MeteorChallenge.Phase.IMPACT, meteors.getPhase());
        assertEquals(0.75, meteors.getRemainingSeconds(), 1e-9);
        assertTrue(meteors.isDangerous(target));
        assertFalse(meteors.isDangerous(new Point(4, 4)));

        meteors.advance(0.75, obstacles);

        assertEquals(MeteorChallenge.Phase.WAITING, meteors.getPhase());
        assertNull(meteors.getTarget());
        assertFalse(meteors.isDangerous(target));
        assertEquals(6, meteors.getRemainingSeconds(), 1e-9);
        assertEquals(original, obstacles.getObstacles());
    }

    @Test
    void phaseTransitionsPreserveElapsedTimeBeyondTheBoundary() {
        Obstacle obstacles = new Obstacle(5, 5);
        MeteorChallenge meteors = new MeteorChallenge(5, 5, true, 'N', new FirstCell());

        meteors.advance(8, obstacles);
        assertEquals(MeteorChallenge.Phase.WARNING, meteors.getPhase());
        assertEquals(0.5, meteors.getRemainingSeconds(), 1e-9);

        meteors.advance(0.6, obstacles);
        assertEquals(MeteorChallenge.Phase.IMPACT, meteors.getPhase());
        assertEquals(0.65, meteors.getRemainingSeconds(), 1e-9);

        meteors.advance(0.65, obstacles);
        assertEquals(MeteorChallenge.Phase.WAITING, meteors.getPhase());
        assertEquals(6, meteors.getRemainingSeconds(), 1e-9);
    }

    @ParameterizedTest
    @CsvSource({"E,8", "N,6", "H,4"})
    void difficultyControlsTheWaitingInterval(char difficulty, double interval) {
        MeteorChallenge meteors = new MeteorChallenge(5, 5, true, difficulty, new FirstCell());
        assertTrue(meteors.isEnabled());
        assertEquals(interval, meteors.getRemainingSeconds());
        meteors.advance(interval, new Obstacle(5, 5));
        assertEquals(MeteorChallenge.Phase.WARNING, meteors.getPhase());
    }

    @Test
    void disabledChallengeNeverCreatesATarget() {
        MeteorChallenge meteors = new MeteorChallenge(5, 5, false, 'N', new FirstCell());
        meteors.advance(100, new Obstacle(5, 5));
        assertEquals(MeteorChallenge.Phase.WAITING, meteors.getPhase());
        assertEquals(6, meteors.getRemainingSeconds());
        assertNull(meteors.getTarget());
        assertFalse(meteors.isDangerous(new Point(0, 0)));
    }

    @Test
    void skipsATargetWhenEveryCellIsBlocked() {
        Obstacle obstacles = new Obstacle(2, 2);
        for (int x = 0; x < 2; x++) {
            for (int y = 0; y < 2; y++) {
                obstacles.getObstacles().add(new Point(x, y));
            }
        }
        MeteorChallenge meteors = new MeteorChallenge(2, 2, true, 'H', new FirstCell());

        meteors.advance(4, obstacles);

        assertNull(meteors.getTarget());
        assertEquals(MeteorChallenge.Phase.WAITING, meteors.getPhase());
        assertEquals(4, meteors.getRemainingSeconds());
    }

    @Test
    void returnedTargetIsDefensiveAndResetStartsANewCountdown() {
        MeteorChallenge meteors = new MeteorChallenge(5, 5, true, 'N', new FirstCell());
        meteors.advance(7, new Obstacle(5, 5));
        Point target = meteors.getTarget();
        target.setLocation(99, 99);
        assertEquals(new Point(0, 0), meteors.getTarget());

        meteors.reset();

        assertEquals(MeteorChallenge.Phase.WAITING, meteors.getPhase());
        assertNull(meteors.getTarget());
        assertEquals(6, meteors.getRemainingSeconds());
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsInvalidElapsedTime(double seconds) {
        MeteorChallenge meteors = new MeteorChallenge(5, 5, true, 'N', new FirstCell());
        assertThrows(IllegalArgumentException.class,
                () -> meteors.advance(seconds, new Obstacle(5, 5)));
        assertEquals(6, meteors.getRemainingSeconds());
    }
}

