package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.function.Predicate;


public class Snake {
    private boolean dead = false;
    private final Point head = new Point();
    private final ArrayList<Point> body = new ArrayList<>();
    private final int gx;
    private final int gy;
    private boolean ignoreBorders = false;
    private boolean noBorder;
    private Obstacle obstacle;
    private int snakeDir = 270;

    public Snake(int x, int y, boolean noBorder, Obstacle obstacle) {
        this.obstacle = obstacle;
        this.noBorder = noBorder;
        this.head.setLocation(x / 2, y / 2);
        this.body.add(new Point(x / 2 + 1, y / 2));
        this.gx = x;
        this.gy = y;
    }

    public void move(char dir) {
        tryMove(dir, null);
    }

    /** Returns false when a collision prevents movement, including a shielded hit. */
    public boolean tryMove(char dir, PowerUpState effects) {
        return tryMove(dir, effects, position -> false);
    }

    public boolean tryMove(char dir, PowerUpState effects, Predicate<Point> danger) {
        if (dead) {
            return false;
        }
        int previousDirection = snakeDir;
        Point previousHead = new Point(head); // Copies previous head position, adds it to the body list. Can be used to undo position.
        body.add(previousHead);
        switch (dir) {
            case 'U':
                snakeDir = 0;
                head.translate(0, -1);
                break;

            case 'D':
                snakeDir = 180;
                head.translate(0, 1);
                break;

            case 'L':
                snakeDir = 270;
                head.translate(-1, 0);
                break;

            case 'R':
                snakeDir = 90;
                head.translate(1, 0);
                break;
        }

        // Moved checks outside of cases to avoid code duplication
        if (borderControl() && (ignoreBorders || noBorder)) { // Checks if snake head is out of bounds
            head.setLocation(Math.floorMod(head.x, gx), Math.floorMod(head.y, gy));
        }
        if (effects != null && effects.hasBreak()) {
            obstacle.getObstacles().removeIf(head::equals);
        }
        boolean hitBody = body.size() > 4 && hitSelf() && !body.get(0).equals(head);
        if (borderControl() || obstacle.getObstacles().contains(head) || hitBody || danger.test(head)) {
            head.setLocation(previousHead);
            snakeDir = previousDirection;
            body.remove(body.size() - 1);
            takeHit(effects);
            return false;
        }
        return true;
    }

    public void takeHit(PowerUpState effects) {
        dead = effects == null || !effects.consumeShield();
    }

    public boolean ateCoin(Point coinPosition) {
        return ateCoin(coinPosition, Integer.MAX_VALUE);
    }

    public boolean ateCoin(Point coinPosition, int maxLength) {
        boolean collected = head.equals(coinPosition);
        if (!collected || body.size() + 1 > maxLength) {
            body.remove(0);
        }
        return collected;
    }

    private boolean borderControl() {
        return head.getX() < 0 || head.getY() < 0 || head.getX() >= gx || head.getY() >= gy;
    }

    public boolean hitSelf() {
        return body.contains(head);
    }

    public ArrayList<Point> getBody() {
        return new ArrayList<>(body);
    }

    public Point getHead() {
        return new Point(head);
    }

    public boolean getDead() {
        return dead;
    }

    public void ignoreBorders(boolean ign) {
        ignoreBorders = ign;
    }

    public int getSnakeDir() {
        return snakeDir;
    }

}
