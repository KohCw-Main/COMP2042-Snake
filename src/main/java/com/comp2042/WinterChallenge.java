package com.comp2042;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The rival snake and coin race for one Unlimited Winter phase. */
public final class WinterChallenge {
    /** Coin lead that completes Winter for the player. */
    public static final int WINNING_LEAD = 4;
    /** Coin lead for the rival that ends the run. */
    public static final int LOSING_DEFICIT = 2;
    /** Rival movement rate before Slow Time. */
    public static final double MOVES_PER_SECOND = 5;

    /** Outcome of an attempted rival step. */
    public enum MoveResult {
        /** The rival moved into an empty cell. */
        MOVED,
        /** The rival moved into the shared coin's cell and collected it. */
        COLLECTED_COIN,
        /** The intended destination was occupied by the player. */
        HIT_PLAYER,
        /** The rival could not move or the race was inactive. */
        BLOCKED
    }

    /** Grid offsets and sprite angles for the four facing directions. */
    private enum Direction {
        /** Faces the preceding row. */
        UP(0, -1, 0),
        /** Faces the next column. */
        RIGHT(1, 0, 90),
        /** Faces the next row. */
        DOWN(0, 1, 180),
        /** Faces the preceding column. */
        LEFT(-1, 0, 270);

        /** Horizontal change per step. */
        private final int dx;
        /** Vertical change per step. */
        private final int dy;
        /** Sprite rotation in degrees. */
        private final int angle;

        /**
         * Associates a grid direction with a sprite rotation.
         *
         * @param dx column change per step
         * @param dy row change per step
         * @param angle sprite rotation in degrees
         */
        Direction(int dx, int dy, int angle) {
            this.dx = dx;
            this.dy = dy;
            this.angle = angle;
        }

        /**
         * Translates a position along this direction.
         *
         * @param point starting coordinates
         * @param distance number of cells, negative for the opposite direction
         * @return a new position at the requested offset
         */
        private Point offset(Point point, int distance) {
            return new Point(point.x + dx * distance, point.y + dy * distance);
        }
    }

    /**
     * Candidate placement for the rival at the start of Winter.
     *
     * @param head position of the rival's head
     * @param direction initial facing direction
     */
    private record Spawn(Point head, Direction direction) { }
    /**
     * A visited route position and the step used to leave the rival's head.
     *
     * @param position grid cell reached by the route
     * @param firstStep first move on the route, or null at the starting cell
     */
    private record SearchCell(Point position, Point firstStep) { }

    /** Board width in cells. */
    private final int width;
    /** Board height in cells. */
    private final int height;
    /** Current rival segments ordered from tail to head. */
    private final ArrayDeque<Point> segments = new ArrayDeque<>();
    /** Current facing direction of the rival's head. */
    private Direction direction = Direction.LEFT;
    /** Player's coin count for this Winter. */
    private int playerCoins;
    /** Rival's coin count for this Winter. */
    private int rivalCoins;

