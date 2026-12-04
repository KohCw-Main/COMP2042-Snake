package com.comp2042;

/** Defines pickup effects, score multipliers, and spawn weights by mode and season. */
public enum PowerUpType {
    /** Multiplies coin points by 1.1. */
    SCORE_1_1(24, 18, 0, 1.1),
    /** Temporarily allows the snake to cross board edges. */
    WRAP(20, 15, 0),
    /** Multiplies coin points by 1.5. */
    SCORE_1_5(12, 10, 0, 1.5),
    /** Temporarily halves movement speed. */
    SLOW(10, 9, 0),
    /** Absorbs one collision. */
    SHIELD(8, 8, 4),
    /** Doubles the points of each coin collected while active. */
    SCORE_2(4, 5, 0, 2.0),
    /** Temporarily allows the snake to break walls on contact. */
    BREAK(0, 3, 1);

    /** Default Unlimited spawn weight out of 100. */
    private final int spawnPercent;
    /** Classic spawn weight out of 100. */
    private final int classicSpawnPercent;
    /** Summer spawn weight out of 100. */
    private final int summerSpawnPercent;
    /** Factor applied to points when this pickup is a score boost. */
    private final double scoreMultiplier;

    /**
     * Defines a pickup with no score multiplier.
     *
     * @param spawnPercent default Unlimited spawn weight
     * @param classicSpawnPercent Classic spawn weight
     * @param summerSpawnPercent Summer spawn weight
     */
    PowerUpType(int spawnPercent, int classicSpawnPercent, int summerSpawnPercent) {
        this(spawnPercent, classicSpawnPercent, summerSpawnPercent, 1);
    }

    /**
     * Defines a pickup with its spawn weights and multiplier.
     *
     * @param spawnPercent default Unlimited spawn weight
     * @param classicSpawnPercent Classic spawn weight
     * @param summerSpawnPercent Summer spawn weight
     * @param scoreMultiplier factor applied to awarded points
     */
    PowerUpType(int spawnPercent, int classicSpawnPercent, int summerSpawnPercent, double scoreMultiplier) {
        this.spawnPercent = spawnPercent;
        this.classicSpawnPercent = classicSpawnPercent;
        this.summerSpawnPercent = summerSpawnPercent;
        this.scoreMultiplier = scoreMultiplier;
    }

    /**
     * Reports the default Unlimited weight.
     *
     * @return the spawn weight out of 100 before seasonal rules
     */
    public int getSpawnPercent() {
        return spawnPercent;
    }

    /**
     * Looks up a pickup's base weight by mode.
     *
     * @param mode mode whose base weight to use
     * @return the Classic or default Unlimited spawn weight out of 100
     */
    public int getSpawnPercent(GameMode mode) {
        return mode == GameMode.CLASSIC ? classicSpawnPercent : spawnPercent;
    }

    /**
     * Reports the scoring factor associated with this pickup.
     *
     * @return its score multiplier, or {@code 1.0} for pickups unrelated to scoring
     */
    public double getScoreMultiplier() {
        return scoreMultiplier;
    }

    /**
     * Applies the current mode and season rules to the pickup's spawn weight.
     *
     * @param game active game whose rules determine the weight
     * @return the weight out of 100, including zero when the season excludes this pickup
     */
    public int getSpawnPercent(Game game) {
        if (game.getMode() == GameMode.CLASSIC) {
            return classicSpawnPercent;
        }
        return switch (game.getSeason()) {
            case SUMMER -> summerSpawnPercent;
            case AUTUMN -> this == SLOW ? spawnPercent : 0;
            default -> spawnPercent;
        };
    }
}

