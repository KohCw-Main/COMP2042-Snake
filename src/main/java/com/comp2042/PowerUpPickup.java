package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;

/** A special pickup separate from the scoring coin. */
public class PowerUpPickup {
    /** Effect granted when this pickup is collected. */
    private final PowerUpType type;
    /** Board cell occupied by this pickup. */
    private final Point position;

    /**
     * Creates a pickup for the supplied cell.
     *
     * @param type effect that the pickup grants
     * @param position grid cell, copied before storage
     */
    public PowerUpPickup(PowerUpType type, Point position) {
        this.type = type;
        this.position = new Point(position);
    }

    /**
     * Rolls for a pickup and seeks an empty cell outside the game's reservations.
     *
     * @param game current round supplying the rules and board dimensions
     * @param snake player snake whose cells are excluded
     * @param coin scoring coin whose cell is excluded
     * @param obstacles board walls whose cells are excluded
     * @param random source for the pickup roll and cell selection
     * @return the placed pickup, or {@code null} when the roll or available cells prevent a spawn
     */
    public static PowerUpPickup spawn(Game game, Snake snake, Coin coin,
                                     Obstacle obstacles, Random random) {
        PowerUpType type = rollType(game, obstacles, random);
        if (type == null) {
            return null;
        }
        var occupied = new HashSet<>(snake.getBody());
        occupied.add(snake.getHead());
        occupied.add(coin.getPos());
        occupied.addAll(obstacles.getObstacles());
        occupied.addAll(game.getReservedCells());
        var available = new ArrayList<Point>();
        for (int x = 0; x < game.getWidth(); x++) {
            for (int y = 0; y < game.getHeight(); y++) {
                Point cell = new Point(x, y);
                if (!occupied.contains(cell)) {
                    available.add(cell);
                }
            }
        }
        if (available.isEmpty()) {
            return null;
        }
        return new PowerUpPickup(type, available.get(random.nextInt(available.size())));
    }

    /**
     * Selects a pickup using the current weights and game state.
     *
     * @param game current round supplying the mode, season, and settings
     * @param obstacles current walls, used to determine whether Break is useful
     * @param random source of the weighted roll
     * @return a permitted effect, or {@code null} when nothing spawns
     */
    static PowerUpType rollType(Game game, Obstacle obstacles, Random random) {
        if (!game.isPowerUp() || (game.getMode() == GameMode.UNLIMITED && !game.isPhaseActive())) {
            return null;
        }
        int roll = random.nextInt(100);
        for (PowerUpType type : PowerUpType.values()) {
            roll -= type.getSpawnPercent(game);
            if (roll < 0) {
                if ((type == PowerUpType.WRAP && game.isNoBorder())
                        || (type == PowerUpType.BREAK && obstacles.getObstacles().isEmpty())) {
                    return null;
                }
                return type;
            }
        }
        return null;
    }

    /**
     * Reports the pickup's effect.
     *
     * @return the effect to activate on collection
     */
    public PowerUpType getType() {
        return type;
    }

    /**
     * Reports the pickup's location.
     *
     * @return a copy of the occupied grid cell
     */
    public Point getPos() {
        return new Point(position);
    }
}

