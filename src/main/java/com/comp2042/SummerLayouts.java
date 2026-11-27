package com.comp2042;

import java.awt.Point;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;

/** Reads the four player-designed Summer formations and checks their open routes. */
public final class SummerLayouts {
    private static final String RESOURCE = "/resources/levels/summer-layouts.txt";
    private static List<Layout> defaultLayouts;

    private SummerLayouts() { }

    /** Named wall cells; input and returned points are copied to protect the design. */
    public record Layout(String name, List<Point> cells) {
        public Layout {
            Objects.requireNonNull(name, "Layout name");
            Objects.requireNonNull(cells, "Layout cells");
            cells = copyPoints(cells);
        }

        @Override
        public List<Point> cells() {
            return copyPoints(cells);
        }
    }

    /**
     * Reads four blocks headed by [Layout name], followed by the board's rows.
     * A dot means open ground and # means a wall. Empty and // comment lines are ignored.
     * The caller retains ownership of the reader.
     */
    public static List<Layout> load(Reader reader, int width, int height) throws IOException {
        if (!validDimensions(width, height)) {
            throw new IOException("Summer layout dimensions must be positive and fit in an integer grid");
        }
        BufferedReader lines = reader instanceof BufferedReader buffered
                ? buffered : new BufferedReader(Objects.requireNonNull(reader, "Layout reader"));
        List<Layout> layouts = new ArrayList<>();
        HashSet<String> names = new HashSet<>();
        String name = null;
        List<Point> walls = new ArrayList<>();
        int row = 0;
        int lineNumber = 0;
        String line;
        while ((line = lines.readLine()) != null) {
            lineNumber++;
            if (line.isBlank() || line.stripLeading().startsWith("//")) {
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]")) {
                if (name != null) {
                    layouts.add(validateLayout(name, walls, row, width, height));
                }
                name = line.substring(1, line.length() - 1).trim();
                if (name.isEmpty()) {
                    throw new IOException("Summer layout at line " + lineNumber + " needs a name");
                }
                if (!names.add(name.toLowerCase(Locale.ROOT))) {
                    throw new IOException("Summer layout names must be different: " + name);
                }
                walls = new ArrayList<>();
                row = 0;
                continue;
            }
            if (name == null) {
                throw new IOException("Expected [Layout name] before the grid at line " + lineNumber);
            }
            if (row >= height) {
                throw new IOException("Summer layout '" + name + "' has more than " + height + " rows");
            }
            if (line.length() != width) {
                throw new IOException("Summer layout '" + name + "', line " + lineNumber
                        + ": expected " + width + " cells but found " + line.length());
            }
            for (int column = 0; column < width; column++) {
                char cell = line.charAt(column);
                if (cell == '#') {
                    walls.add(new Point(column, row));
                } else if (cell != '.') {
                    throw new IOException("Summer layout '" + name + "', line " + lineNumber
                            + ", column " + (column + 1) + ": use only . and #");
                }
            }
            row++;
        }
        if (name != null) {
            layouts.add(validateLayout(name, walls, row, width, height));
        }
        if (layouts.size() != 4) {
            throw new IOException("Expected exactly four Summer layouts; found " + layouts.size());
        }
        return List.copyOf(layouts);
    }

    /** Picks one of the four bundled 20 by 20 designs, decoded and validated once. */
    public static Layout choose(int width, int height, Random random) {
        if (width != 20 || height != 20) {
            throw new IllegalArgumentException("The Summer formations require a 20 by 20 board");
        }
        Objects.requireNonNull(random, "Layout random source");
        List<Layout> layouts = defaults();
        return layouts.get(random.nextInt(layouts.size()));
    }

    /** Checks that every open cell can be reached through four-direction movement. */
    public static boolean isConnected(int width, int height, Collection<Point> walls) {
        if (!validDimensions(width, height) || walls == null) {
            return false;
        }
        HashSet<Point> blocked = new HashSet<>();
        for (Point wall : walls) {
            if (wall == null || wall.x < 0 || wall.x >= width || wall.y < 0 || wall.y >= height) {
                return false;
            }
            blocked.add(new Point(wall));
        }
        int open = width * height - blocked.size();
        if (open == 0) {
            return false;
        }
        Point start = null;
        for (int y = 0; y < height && start == null; y++) {
            for (int x = 0; x < width; x++) {
                Point cell = new Point(x, y);
                if (!blocked.contains(cell)) {
                    start = cell;
                    break;
                }
            }
        }
        boolean[][] visited = new boolean[width][height];
        ArrayDeque<Point> queue = new ArrayDeque<>();
        queue.add(start);
        visited[start.x][start.y] = true;
        int reachable = 0;
        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            Point cell = queue.removeFirst();
            reachable++;
            for (int[] direction : directions) {
                int x = cell.x + direction[0];
                int y = cell.y + direction[1];
                if (x >= 0 && x < width && y >= 0 && y < height && !visited[x][y]
                        && !blocked.contains(new Point(x, y))) {
                    visited[x][y] = true;
                    queue.addLast(new Point(x, y));
                }
            }
        }
        return reachable == open;
    }

    private static Layout validateLayout(String name, List<Point> walls, int rows,
                                         int width, int height) throws IOException {
        if (rows != height) {
            throw new IOException("Summer layout '" + name + "' needs " + height + " rows; found " + rows);
        }
        if (walls.isEmpty()) {
            throw new IOException("Summer layout '" + name + "' must contain at least one wall");
        }
        if (width * height - walls.size() < 8) {
            throw new IOException("Summer layout '" + name + "' needs at least eight open cells");
        }
        if (!isConnected(width, height, walls)) {
            throw new IOException("Summer layout '" + name + "' has disconnected open areas");
        }
        return new Layout(name, walls);
    }

    private static synchronized List<Layout> defaults() {
        if (defaultLayouts == null) {
            var stream = SummerLayouts.class.getResourceAsStream(RESOURCE);
            if (stream == null) {
                throw new UncheckedIOException(new IOException("Missing Summer formation file: " + RESOURCE));
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                defaultLayouts = load(reader, 20, 20);
            } catch (IOException failure) {
                throw new UncheckedIOException("Unable to read Summer formations", failure);
            }
        }
        return defaultLayouts;
    }

    private static List<Point> copyPoints(Collection<Point> points) {
        return points.stream().map(point -> new Point(Objects.requireNonNull(point, "Layout cell"))).toList();
    }

    private static boolean validDimensions(int width, int height) {
        return width > 0 && height > 0 && (long) width * height <= Integer.MAX_VALUE;
    }
}
