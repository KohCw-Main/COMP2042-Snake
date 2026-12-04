package com.comp2042;

/** Active effects for one round, advanced only while gameplay is running. */
public class PowerUpState {
    /** Duration of edge wrapping in gameplay seconds. */
    public static final double WRAP_SECONDS = 10;
    /** Duration of slowed movement in gameplay seconds. */
    public static final double SLOW_SECONDS = 15;
    /** Duration of wall breaking in gameplay seconds. */
    public static final double BREAK_SECONDS = 5;
    /** Duration of a score boost in gameplay seconds. */
    public static final double SCORE_SECONDS = 30;

    /** Whether one hit can be absorbed. */
    private boolean shield;
    /** Gameplay seconds of wrapping remaining. */
    private double wrapSeconds;
    /** Gameplay seconds of slowed movement remaining. */
    private double slowSeconds;
    /** Gameplay seconds of wall breaking remaining. */
    private double breakSeconds;
    /** Gameplay seconds of the score boost remaining. */
    private double scoreSeconds;
    /** Current multiplier for awarded points. */
    private double scoreMultiplier = 1;

    /** Creates a state with no active effects and the base score multiplier. */
    public PowerUpState() { }

    /**
     * Applies a pickup or refreshes its duration. A weaker score boost leaves an active stronger boost in place.
     *
     * @param type pickup collected by the player
     */
    public void activate(PowerUpType type) {
        switch (type) {
            case SHIELD -> shield = true;
            case WRAP -> wrapSeconds = WRAP_SECONDS;
            case SLOW -> slowSeconds = SLOW_SECONDS;
            case BREAK -> breakSeconds = BREAK_SECONDS;
            case SCORE_1_1, SCORE_1_5, SCORE_2 -> {
                double multiplier = type.getScoreMultiplier();
                if (multiplier >= scoreMultiplier) {
                    scoreMultiplier = multiplier;
                    scoreSeconds = SCORE_SECONDS;
                }
            }
        }
    }

    /**
     * Decreases active timers and restores the base multiplier when the score boost expires.
     *
     * @param seconds elapsed gameplay time in seconds
     * @throws IllegalArgumentException if the elapsed time is negative or nonfinite
     */
    public void advance(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Elapsed time must be finite and nonnegative");
        }
        wrapSeconds = remaining(wrapSeconds, seconds);
        slowSeconds = remaining(slowSeconds, seconds);
        breakSeconds = remaining(breakSeconds, seconds);
        scoreSeconds = remaining(scoreSeconds, seconds);
        if (scoreSeconds == 0) {
            scoreMultiplier = 1;
        }
    }

    /**
     * Subtracts elapsed time and treats near-zero rounding residue as expired.
     *
     * @param duration seconds remaining before the update
     * @param elapsed seconds elapsed in the update
     * @return the remaining duration, or zero when the effect expires
     */
    private double remaining(double duration, double elapsed) {
        double remaining = duration - elapsed;
        // Treat floating-point residue from repeated movement ticks as expired.
        return remaining > 1e-9 ? remaining : 0;
    }

    /**
     * Checks whether a shield is ready to absorb a hit.
     *
     * @return whether a shield is active
     */
    public boolean hasShield() {
        return shield;
    }

    /**
     * Removes the shield if a hit can be absorbed.
     *
     * @return whether the shield absorbed the hit
     */
    public boolean consumeShield() {
        boolean protectedHit = shield;
        shield = false;
        return protectedHit;
    }

    /**
     * Reports the remaining timed Wrap effect.
     *
     * @return seconds of wrapping left, or zero when inactive
     */
    public double getWrapSeconds() {
        return wrapSeconds;
    }

    /**
     * Checks the timed Wrap effect.
     *
     * @return whether the Wrap pickup is active
     */
    public boolean hasWrap() {
        return wrapSeconds > 0;
    }

    /**
     * Reports the remaining Slow effect.
     *
     * @return seconds of slowed movement left, or zero when inactive
     */
    public double getSlowSeconds() {
        return slowSeconds;
    }

    /**
     * Determines how the Slow effect changes movement speed.
     *
     * @return {@code 0.5} while Slow is active, or {@code 1.0} at normal speed
     */
    public double getSpeedFactor() {
        return slowSeconds > 0 ? 0.5 : 1;
    }

    /**
     * Reports the remaining Break effect.
     *
     * @return seconds of wall breaking left, or zero when inactive
     */
    public double getBreakSeconds() {
        return breakSeconds;
    }

    /**
     * Checks the timed Break effect.
     *
     * @return whether the snake can break walls on contact
     */
    public boolean hasBreak() {
        return breakSeconds > 0;
    }

    /**
     * Reports the remaining score boost.
     *
     * @return seconds of boosted scoring left, or zero when inactive
     */
    public double getScoreSeconds() {
        return scoreSeconds;
    }

    /**
     * Determines the point value multiplier for a coin.
     *
     * @return the active score multiplier, or {@code 1.0} when inactive
     */
    public double getScoreMultiplier() {
        return scoreMultiplier;
    }

    /** Clears the shield, restores the base multiplier, and expires every timed effect. */
    public void reset() {
        shield = false;
        wrapSeconds = 0;
        slowSeconds = 0;
        breakSeconds = 0;
        scoreSeconds = 0;
        scoreMultiplier = 1;
    }
}

