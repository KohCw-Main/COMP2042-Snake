package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SummerChallengeTest {
    @Test
    void firstActivationBeginsThePreviewAndEnablesMovementProgress() {
        SummerChallenge summer = new SummerChallenge();
        summer.recordMove();
        summer.advance(100);

        assertFalse(summer.isActive());
        assertFalse(summer.isComplete());
        assertFalse(summer.isPreviewing());
        assertEquals(0, summer.getMoves());
        assertEquals(0, summer.getPreviewSeconds());
        assertEquals("", summer.getFormationName());
        assertTrue(summer.getPendingCells().isEmpty());

        summer.activate("Crossroads", List.of(new Point(3, 4)));

        assertTrue(summer.isActive());
        assertTrue(summer.isPreviewing());
        assertEquals("Crossroads", summer.getFormationName());
        assertEquals(SummerChallenge.PREVIEW_SECONDS, summer.getPreviewSeconds());
        assertEquals(0, summer.getMoves(), "The phase transition itself is not a movement");
        summer.recordMove();
        assertEquals(1, summer.getMoves(), "Movement during the announced preview still counts");
    }

    @Test
    void exactlyTwoHundredSuccessfulMovesCompleteSummer() {
        SummerChallenge summer = new SummerChallenge();
        summer.activate("Islands", List.of());
        for (int move = 0; move < 199; move++) {
            summer.recordMove();
        }
        assertEquals(199, summer.getMoves());
        assertTrue(summer.isActive());
        assertFalse(summer.isComplete());

        summer.recordMove();

        assertEquals(200, summer.getMoves());
        assertTrue(summer.isComplete());
        assertFalse(summer.isActive());
        assertFalse(summer.isPreviewing());
        summer.recordMove();
        summer.advance(100);
        summer.activate("Another layout", List.of(new Point(1, 1)));
        assertEquals(200, summer.getMoves());
        assertEquals("Islands", summer.getFormationName());
    }

    @Test
    void previewUsesOnlySuppliedRunningTimeAndExpiresWithoutFloatingPointResidue() {
        SummerChallenge summer = new SummerChallenge();
        Point wall = new Point(5, 5);
        summer.activate("Corners", List.of(wall));
        summer.advance(0.5);
        assertEquals(SummerChallenge.PREVIEW_SECONDS - 0.5, summer.getPreviewSeconds());
        summer.markPlaced(List.of(wall));
        assertEquals(List.of(wall), summer.getPendingCells(), "Preview walls cannot become solid early");

        // No advance call represents paused gameplay; the model has no wall-clock dependency.
        for (int tick = 0; tick < 100; tick++) {
            summer.advance((SummerChallenge.PREVIEW_SECONDS - 0.5) / 100);
        }

        assertEquals(0, summer.getPreviewSeconds());
        assertFalse(summer.isPreviewing());
        assertTrue(summer.isActive());
        assertEquals(List.of(wall), summer.getPendingCells(), "Ending the preview does not place a wall itself");
    }

    @Test
    void formationCellsAreDeduplicatedAndCannotBeMutatedThroughInputsOrResults() {
        Point first = new Point(3, 4);
        Point second = new Point(5, 6);
        List<Point> formation = new ArrayList<>(List.of(first, second, new Point(first)));
        SummerChallenge summer = new SummerChallenge();
        summer.activate("Islands", formation);
        first.translate(10, 10);
        second.translate(20, 20);
        formation.clear();

        assertEquals(List.of(new Point(3, 4), new Point(5, 6)), summer.getPendingCells());
        summer.getPendingCells().getFirst().translate(100, 100);
        assertEquals(List.of(new Point(3, 4), new Point(5, 6)), summer.getPendingCells());
    }

    @Test
    void materializedFormationIsRemovedFromThePendingSetAndCannotRespawn() {
        Point placed = new Point(2, 3);
        Point other = new Point(4, 5);
        SummerChallenge summer = new SummerChallenge();
        summer.activate("Lanes", List.of(placed, other));
        summer.advance(SummerChallenge.PREVIEW_SECONDS);

        summer.markPlaced(List.of(placed, other));

        assertTrue(summer.getPendingCells().isEmpty());
        summer.advance(100);
        summer.recordMove();
        assertTrue(summer.getPendingCells().isEmpty(),
                "A solid wall destroyed by Break must not reappear in the placement queue");
    }

    @Test
    void laterCoinCollectionsDoNotRestartThePreviewOrReplaceTheChosenFormation() {
        SummerChallenge summer = new SummerChallenge();
        Point original = new Point(2, 3);
        summer.activate("Original", List.of(original));
        summer.advance(1.25);
        summer.recordMove();

        summer.activate("Replacement", List.of(new Point(4, 5)));

        assertEquals("Original", summer.getFormationName());
        assertEquals(SummerChallenge.PREVIEW_SECONDS - 1.25, summer.getPreviewSeconds());
        assertEquals(1, summer.getMoves());
        assertEquals(List.of(original), summer.getPendingCells());
    }

    @Test
    void resetClearsTheGoalAndFormationAndAllowsAnotherActivation() {
        SummerChallenge summer = new SummerChallenge();
        summer.activate("Old", List.of(new Point(2, 3)));
        summer.advance(1);
        summer.recordMove();

        summer.reset();

        assertFalse(summer.isActive());
        assertFalse(summer.isComplete());
        assertFalse(summer.isPreviewing());
        assertEquals(0, summer.getMoves());
        assertEquals(0, summer.getPreviewSeconds());
        assertEquals("", summer.getFormationName());
        assertTrue(summer.getPendingCells().isEmpty());
        summer.activate("New", List.of(new Point(6, 7)));
        assertTrue(summer.isActive());
        assertEquals("New", summer.getFormationName());
        assertEquals(SummerChallenge.PREVIEW_SECONDS, summer.getPreviewSeconds());
    }

    @Test
    void invalidElapsedTimesAreRejectedBeforeAndAfterActivation() {
        SummerChallenge summer = new SummerChallenge();
        for (boolean active : new boolean[]{false, true}) {
            if (active) {
                summer.activate("Layout", List.of());
            }
            for (double elapsed : new double[]{-1, Double.NaN,
                    Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
                assertThrows(IllegalArgumentException.class, () -> summer.advance(elapsed));
            }
        }
        assertEquals(SummerChallenge.PREVIEW_SECONDS, summer.getPreviewSeconds());
        summer.advance(0);
        assertEquals(SummerChallenge.PREVIEW_SECONDS, summer.getPreviewSeconds());
    }
}
