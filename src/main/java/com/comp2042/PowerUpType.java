package com.comp2042;

public enum PowerUpType {
    SCORE_1_1(12, 18, 1.1),
    WRAP(10, 15),
    SCORE_1_5(6, 10, 1.5),
    SLOW(5, 9),
    SHIELD(4, 8),
    SCORE_2(2, 5, 2.0),
    BREAK(1, 3);

    private final int spawnPercent;
    private final int classicSpawnPercent;
    private final double scoreMultiplier;

    PowerUpType(int spawnPercent, int classicSpawnPercent) {
        this(spawnPercent, classicSpawnPercent, 1);
    }

    PowerUpType(int spawnPercent, int classicSpawnPercent, double scoreMultiplier) {
        this.spawnPercent = spawnPercent;
        this.classicSpawnPercent = classicSpawnPercent;
        this.scoreMultiplier = scoreMultiplier;
    }

    public int getSpawnPercent() {
        return spawnPercent;
    }

    public int getSpawnPercent(GameMode mode) {
        return mode == GameMode.CLASSIC ? classicSpawnPercent : spawnPercent;
    }

    public double getScoreMultiplier() {
        return scoreMultiplier;
    }
}

