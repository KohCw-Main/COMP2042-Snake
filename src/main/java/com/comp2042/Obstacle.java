package com.comp2042;

import javafx.scene.paint.Color;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Random;

public class Obstacle {
    private Color color = Color.BLACK;
    private ArrayList<Point> obstacles = new ArrayList<>();
    private int x;
    private int y;
    private final Random random;

    public Obstacle(int x, int y) {
        this(x, y, new Random());
    }

    Obstacle(int x, int y, Random random) {
        this.x = x;
        this.y = y;
        this.random = random;
    }

    public void newObstacles(Snake snek, Coin coin, int amount) {
        newObstacles(snek, coin, amount, null);
    }

    public void newObstacles(Snake snek, Coin coin, int amount, Point reservedPosition) {
        var available = shuffledFreeCells(snek, coin, reservedPosition);
        int count = Math.min(amount, available.size());
        obstacles.addAll(available.subList(0, count));
    }

    /** Adds Classic walls while preserving connected routes without dead ends. */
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

    public Color getColor() {
        return color;
    }

    public ArrayList<Point> getObstacles() {
        return obstacles;
    }

    public void reset() {
        obstacles.clear();
    }
}
