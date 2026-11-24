package com.comp2042;

import javafx.scene.paint.Color;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;

public class Obstacle {
    private Color color = Color.BLACK;
    private ArrayList<Point> obstacles = new ArrayList<>();
    private int x;
    private int y;

    public Obstacle(int x, int y) {
       this.x = x;
       this.y = y;
    }

    public void newObstacles(Snake snek, Coin coin, int amount) {
        newObstacles(snek, coin, amount, null);
    }

    public void newObstacles(Snake snek, Coin coin, int amount, Point reservedPosition) {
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

        Collections.shuffle(available); // Pick random cells from available list to be obstacles.
        int count = Math.min(amount, available.size());
        obstacles.addAll(available.subList(0, count));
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
