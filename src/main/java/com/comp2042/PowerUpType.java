package com.comp2042;

public enum PowerUpType {
    SCORE_1_1(12, 1.1),
    WRAP(10),
    SCORE_1_5(6, 1.5),
    SLOW(5),
    SHIELD(4),
    SCORE_2(2, 2.0),
    BREAK(1);

    private final int spawnPercent;
    private final double scoreMultiplier;

    PowerUpType(int spawnPercent) {
        this(spawnPercent, 1);
    }

    PowerUpType(int spawnPercent, double scoreMultiplier) {
        this.spawnPercent = spawnPercent;
        this.scoreMultiplier = scoreMultiplier;
    }

    public int getSpawnPercent() {
        return spawnPercent;
    }

    public double getScoreMultiplier() {
        return scoreMultiplier;
    }
}