    /**
     * Creates a Winter race before the rival is placed.
     *
     * @param width board width in cells
     * @param height board height in cells
     */
    public WinterChallenge(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /**
     * Places the rival away from the player and leaves a free cell for the coin.
     *
     * @param player snake whose cells are unavailable for rival placement
     * @param obstacles walls whose cells are unavailable for rival placement
     * @return whether a rival was placed or its segments were already on the board
     */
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

    /**
     * Finds the farthest valid head position for a given rival length.
     *
     * @param playerHead head position used to rank candidate placements
     * @param occupied cells unavailable for the rival
     * @param length number of rival segments, including the head
     * @return a valid spawn position and direction, or null if none fits
     */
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

    /**
     * Checks space for the rival's body and an initial move.
     *
     * @param head proposed head position, assumed free
     * @param facing proposed facing direction
     * @param length number of rival segments, including the head
     * @param occupied cells unavailable for the rival
     * @return whether the body fits and the head has an available neighboring cell
     */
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

    /**
     * Takes one grid step toward the shared coin, preferring a route clear of the player.
     *
     * @param coin position of the shared coin
     * @param player player snake used to evaluate routes and collisions
     * @param obstacles walls excluded from the rival's path
     * @return outcome of the attempted step
     */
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

    /**
     * Searches routes to the shared coin by breadth-first search.
     *
     * @param coin target position
     * @param blocked cells excluded from the search
     * @param allowClosest whether to choose a route to the nearest reachable cell if the coin is blocked
     * @return the first step on the selected route, or null if the search yields no step
     */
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

    /**
     * Updates the facing direction to match the next step.
     *
     * @param next adjacent cell the rival will enter
     */
    private void updateDirection(Point next) {
        Point head = segments.getLast();
        for (Direction step : Direction.values()) {
            if (next.equals(step.offset(head, 1))) {
                direction = step;
                return;
            }
        }
    }

    /**
     * Checks whether a position is on the board.
     *
     * @param point position to check
     * @return whether the cell is in bounds
     */
    private boolean insideBoard(Point point) {
        return point.x >= 0 && point.x < width && point.y >= 0 && point.y < height;
    }

    /**
     * Measures grid distance without considering walls.
     *
     * @param first starting cell
     * @param second ending cell
     * @return Manhattan distance between the cells
     */
    private int distance(Point first, Point second) {
        return Math.abs(first.x - second.x) + Math.abs(first.y - second.y);
    }

    /** Counts a coin the player collected during an active race. */
    public void recordPlayerCoin() {
        if (isActive()) {
            playerCoins++;
        }
    }

    /**
     * Checks whether the race is running.
     *
     * @return whether the rival is present and neither snake has reached its required lead
     */
    public boolean isActive() {
        return !segments.isEmpty() && !isComplete() && !hasLost();
    }

    /**
     * Checks whether the player meets the Winter goal.
     *
     * @return whether the player leads by at least {@link #WINNING_LEAD} coins
     */
    public boolean isComplete() {
        return playerCoins - rivalCoins >= WINNING_LEAD;
    }

    /**
     * Checks whether the rival has won the race.
     *
     * @return whether the rival leads by at least {@link #LOSING_DEFICIT} coins
     */
    public boolean hasLost() {
        return rivalCoins - playerCoins >= LOSING_DEFICIT;
    }

    /**
     * Gets the player's race progress.
     *
     * @return player coins collected during this Winter
     */
    public int getPlayerCoins() {
        return playerCoins;
    }

    /**
     * Gets the rival's race progress.
     *
     * @return rival coins collected during this Winter
     */
    public int getRivalCoins() {
        return rivalCoins;
    }

    /**
     * Gets the rival's head position.
     *
     * @return a copy of the head position, or null when the rival has no segments
     */
    public Point getHead() {
        return segments.isEmpty() ? null : new Point(segments.getLast());
    }

    /**
     * Gets the rival's body separately from its head.
     *
     * @return copied body positions ordered from the tail toward the head, excluding the head
     */
    public List<Point> getBody() {
        return segments.stream().limit(Math.max(0, segments.size() - 1)).map(Point::new).toList();
    }

    /**
     * Gets all cells excluded by rival occupancy.
     *
     * @return copies of all segment positions, from tail to head
     */
    public List<Point> getOccupiedCells() {
        return segments.stream().map(Point::new).toList();
    }

    /**
     * Checks whether a position is occupied by any rival segment.
     *
     * @param point position to check
     * @return whether the rival occupies that cell
     */
    public boolean occupies(Point point) {
        return segments.contains(point);
    }

    /**
     * Gets the rival head's sprite orientation.
     *
     * @return clockwise rotation in degrees from the upward sprite orientation
     */
    public int getSnakeDir() {
        return direction.angle;
    }

    /** Clears the rival, its facing direction, and both race scores. */
    public void reset() {
        segments.clear();
        direction = Direction.LEFT;
        playerCoins = 0;
        rivalCoins = 0;
    }
}
