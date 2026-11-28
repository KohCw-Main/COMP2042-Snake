package com.comp2042;

public enum PowerUpType {
    SCORE_1_1(24, 18, 12, 1.1),
    WRAP(20, 15, 10),
    SCORE_1_5(12, 10, 6, 1.5),
    SLOW(10, 9, 5),
    SHIELD(8, 8, 4),
    SCORE_2(4, 5, 2, 2.0),
    BREAK(0, 3, 1);

    private final int spawnPercent;
    private final int classicSpawnPercent;
    private final int summerSpawnPercent;
    private final double scoreMultiplier;

    PowerUpType(int spawnPercent, int classicSpawnPercent, int summerSpawnPercent) {
        this(spawnPercent, classicSpawnPercent, summerSpawnPercent, 1);
    }

    PowerUpType(int spawnPercent, int classicSpawnPercent, int summerSpawnPercent, double scoreMultiplier) {
        this.spawnPercent = spawnPercent;
        this.classicSpawnPercent = classicSpawnPercent;
        this.summerSpawnPercent = summerSpawnPercent;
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

    public int getSpawnPercent(Game game) {
        if (game.getMode() == GameMode.CLASSIC) {
            return classicSpawnPercent;
        }
        return switch (game.getSeason()) {
            case SUMMER -> summerSpawnPercent;
            case AUTUMN -> this == SHIELD ? 24 : spawnPercent;
            default -> spawnPercent;
        };
    }
}

