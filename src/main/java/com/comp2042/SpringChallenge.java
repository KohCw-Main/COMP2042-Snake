package com.comp2042;

/** Coin progress and the refreshable deadline for one Unlimited Spring phase. */
public final class SpringChallenge {
    /** Number of coins needed to complete Spring. */
    public static final int COIN_GOAL = 15;
    /** Seconds available at the start of each coin deadline. */
    public static final double COIN_SECONDS = 5;

    /** Coins collected in this Spring. */
    private int coins;
    /** Time left on the current deadline. */
    private double remainingSeconds = COIN_SECONDS;
    /** Number of the current Unlimited cycle, starting at one. */
    private int roundNumber = 1;

    /** Creates the first Spring with the countdown waiting for a coin. */
    public SpringChallenge() { }

    /** Counts a coin and starts or refreshes the deadline, unless the phase has ended. */
    public void collectCoin() {
        if (isExpired() || isComplete()) {
            return;
        }
        coins++;
        remainingSeconds = COIN_SECONDS;
    }

    /**
     * Advances a running deadline by elapsed gameplay time. Slow Time halves its drain
     * for the portion of this interval during which the effect was still active.
     *
     * @param seconds elapsed gameplay seconds, excluding pauses
     * @param slowSecondsRemaining Slow Time seconds remaining at the start of the interval
     * @throws IllegalArgumentException if either duration is negative or nonfinite
     */
    public void advance(double seconds, double slowSecondsRemaining) {
        if (!Double.isFinite(seconds) || seconds < 0
                || !Double.isFinite(slowSecondsRemaining) || slowSecondsRemaining < 0) {
            throw new IllegalArgumentException("Durations must be finite and nonnegative");
        }
        if (!isActive()) {
            return;
        }
        double slowedSeconds = Math.min(seconds, slowSecondsRemaining);
        double elapsed = seconds - slowedSeconds * 0.5;
        double remaining = remainingSeconds - elapsed;
        remainingSeconds = remaining > 1e-9 ? remaining : 0;
    }

    /**
     * Checks whether the coin deadline is running.
     *
     * @return whether at least one coin was collected and Spring has yet to end
     */
    public boolean isActive() {
        return coins > 0 && !isComplete() && !isExpired();
    }

    /**
     * Checks the coin goal independently of score multipliers.
     *
     * @return whether the required number of coins was collected
     */
    public boolean isComplete() {
        return coins >= COIN_GOAL;
    }

    /**
     * Checks for a missed coin deadline.
     *
     * @return whether the deadline reached zero after the first coin
     */
    public boolean isExpired() {
        return coins > 0 && remainingSeconds == 0;
    }

    /**
     * Gets the current phase progress.
     *
     * @return coins collected in this Spring
     */
    public int getCoins() {
        return coins;
    }

    /**
     * Gets the current deadline.
     *
     * @return gameplay seconds available to collect the next coin
     */
    public double getRemainingSeconds() {
        return remainingSeconds;
    }

    /**
     * Gets the current cycle number.
     *
     * @return one-based Unlimited cycle number
     */
    public int getRoundNumber() {
        return roundNumber;
    }

    /** Increments the cycle number and prepares another inactive Spring phase. */
    public void nextRound() {
        roundNumber++;
        clearProgress();
    }

    /** Starts a new run at its first inactive Spring phase. */
    public void reset() {
        roundNumber = 1;
        clearProgress();
    }

    /** Clears coin progress and restores the full deadline. */
    private void clearProgress() {
        coins = 0;
        remainingSeconds = COIN_SECONDS;
    }
}
