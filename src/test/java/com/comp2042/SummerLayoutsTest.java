package com.comp2042;

import java.awt.Point;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SummerLayoutsTest {
    private static final List<String> OPEN_ROUTE = List.of(
            ".....", ".....", "..#..", ".....", ".....");

    @Test
    void fourNamedGridsLoadInOrderAndIgnoreBlankAndCommentLines() throws Exception {
        String source = "// Four player designs\n\n" + blocks(4, OPEN_ROUTE);

        var layouts = SummerLayouts.load(new StringReader(source), 5, 5);

        assertEquals(List.of("Layout 1", "Layout 2", "Layout 3", "Layout 4"),
                layouts.stream().map(SummerLayouts.Layout::name).toList());
        for (var layout : layouts) {
            assertEquals(List.of(new Point(2, 2)), layout.cells());
            assertTrue(SummerLayouts.isConnected(5, 5, layout.cells()));
        }
        assertThrows(UnsupportedOperationException.class,
                () -> layouts.add(new SummerLayouts.Layout("Extra", List.of(new Point()))));
    }

    @Test
    void layoutCopiesInputAndOutputPointsAndLists() {
        Point original = new Point(2, 3);
        List<Point> input = new ArrayList<>(List.of(original));
        SummerLayouts.Layout layout = new SummerLayouts.Layout("Custom", input);
        original.setLocation(4, 4);
        input.clear();

        assertEquals(List.of(new Point(2, 3)), layout.cells());
        List<Point> returned = layout.cells();
        returned.getFirst().setLocation(0, 0);
        assertThrows(UnsupportedOperationException.class, () -> returned.add(new Point(1, 1)));
        assertEquals(List.of(new Point(2, 3)), layout.cells());
    }

    @Test
    void exactlyFourDifferentNonblankNamesAreRequired() {
        for (int count : new int[]{0, 3, 5}) {
            IOException failure = assertThrows(IOException.class,
                    () -> SummerLayouts.load(new StringReader(blocks(count, OPEN_ROUTE)), 5, 5));
            assertTrue(failure.getMessage().contains("four"));
        }
        String duplicate = blocks(4, OPEN_ROUTE).replace("[Layout 4]", "[layout 1]");
        assertThrows(IOException.class, () -> SummerLayouts.load(new StringReader(duplicate), 5, 5));
        String blank = blocks(4, OPEN_ROUTE).replace("[Layout 1]", "[   ]");
        assertThrows(IOException.class, () -> SummerLayouts.load(new StringReader(blank), 5, 5));
    }

    @Test
    void dimensionsRowLengthsCharactersAndMissingHeadersAreValidated() {
        String source = blocks(4, OPEN_ROUTE);
        for (int[] size : new int[][]{{0, 5}, {5, -1}, {4, 5}, {5, 4}, {5, 6}}) {
            assertThrows(IOException.class,
                    () -> SummerLayouts.load(new StringReader(source), size[0], size[1]));
        }
        String invalidCell = source.replaceFirst("\\.\\.\\.\\.\\.", "..@..");
        IOException character = assertThrows(IOException.class,
                () -> SummerLayouts.load(new StringReader(invalidCell), 5, 5));
        assertTrue(character.getMessage().contains("only . and #"));
        assertThrows(IOException.class,
                () -> SummerLayouts.load(new StringReader(".....\n" + source), 5, 5));
    }

    @Test
    void eachLayoutNeedsWallsAndEnoughOpenGround() {
        var empty = List.of(".....", ".....", ".....", ".....", ".....");
        IOException noWalls = assertThrows(IOException.class,
                () -> SummerLayouts.load(new StringReader(blocks(4, empty)), 5, 5));
        assertTrue(noWalls.getMessage().contains("at least one wall"));

        var packed = List.of("###", "###", "#..");
        IOException tooSmall = assertThrows(IOException.class,
                () -> SummerLayouts.load(new StringReader(blocks(4, packed)), 3, 3));
        assertTrue(tooSmall.getMessage().contains("eight open cells"));
    }

    @Test
    void wallRingsAndCompleteBarriersCannotCreateUnreachableOpenCells() {
        var ring = List.of(".....", ".###.", ".#.#.", ".###.", ".....");
        IOException disconnected = assertThrows(IOException.class,
                () -> SummerLayouts.load(new StringReader(blocks(4, ring)), 5, 5));
        assertTrue(disconnected.getMessage().contains("disconnected"));

        List<Point> barrier = new ArrayList<>();
        for (int y = 0; y < 5; y++) barrier.add(new Point(2, y));
        assertFalse(SummerLayouts.isConnected(5, 5, barrier));
        barrier.removeLast();
        assertTrue(SummerLayouts.isConnected(5, 5, barrier), "A gap reconnects both sides");
    }

    @Test
    void connectivityRejectsInvalidAndFullyBlockedBoardsAndCountsDuplicatesOnce() {
        assertTrue(SummerLayouts.isConnected(5, 5, List.of()));
        assertTrue(SummerLayouts.isConnected(5, 5, List.of(new Point(2, 2), new Point(2, 2))));
        assertFalse(SummerLayouts.isConnected(5, 5, List.of(new Point(-1, 0))));
        assertFalse(SummerLayouts.isConnected(5, 5, List.of(new Point(5, 0))));
        assertFalse(SummerLayouts.isConnected(0, 5, List.of()));
        assertFalse(SummerLayouts.isConnected(5, 5, null));
        List<Point> full = new ArrayList<>();
        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 5; y++) full.add(new Point(x, y));
        }
        assertFalse(SummerLayouts.isConnected(5, 5, full));
    }

    @Test
    void bundledLayoutsRequireTheGameBoardDimensionsBeforeReadingTheResource() {
        assertThrows(IllegalArgumentException.class, () -> SummerLayouts.choose(10, 20, new Random(1)));
        assertThrows(IllegalArgumentException.class, () -> SummerLayouts.choose(20, 10, new Random(1)));
    }

    @Test
    void bundledMazesHaveDistinctDesignsConnectedRoutesAndNoSingleCellDeadEnds() {
        Set<String> names = new HashSet<>();
        Set<Set<Point>> patterns = new HashSet<>();
        for (int index = 0; index < 4; index++) {
            int selected = index;
            SummerLayouts.Layout layout = SummerLayouts.choose(20, 20, new Random() {
                @Override
                public int nextInt(int bound) {
                    assertEquals(4, bound, "Every bundled design must be selectable");
                    return selected;
                }
            });
            Set<Point> walls = new HashSet<>(layout.cells());
            assertFalse(walls.isEmpty(), layout.name());
            assertTrue(names.add(layout.name()), "Bundled layout names must be unique");
            assertTrue(patterns.add(Set.copyOf(walls)), "Bundled obstacle patterns must differ");
            assertTrue(SummerLayouts.isConnected(20, 20, walls), layout.name());
            for (int y = 0; y < 20; y++) {
                for (int x = 0; x < 20; x++) {
                    if (walls.contains(new Point(x, y))) continue;
                    long exits = List.of(new Point(x - 1, y), new Point(x + 1, y),
                                    new Point(x, y - 1), new Point(x, y + 1)).stream()
                            .filter(cell -> cell.x >= 0 && cell.x < 20 && cell.y >= 0 && cell.y < 20)
                            .filter(cell -> !walls.contains(cell)).count();
                    assertTrue(exits >= 2, layout.name() + " has a dead end at (" + x + ", " + y + ")");
                }
            }
        }
        assertEquals(4, names.size());
        assertEquals(4, patterns.size());
    }

    private static String blocks(int count, List<String> rows) {
        StringBuilder source = new StringBuilder();
        for (int index = 1; index <= count; index++) {
            source.append("[Layout ").append(index).append("]\n");
            for (String row : rows) source.append(row).append('\n');
            source.append("\n// Next design\n");
        }
        return source.toString();
    }
}
