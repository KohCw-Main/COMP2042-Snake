package com.comp2042;

/** Active effects for one round, advanced only while gameplay is running. */
public class PowerUpState {
    public static final double WRAP_SECONDS = 10;
    public static final double SLOW_SECONDS = 15;
    public static final double BREAK_SECONDS = 5;
    public static final double SCORE_SECONDS = 30;

    private boolean shield;
    private double wrapSeconds;
    private double slowSeconds;
    private double breakSeconds;
    private double scoreSeconds;
    private double scoreMultiplier = 1;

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

    private double remaining(double duration, double elapsed) {
        double remaining = duration - elapsed;
        // Treat floating-point residue from repeated movement ticks as expired.
        return remaining > 1e-9 ? remaining : 0;
    }

    public boolean hasShield() {
        return shield;
    }

    public boolean consumeShield() {
        boolean protectedHit = shield;
        shield = false;
        return protectedHit;
    }

    public double getWrapSeconds() {
        return wrapSeconds;
    }

    public boolean hasWrap() {
        return wrapSeconds > 0;
    }

    public double getSlowSeconds() {
        return slowSeconds;
    }

    public double getSpeedFactor() {
        return slowSeconds > 0 ? 0.5 : 1;
    }

    public double getBreakSeconds() {
        return breakSeconds;
    }

    public boolean hasBreak() {
        return breakSeconds > 0;
    }

    public double getScoreSeconds() {
        return scoreSeconds;
    }

    public double getScoreMultiplier() {
        return scoreMultiplier;
    }

    public void reset() {
        shield = false;
        wrapSeconds = 0;
        slowSeconds = 0;
        breakSeconds = 0;
        scoreSeconds = 0;
        scoreMultiplier = 1;
    }
}

