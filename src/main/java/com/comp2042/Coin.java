package com.comp2042;

import javafx.scene.image.Image;

import java.awt.*;
import java.util.Random;
import java.util.ArrayList;

public class Coin {
    private Point pos;
    private static final Image image = new Image("resources/views/res/redcoin.png", 64, 64, true, false);

    public Coin(int x, int y, Snake snek, Obstacle obstacle) {
        this(x, y, snek, obstacle, null);
    }

    public Coin(int x, int y, Snake snek, Obstacle obstacle, Point reservedPosition) {
        this(x, y, snek, obstacle, reservedPosition, java.util.List.of());
    }

    public Coin(int x, int y, Snake snek, Obstacle obstacle, Point reservedPosition,
                java.util.Collection<Point> reservedCells) {
        var occupied = new java.util.HashSet<>(snek.getBody());
        occupied.add(snek.getHead());
        occupied.addAll(obstacle.getObstacles());
        occupied.add(reservedPosition);
        occupied.addAll(reservedCells);
        var available = new ArrayList<Point>();
        for (int column = 0; column < x; column++) {
            for (int row = 0; row < y; row++) {
                Point cell = new Point(column, row);
                if (!occupied.contains(cell)) {
                    available.add(cell);
                }
            }
        }
        if (available.isEmpty()) {
            throw new IllegalStateException("No free cell for a scoring coin");
        }
        pos = available.get(new Random().nextInt(available.size()));
    }

    public Point getPos() {
        return new Point(pos);
    }

    public int getPoints() {
        int points = 5;
        return points;
    }

    public Image getImage() {
        return image;
    }
}
