package com.comp2042;

import javafx.scene.image.Image;

import java.awt.*;
import java.util.Random;
import java.util.ArrayList;

/** A scoring coin placed at a randomly selected free grid cell. */
public class Coin {
    /** Cell occupied by this coin. */
    private Point pos;
    /** Red coin sprite shared by all ordinary coins. */
    private static final Image image = new Image("resources/views/res/redcoin.png", 64, 64, true, false);

    /**
     * Places a coin away from the snake and walls.
     *
     * @param x board width in cells
     * @param y board height in cells
     * @param snek player snake whose cells are excluded
     * @param obstacle board walls whose cells are excluded
     * @throws IllegalStateException if no free cell remains
     */
    public Coin(int x, int y, Snake snek, Obstacle obstacle) {
        this(x, y, snek, obstacle, null);
    }

    /**
     * Places a coin while leaving one reserved cell free.
     *
     * @param x board width in cells
     * @param y board height in cells
     * @param snek player snake whose cells are excluded
     * @param obstacle board walls whose cells are excluded
     * @param reservedPosition reserved cell, or {@code null} if there is none
     * @throws IllegalStateException if no free cell remains
     */
    public Coin(int x, int y, Snake snek, Obstacle obstacle, Point reservedPosition) {
        this(x, y, snek, obstacle, reservedPosition, java.util.List.of());
    }

    /**
     * Places a coin away from the player, walls, pickup, and reserved seasonal cells.
     *
     * @param x board width in cells
     * @param y board height in cells
     * @param snek player snake whose cells are excluded
     * @param obstacle board walls whose cells are excluded
     * @param reservedPosition reserved cell, or {@code null} if there is none
     * @param reservedCells additional cells excluded by the current phase
     * @throws IllegalStateException if no free cell remains
     */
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

    /**
     * Returns the coin location.
     *
     * @return a copy of the occupied grid cell
     */
    public Point getPos() {
        return new Point(pos);
    }

    /**
     * Returns the coin's base score value.
     *
     * @return points before applying multipliers
     */
    public int getPoints() {
        int points = 5;
        return points;
    }

    /**
     * Returns the sprite used to draw the coin.
     *
     * @return the shared coin image
     */
    public Image getImage() {
        return image;
    }
}
