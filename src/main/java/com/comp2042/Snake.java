package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.function.Predicate;


/** Tracks the player's segments, movement, and collisions on the grid. */
public class Snake {
    /** Whether an unprotected hit or a failed objective has ended the run. */
    private boolean dead = false;
    /** The mutable head position, copied when exposed to callers. */
    private final Point head = new Point();
    /** Body segments ordered from the tail to the neck. */
    private final ArrayList<Point> body = new ArrayList<>();
    /** Most recently removed tail segment, available for seasonal regrowth. */
    private Point vacatedTail;
    /** Number of board columns. */
    private final int gx;
    /** Number of board rows. */
    private final int gy;
    /** Whether the Wrap power-up currently allows crossing the board edge. */
    private boolean ignoreBorders = false;
    /** Whether the selected mode always allows crossing the board edge. */
    private boolean noBorder;
    /** The live collection of solid obstacles used for movement checks. */
    private Obstacle obstacle;
    /** Current heading in clockwise degrees from up. */
    private int snakeDir = 270;

    /**
     * Creates a two-segment snake facing left.
     *
     * @param x number of board columns
     * @param y number of board rows
     * @param noBorder whether movement always wraps at the edges
     * @param obstacle the shared board obstacles
     * @throws IllegalArgumentException if the board has fewer than two columns
     */
    public Snake(int x, int y, boolean noBorder, Obstacle obstacle) {
        this(x, y, noBorder, obstacle, 2);
    }

    /**
     * Places the snake horizontally near the center of the board, facing left.
     *
     * @param x number of board columns
     * @param y number of board rows
     * @param noBorder whether movement always wraps at the edges
     * @param obstacle the shared board obstacles
     * @param initialLength starting segment count, including the head
     * @throws IllegalArgumentException if the length is under two or wider than the board
     */
    public Snake(int x, int y, boolean noBorder, Obstacle obstacle, int initialLength) {
        if (initialLength < 2 || initialLength > x) {
            throw new IllegalArgumentException("Initial snake length must fit across the board");
        }
        this.obstacle = obstacle;
        this.noBorder = noBorder;
        int headX = Math.min(x / 2, x - initialLength);
        this.head.setLocation(headX, y / 2);
        for (int offset = initialLength - 1; offset >= 1; offset--) {
            this.body.add(new Point(headX + offset, y / 2));
        }
        this.gx = x;
        this.gy = y;
    }

    /**
     * Attempts one move without power-up protection.
     * Call {@link #ateCoin(Point)} after a successful move to settle the tail.
     *
     * @param dir direction code: U, D, L, or R
     */
    public void move(char dir) {
        tryMove(dir, null);
    }

    /**
     * Attempts one move against board edges, obstacles, and the body.
     *
     * @param dir direction code: U, D, L, or R
     * @param effects current power-up state, or {@code null} for an unprotected move
     * @return whether the head advanced and the caller should settle the tail
     */
    public boolean tryMove(char dir, PowerUpState effects) {
        return tryMove(dir, effects, position -> false);
    }

    /**
     * Attempts one move and checks additional hazards at the destination.
     * A blocked move restores the previous head and heading. Wrap applies before collision
     * checks, and Break can remove a solid obstacle at the destination.
     *
     * @param dir direction code: U, D, L, or R
     * @param effects current power-up state, or {@code null} for an unprotected move
     * @param danger test for additional hazards at the prospective head position
     * @return whether the head advanced and the caller should settle the tail
     */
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

    /**
     * Consumes an available Shield or marks the snake dead.
     *
     * @param effects current power-up state, or {@code null} for an unprotected hit
     */
    public void takeHit(PowerUpState effects) {
        dead = effects == null || !effects.consumeShield();
    }

    /** Marks the snake dead when a timed or competitive objective fails. */
    public void die() {
        dead = true;
    }

    /**
     * Settles a successful move and keeps the tail when the head collects a coin.
     *
     * @param coinPosition the current coin cell
     * @return whether the head collected the coin
     */
    public boolean ateCoin(Point coinPosition) {
        return ateCoin(coinPosition, Integer.MAX_VALUE);
    }

    /**
     * Settles a successful move by removing the old tail unless a coin allows growth.
     *
     * @param coinPosition the current coin cell
     * @param maxLength maximum allowed segment count, including the head
     * @return whether the head collected the coin, including when the snake is at its limit
     */
    public boolean ateCoin(Point coinPosition, int maxLength) {
        boolean collected = head.equals(coinPosition);
        if (!collected || body.size() + 1 > maxLength) {
            vacatedTail = body.removeFirst();
        }
        return collected;
    }

    /**
     * Adjusts the tail by one segment at a seasonal boundary.
     * Growth uses the previous tail cell when that cell is available.
     *
     * @param length desired segment count, including the head
     */
    void adjustPhaseLength(int length) {
        if (body.size() + 1 > length) {
            vacatedTail = body.removeFirst();
        } else if (body.size() + 1 < length && vacatedTail != null && !vacatedTail.equals(head)
                && !body.contains(vacatedTail) && !obstacle.getObstacles().contains(vacatedTail)) {
            body.addFirst(vacatedTail);
            vacatedTail = null;
        }
    }

    /**
     * Checks the current head position against the board limits.
     *
     * @return whether the head is outside the grid
     */
    private boolean borderControl() {
        return head.getX() < 0 || head.getY() < 0 || head.getX() >= gx || head.getY() >= gy;
    }

    /**
     * Tests for head overlap with a body segment.
     *
     * @return whether the body contains the head position
     */
    public boolean hitSelf() {
        return body.contains(head);
    }

    /**
     * Returns the segments in tail-to-neck order.
     *
     * @return a new list holding the current body points
     */
    public ArrayList<Point> getBody() {
        return new ArrayList<>(body);
    }

    /**
     * Returns the head position without exposing its mutable state.
     *
     * @return a copy of the head cell
     */
    public Point getHead() {
        return new Point(head);
    }

    /**
     * Reports the snake's current survival state.
     *
     * @return whether the snake is dead
     */
    public boolean getDead() {
        return dead;
    }

    /**
     * Sets temporary wrapping at the edges.
     *
     * @param ign whether the current Wrap effect permits crossing the edges
     */
    public void ignoreBorders(boolean ign) {
        ignoreBorders = ign;
    }

    /**
     * Returns the heading used by the movement and rendering code.
     *
     * @return clockwise degrees from up
     */
    public int getSnakeDir() {
        return snakeDir;
    }

}
