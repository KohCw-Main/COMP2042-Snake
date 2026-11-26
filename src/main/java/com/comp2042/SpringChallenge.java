package com.comp2042;

/** Coin progress and the refreshable deadline for one Unlimited Spring phase. */
public final class SpringChallenge {
    public static final int COIN_GOAL = 20;
    public static final double COIN_SECONDS = 10;

    private int coins;
    private double remainingSeconds = COIN_SECONDS;
    private int roundNumber = 1;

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
     * The caller omits paused time and supplies Slow Time's duration at interval start.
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

    /** True only while an activated phase is still running. */
    public boolean isActive() {
        return coins > 0 && !isComplete() && !isExpired();
    }

    /** True after the thirtieth collected coin; score multipliers do not affect this goal. */
    public boolean isComplete() {
        return coins >= COIN_GOAL;
    }

    /** True once an activated phase's deadline reaches zero. */
    public boolean isExpired() {
        return coins > 0 && remainingSeconds == 0;
    }

    public int getCoins() {
        return coins;
    }

    /** Returns the deadline available for the next coin, initially the full ten seconds. */
    public double getRemainingSeconds() {
        return remainingSeconds;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    /** Prepares another inactive Spring phase while retaining the phase count. */
    public void nextRound() {
        roundNumber++;
        clearProgress();
    }

    /** Starts a new run at its first inactive Spring phase. */
    public void reset() {
        roundNumber = 1;
        clearProgress();
    }

    private void clearProgress() {
        coins = 0;
        remainingSeconds = COIN_SECONDS;
    }
}
