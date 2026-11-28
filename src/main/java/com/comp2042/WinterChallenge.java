package com.comp2042;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The rival snake and coin race for one Unlimited Winter phase. */
public final class WinterChallenge {
    public static final int WINNING_LEAD = 5;
    public static final int LOSING_DEFICIT = 2;
    public static final double MOVES_PER_SECOND = 5.5;

    public enum MoveResult { MOVED, COLLECTED_COIN, HIT_PLAYER, BLOCKED }

    private enum Direction {
        UP(0, -1, 0), RIGHT(1, 0, 90), DOWN(0, 1, 180), LEFT(-1, 0, 270);

        private final int dx;
        private final int dy;
        private final int angle;

        Direction(int dx, int dy, int angle) {
            this.dx = dx;
            this.dy = dy;
            this.angle = angle;
        }

        private Point offset(Point point, int distance) {
            return new Point(point.x + dx * distance, point.y + dy * distance);
        }
    }

    private record Spawn(Point head, Direction direction) { }
    private record SearchCell(Point position, Point firstStep) { }

    private final int width;
    private final int height;
    private final ArrayDeque<Point> segments = new ArrayDeque<>();
    private Direction direction = Direction.LEFT;
    private int playerCoins;
    private int rivalCoins;

    public WinterChallenge(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** Starts the race with a rival away from the player and leaves a free cell for the coin. */
    public boolean activate(Snake player, Obstacle obstacles) {
        if (!segments.isEmpty()) {
            return true;
        }
        Point playerHead = player.getHead();
        var occupied = new HashSet<>(player.getBody());
        occupied.add(playerHead);
        occupied.addAll(obstacles.getObstacles());
        int room = width * height - occupied.size() - 1;
        for (int length = Math.min(Game.UNLIMITED_SNAKE_LENGTH, room); length > 0; length--) {
            Spawn spawn = findSpawn(playerHead, occupied, length);
            if (spawn != null) {
                direction = spawn.direction();
                for (int offset = length - 1; offset >= 0; offset--) {
                    segments.addLast(direction.offset(spawn.head(), -offset));
                }
                return true;
            }
        }
        return false;
    }

    private Spawn findSpawn(Point playerHead, Set<Point> occupied, int length) {
        Spawn best = null;
        int bestDistance = -1;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Point head = new Point(x, y);
                int distance = distance(head, playerHead);
                if (distance <= bestDistance || occupied.contains(head)) {
                    continue;
                }
                for (Direction facing : Direction.values()) {
                    if (fits(head, facing, length, occupied)) {
                        best = new Spawn(head, facing);
                        bestDistance = distance;
                        break;
                    }
                }
            }
        }
        return best;
    }

    private boolean fits(Point head, Direction facing, int length, Set<Point> occupied) {
        for (int offset = 1; offset < length; offset++) {
            Point segment = facing.offset(head, -offset);
            if (!insideBoard(segment) || occupied.contains(segment)) {
                return false;
            }
        }
        Point neck = facing.offset(head, -1);
        for (Direction step : Direction.values()) {
            Point next = step.offset(head, 1);
            if (insideBoard(next) && (length == 1 || !next.equals(neck)) && !occupied.contains(next)) {
                return true;
            }
        }
        return false;
    }

    /** Takes one grid step toward the shared coin, preferring a route clear of the player. */
    public MoveResult move(Point coin, Snake player, Obstacle obstacles) {
        if (!isActive()) {
            return MoveResult.BLOCKED;
        }
        var blocked = new HashSet<>(segments);
        if (segments.size() > 2) {
            blocked.remove(segments.getFirst()); // This step vacates the tail cell.
        }
        blocked.addAll(obstacles.getObstacles());
        var playerCells = new HashSet<>(player.getBody());
        playerCells.add(player.getHead());
        var safeCellsBlocked = new HashSet<>(blocked);
        safeCellsBlocked.addAll(playerCells);
        Point next = findStep(coin, safeCellsBlocked, false);
        if (next == null) {
            next = findStep(coin, blocked, true);
        }
        if (next == null) {
            return MoveResult.BLOCKED;
        }
        if (playerCells.contains(next)) {
            return MoveResult.HIT_PLAYER;
        }
        updateDirection(next);
        boolean collected = next.equals(coin);
        if (!collected || segments.size() >= Game.UNLIMITED_SNAKE_LENGTH) {
            segments.removeFirst();
        }
        segments.addLast(next);
        if (collected) {
            rivalCoins++;
            return MoveResult.COLLECTED_COIN;
        }
        return MoveResult.MOVED;
    }

    private Point findStep(Point coin, Set<Point> blocked, boolean allowClosest) {
        var queue = new ArrayDeque<SearchCell>();
        var visited = new HashSet<Point>();
        Point head = segments.getLast();
        visited.add(head);
        queue.addLast(new SearchCell(head, null));
        Point closestStep = null;
        int closestDistance = Integer.MAX_VALUE;
        while (!queue.isEmpty()) {
            SearchCell cell = queue.removeFirst();
            if (cell.position().equals(coin)) {
                return cell.firstStep();
            }
            if (allowClosest && cell.firstStep() != null) {
                int distance = distance(cell.position(), coin);
                if (distance < closestDistance) {
                    closestStep = cell.firstStep();
                    closestDistance = distance;
                }
            }
            for (Direction step : Direction.values()) {
                Point next = step.offset(cell.position(), 1);
                if (insideBoard(next) && !blocked.contains(next) && visited.add(next)) {
                    queue.addLast(new SearchCell(next, cell.firstStep() == null ? next : cell.firstStep()));
                }
            }
        }
        return closestStep;
    }

    private void updateDirection(Point next) {
        Point head = segments.getLast();
        for (Direction step : Direction.values()) {
            if (next.equals(step.offset(head, 1))) {
                direction = step;
                return;
            }
        }
    }

    private boolean insideBoard(Point point) {
        return point.x >= 0 && point.x < width && point.y >= 0 && point.y < height;
    }

    private int distance(Point first, Point second) {
        return Math.abs(first.x - second.x) + Math.abs(first.y - second.y);
    }

    public void recordPlayerCoin() {
        if (isActive()) {
            playerCoins++;
        }
    }

    public boolean isActive() {
        return !segments.isEmpty() && !isComplete() && !hasLost();
    }

    public boolean isComplete() {
        return playerCoins - rivalCoins >= WINNING_LEAD;
    }

    public boolean hasLost() {
        return rivalCoins - playerCoins >= LOSING_DEFICIT;
    }

    public int getPlayerCoins() {
        return playerCoins;
    }

    public int getRivalCoins() {
        return rivalCoins;
    }

    public Point getHead() {
        return segments.isEmpty() ? null : new Point(segments.getLast());
    }

    public List<Point> getBody() {
        return segments.stream().limit(Math.max(0, segments.size() - 1)).map(Point::new).toList();
    }

    public List<Point> getOccupiedCells() {
        return segments.stream().map(Point::new).toList();
    }

    public boolean occupies(Point point) {
        return segments.contains(point);
    }

    public int getSnakeDir() {
        return direction.angle;
    }

    public void reset() {
        segments.clear();
        direction = Direction.LEFT;
        playerCoins = 0;
        rivalCoins = 0;
    }
}
