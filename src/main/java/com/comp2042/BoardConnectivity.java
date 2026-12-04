package com.comp2042;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.Collection;

/** Checks four-direction routes through the cells left open by walls. */
final class BoardConnectivity {
    /** Offsets to the four cells that share an edge with a cell. */
    private static final int[][] DIRECTIONS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Keeps grid checks as static operations. */
    private BoardConnectivity() { }

    /**
     * Checks that dimensions can be represented as a board.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @return whether both dimensions are positive and their product fits in an integer
     */
    static boolean validDimensions(int width, int height) {
        return width > 0 && height > 0 && (long) width * height <= Integer.MAX_VALUE;
    }

    /**
     * Checks whether all open cells share a single connected region.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param walls blocked cells to exclude from routes
     * @return whether the board has valid walls and a single nonempty open region
     */
    static boolean isConnected(int width, int height, Collection<Point> walls) {
        return hasOpenRoutes(width, height, walls, 0);
    }

    /**
     * Checks whether all open cells are connected and have at least two exits.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param walls blocked cells to exclude from routes
     * @return whether the board has a single nonempty open region without dead ends
     */
    static boolean isConnectedWithoutDeadEnds(int width, int height, Collection<Point> walls) {
        return hasOpenRoutes(width, height, walls, 2);
    }

    /**
     * Visits the open cells by breadth-first search and checks their exits.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param walls blocked cells to exclude from routes
     * @param minimumExits open neighbors required for each open cell
     * @return whether the open region is nonempty, connected, and meets the exit requirement
     */
    private static boolean hasOpenRoutes(int width, int height, Collection<Point> walls, int minimumExits) {
        if (!validDimensions(width, height) || walls == null) {
            return false;
        }
        boolean[][] blocked = new boolean[width][height];
        int open = width * height;
        for (Point wall : walls) {
            if (wall == null || !contains(width, height, wall.x, wall.y)) {
                return false;
            }
            if (!blocked[wall.x][wall.y]) {
                blocked[wall.x][wall.y] = true;
                open--;
            }
        }
        if (open == 0) {
            return false;
        }

        Point start = firstOpenCell(width, height, blocked);
        boolean[][] visited = new boolean[width][height];
        var queue = new ArrayDeque<Point>();
        queue.add(start);
        visited[start.x][start.y] = true;
        int reachable = 0;
        while (!queue.isEmpty()) {
            Point cell = queue.removeFirst();
            reachable++;
            int exits = 0;
            for (int[] direction : DIRECTIONS) {
                int x = cell.x + direction[0];
                int y = cell.y + direction[1];
                if (contains(width, height, x, y) && !blocked[x][y]) {
                    exits++;
                    if (!visited[x][y]) {
                        visited[x][y] = true;
                        queue.addLast(new Point(x, y));
                    }
                }
            }
            if (exits < minimumExits) {
                return false;
            }
        }
        return reachable == open;
    }

    /**
     * Locates the first available cell in row order.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param blocked grid marking wall cells
     * @return coordinates of the first open cell
     * @throws IllegalStateException if the grid has no open cells
     */
    private static Point firstOpenCell(int width, int height, boolean[][] blocked) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (!blocked[x][y]) {
                    return new Point(x, y);
                }
            }
        }
        throw new IllegalStateException("Expected an open cell");
    }

    /**
     * Checks whether a coordinate lies within the grid.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param x cell column
     * @param y cell row
     * @return whether the position is within the board bounds
     */
    private static boolean contains(int width, int height, int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }
}
