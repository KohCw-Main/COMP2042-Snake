package com.comp2042;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpringChallengeTest {
    @Test
    void waitingForTheFirstCoinDoesNotSpendTheDeadline() {
        SpringChallenge spring = new SpringChallenge();

        spring.advance(100, 0);

        assertEquals(1, spring.getRoundNumber());
        assertEquals(0, spring.getCoins());
        assertEquals(10, spring.getRemainingSeconds());
        assertFalse(spring.isActive());
        assertFalse(spring.isExpired());
        assertFalse(spring.isComplete());

        spring.collectCoin();

        assertEquals(1, spring.getCoins());
        assertEquals(10, spring.getRemainingSeconds());
        assertTrue(spring.isActive());
    }

    @Test
    void eachCollectedCoinRefreshesTheWholeDeadline() {
        SpringChallenge spring = new SpringChallenge();
        spring.collectCoin();
        spring.advance(9.5, 0);
        assertEquals(0.5, spring.getRemainingSeconds(), 1e-9);

        spring.collectCoin();

        assertEquals(2, spring.getCoins());
        assertEquals(10, spring.getRemainingSeconds());
        spring.advance(1.25, 0);
        assertEquals(8.75, spring.getRemainingSeconds(), 1e-9);
    }

    @Test
    void deadlineExpiresAtTenSecondsAndCannotBeRevivedByALateCoin() {
        SpringChallenge spring = new SpringChallenge();
        spring.collectCoin();
        spring.advance(9.999, 0);
        assertFalse(spring.isExpired());

        spring.advance(0.001, 0);

        assertEquals(0, spring.getRemainingSeconds());
        assertTrue(spring.isExpired());
        assertFalse(spring.isActive());
        spring.collectCoin();
        spring.advance(20, 0);
        assertEquals(1, spring.getCoins());
        assertEquals(0, spring.getRemainingSeconds());
        assertFalse(spring.isComplete());
    }

    @Test
    void fractionalMovementIntervalsExpireWithoutFloatingPointResidue() {
        SpringChallenge spring = new SpringChallenge();
        spring.collectCoin();

        for (int tick = 0; tick < 85; tick++) {
            spring.advance(1 / 8.5, 0);
        }

        assertEquals(0, spring.getRemainingSeconds());
        assertTrue(spring.isExpired());
    }

    @Test
    void slowTimeHalvesDrainAndHandlesAnEffectExpiringPartwayThroughAnInterval() {
        SpringChallenge spring = new SpringChallenge();
        spring.collectCoin();
        spring.advance(4, 15);
        assertEquals(8, spring.getRemainingSeconds());

        spring.advance(2, 1);

        assertEquals(6.5, spring.getRemainingSeconds());
        spring.advance(2, 0);
        assertEquals(4.5, spring.getRemainingSeconds());
    }

    @Test
    void fullySlowedDeadlineLastsTwentySeconds() {
        SpringChallenge spring = new SpringChallenge();
        spring.collectCoin();
        spring.advance(19.5, 30);
        assertFalse(spring.isExpired());
        assertEquals(0.25, spring.getRemainingSeconds());

        spring.advance(0.5, 10.5);

        assertTrue(spring.isExpired());
    }

    @Test
    void thirtiethCoinCompletesThePhaseAndNextRoundStartsInactive() {
        SpringChallenge spring = new SpringChallenge();
        for (int coin = 1; coin <= 29; coin++) {
            spring.collectCoin();
        }
        assertFalse(spring.isComplete());
        spring.advance(9, 0);

        spring.collectCoin();

        assertEquals(30, spring.getCoins());
        assertTrue(spring.isComplete());
        assertFalse(spring.isActive());
        spring.collectCoin();
        spring.advance(100, 0);
        assertEquals(30, spring.getCoins());
        assertEquals(10, spring.getRemainingSeconds());
        assertFalse(spring.isExpired());

        spring.nextRound();

        assertEquals(2, spring.getRoundNumber());
        assertEquals(0, spring.getCoins());
        assertEquals(10, spring.getRemainingSeconds());
        assertFalse(spring.isActive());
        assertFalse(spring.isComplete());
        spring.advance(100, 0);
        spring.collectCoin();
        assertTrue(spring.isActive());
        assertEquals(1, spring.getCoins());
    }

    @Test
    void resetClearsBothProgressAndRoundNumber() {
        SpringChallenge spring = new SpringChallenge();
        spring.nextRound();
        spring.collectCoin();
        spring.advance(10, 0);
        assertTrue(spring.isExpired());

        spring.reset();

        assertEquals(1, spring.getRoundNumber());
        assertEquals(0, spring.getCoins());
        assertEquals(10, spring.getRemainingSeconds());
        assertFalse(spring.isActive());
        assertFalse(spring.isExpired());
        assertFalse(spring.isComplete());
    }

    @Test
    void invalidDurationsAreRejectedBeforeAndAfterActivation() {
        SpringChallenge spring = new SpringChallenge();
        double[] invalid = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (boolean active : new boolean[]{false, true}) {
            if (active) {
                spring.collectCoin();
            }
            for (double value : invalid) {
                assertThrows(IllegalArgumentException.class, () -> spring.advance(value, 0));
                assertThrows(IllegalArgumentException.class, () -> spring.advance(0, value));
            }
        }
        assertEquals(10, spring.getRemainingSeconds());
        spring.advance(0, 0);
        assertEquals(10, spring.getRemainingSeconds());
    }
}
