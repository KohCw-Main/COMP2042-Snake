package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;

/** A special pickup separate from the scoring coin. */
public class PowerUpPickup {
    private final PowerUpType type;
    private final Point position;

    public PowerUpPickup(PowerUpType type, Point position) {
        this.type = type;
        this.position = new Point(position);
    }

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

    public PowerUpType getType() {
        return type;
    }

    public Point getPos() {
        return new Point(position);
    }
}

