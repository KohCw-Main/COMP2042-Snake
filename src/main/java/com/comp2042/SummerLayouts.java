package com.comp2042;

import java.awt.Point;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;

/** Reads the four player-designed Summer formations and checks their open routes. */
public final class SummerLayouts {
    /** Classpath resource containing the bundled formation grids. */
    private static final String RESOURCE = "/resources/levels/summer-layouts.txt";
    /** Validated bundled layouts, initialized on first use. */
    private static List<Layout> defaultLayouts;

    /** Keeps layout loading and selection as static operations. */
    private SummerLayouts() { }

    /**
     * Named wall formation with defensive copies of its positions.
     *
     * @param name display name of the maze
     * @param cells coordinates of the formation walls
     */
    public record Layout(String name, List<Point> cells) {
        /**
         * Creates a named wall formation from a snapshot of the supplied positions.
         *
         * @param name display name of the maze
         * @param cells coordinates of the formation walls
         * @throws NullPointerException if the name, cell list, or a cell is null
         */
        public Layout {
            Objects.requireNonNull(name, "Layout name");
            Objects.requireNonNull(cells, "Layout cells");
            cells = copyPoints(cells);
        }

        /**
         * Gets the formation's wall coordinates.
         *
         * @return independent copies of the wall cells
         */
        @Override
        public List<Point> cells() {
            return copyPoints(cells);
        }
    }

    /**
     * Reads four blocks headed by [Layout name], followed by the board's rows.
     * A dot means open ground and # means a wall. Empty and // comment lines are ignored.
     * The caller retains ownership of the reader.
     *
     * @param reader source of the layout text
     * @param width expected width of each layout in cells
     * @param height expected height of each layout in cells
     * @return the four validated formations in input order
     * @throws IOException if the source cannot be read or its layouts are invalid
     * @throws NullPointerException if the reader is null
     */
    public static List<Layout> load(Reader reader, int width, int height) throws IOException {
        if (!BoardConnectivity.validDimensions(width, height)) {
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

    /**
     * Picks one of the four bundled 20 by 20 designs, decoded and validated once.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param random source for selecting the formation
     * @return a randomly selected bundled layout
     * @throws IllegalArgumentException if the board is not 20 by 20
     * @throws NullPointerException if the random source is null
     * @throws UncheckedIOException if the bundled layout resource cannot be read or validated
     */
    public static Layout choose(int width, int height, Random random) {
        if (width != 20 || height != 20) {
            throw new IllegalArgumentException("The Summer formations require a 20 by 20 board");
        }
        Objects.requireNonNull(random, "Layout random source");
        List<Layout> layouts = defaults();
        return layouts.get(random.nextInt(layouts.size()));
    }

    /**
     * Checks that every open cell can be reached through four-direction movement.
     *
     * @param width board width in cells
     * @param height board height in cells
     * @param walls blocked cells to exclude from routes
     * @return whether the board has valid walls and a single nonempty open region
     */
    public static boolean isConnected(int width, int height, Collection<Point> walls) {
        return BoardConnectivity.isConnected(width, height, walls);
    }

    /**
     * Validates a parsed formation before accepting it.
     *
     * @param name display name of the layout
     * @param walls parsed wall cells
     * @param rows number of rows read from the source
     * @param width expected layout width
     * @param height expected layout height
     * @return the validated formation
     * @throws IOException if the formation has the wrong height, no walls, fewer than eight open cells,
     *         or disconnected open cells
     */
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

    /**
     * Loads and validates the bundled formations on first access.
     *
     * @return the cached bundled formations
     * @throws UncheckedIOException if the resource is missing, unreadable, or invalid
     */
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

    /**
     * Copies coordinates to avoid sharing mutable points.
     *
     * @param points coordinates to copy
     * @return an unmodifiable list of independent point copies
     * @throws NullPointerException if any supplied coordinate is null
     */
    private static List<Point> copyPoints(Collection<Point> points) {
        return points.stream().map(point -> new Point(Objects.requireNonNull(point, "Layout cell"))).toList();
    }
}
