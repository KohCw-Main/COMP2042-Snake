package com.comp2042;

import javafx.scene.paint.Color;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Random;

/** Stores a round's wall cells and generates wall layouts on the grid. */
public class Obstacle {
    /** Fill color used when drawing walls. */
    private Color color = Color.BLACK;
    /** Mutable cells currently occupied by walls. */
    private ArrayList<Point> obstacles = new ArrayList<>();
    /** Board width in cells. */
    private int x;
    /** Board height in cells. */
    private int y;
    /** Random source used to shuffle wall candidates. */
    private final Random random;

    /**
     * Creates an empty set of walls with a fresh random source.
     *
     * @param x board width in cells
     * @param y board height in cells
     */
    public Obstacle(int x, int y) {
        this(x, y, new Random());
    }

    /**
     * Creates an empty set of walls using a supplied random source.
     *
     * @param x board width in cells
     * @param y board height in cells
     * @param random source for shuffling wall candidates
     */
    Obstacle(int x, int y, Random random) {
        this.x = x;
        this.y = y;
        this.random = random;
    }

    /**
     * Adds walls to available cells up to the requested count.
     *
     * @param snek player snake whose cells are excluded
     * @param coin scoring coin whose cell is excluded
     * @param amount maximum number of walls to add, at least zero
     */
    public void newObstacles(Snake snek, Coin coin, int amount) {
        newObstacles(snek, coin, amount, null);
    }

    /**
     * Adds walls while also leaving a reserved cell clear.
     *
     * @param snek player snake whose cells are excluded
     * @param coin scoring coin whose cell is excluded
     * @param amount maximum number of walls to add, at least zero
     * @param reservedPosition reserved cell, or {@code null} if there is none
     */
    public void newObstacles(Snake snek, Coin coin, int amount, Point reservedPosition) {
        var available = shuffledFreeCells(snek, coin, reservedPosition);
        int count = Math.min(amount, available.size());
        obstacles.addAll(available.subList(0, count));
    }

    /**
     * Adds Classic walls whose layout keeps the open cells connected and gives each at least two exits.
     *
     * @param snake player snake whose cells are excluded
     * @param coin scoring coin whose cell is excluded
     * @param amount maximum number of walls to add
     * @param reservedPosition reserved cell, or {@code null} if there is none
     */
    void newConnectedObstacles(Snake snake, Coin coin, int amount, Point reservedPosition) {
        int targetCount = obstacles.size() + amount;
        for (Point candidate : shuffledFreeCells(snake, coin, reservedPosition)) {
            if (obstacles.size() >= targetCount) {
                return;
            }
            obstacles.add(candidate);
            if (!BoardConnectivity.isConnectedWithoutDeadEnds(x, y, obstacles)) {
                obstacles.removeLast();
            }
        }
    }

    /**
     * Builds a randomized list of wall candidates that excludes all occupied cells.
     *
     * @param snek player snake whose cells are excluded
     * @param coin scoring coin whose cell is excluded
     * @param reservedPosition reserved cell, or {@code null} if there is none
     * @return free in-bounds cells in shuffled order
     */
    private ArrayList<Point> shuffledFreeCells(Snake snek, Coin coin, Point reservedPosition) {
        var occupied = new HashSet<>(snek.getBody()); // Use occupied.contains(cell) to tell whether a cell is already taken. Compile all snake body, head and coins to hashset.
        occupied.add(snek.getHead());
        occupied.add(coin.getPos());
        occupied.add(reservedPosition);
        occupied.addAll(obstacles);

        var available = new ArrayList<Point>(); //Loop through the whole board and record free spaces.
        for (int column = 0; column < x; column++) {
            for (int row = 0; row < y; row++) {
                Point cell = new Point(column, row);
                if (!occupied.contains(cell)) {
                    available.add(cell);
                }
            }
        }

        Collections.shuffle(available, random);
        return available;
    }

    /**
     * Returns the wall drawing color.
     *
     * @return the wall fill color
     */
    public Color getColor() {
        return color;
    }

    /**
     * Exposes the current wall cells for placement, collision checks, and destruction.
     *
     * @return the live, mutable wall list
     */
    public ArrayList<Point> getObstacles() {
        return obstacles;
    }

    /** Removes all walls while retaining the board dimensions. */
    public void reset() {
        obstacles.clear();
    }
}
