package com.comp2042;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.Collection;

/** Checks four-direction routes through the cells left open by walls. */
final class BoardConnectivity {
    private static final int[][] DIRECTIONS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private BoardConnectivity() { }

    static boolean validDimensions(int width, int height) {
        return width > 0 && height > 0 && (long) width * height <= Integer.MAX_VALUE;
    }

    static boolean isConnected(int width, int height, Collection<Point> walls) {
        return hasOpenRoutes(width, height, walls, 0);
    }

    static boolean isConnectedWithoutDeadEnds(int width, int height, Collection<Point> walls) {
        return hasOpenRoutes(width, height, walls, 2);
    }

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

    private static boolean contains(int width, int height, int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }
}
