package com.comp2042;

import java.awt.Point;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Successful-move progress and obstacle preparation for one Unlimited Summer phase. */
public final class SummerChallenge {
    /** Number of successful moves needed to complete Summer. */
    public static final int MOVE_GOAL = 200;
    /** Seconds for which the formation is announced before placement. */
    public static final double PREVIEW_SECONDS = 3;

    /** Whether a formation has been selected for this Summer. */
    private boolean activated;
    /** Successful moves made in the current Summer. */
    private int moves;
    /** Gameplay seconds remaining in the maze preview. */
    private double previewSeconds;
    /** Display name of the selected formation. */
    private String formationName = "";
    /** Formation cells the controller has yet to place. */
    private final Set<Point> pendingCells = new LinkedHashSet<>();

    /** Creates an inactive challenge awaiting a maze layout. */
    public SummerChallenge() { }

    /**
     * Selects a formation and begins its preview on first activation.
     *
     * @param formationName display name of the maze
     * @param cells wall positions to preview and place
     * @throws NullPointerException if the name, cell collection, or a cell is null on first activation
     */
    public void activate(String formationName, Collection<Point> cells) {
        if (activated) {
            return;
        }
        Objects.requireNonNull(formationName);
        Objects.requireNonNull(cells);
        Set<Point> snapshot = new LinkedHashSet<>();
        for (Point cell : cells) {
            snapshot.add(new Point(Objects.requireNonNull(cell)));
        }
        this.formationName = formationName;
        pendingCells.addAll(snapshot);
        previewSeconds = PREVIEW_SECONDS;
        activated = true;
    }

    /**
     * Advances the obstacle preview using running gameplay time.
     *
     * @param seconds elapsed gameplay seconds, excluding pauses
     * @throws IllegalArgumentException if the duration is negative or nonfinite
     */
    public void advance(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Elapsed time must be finite and nonnegative");
        }
        if (!isActive()) {
            return;
        }
        double remaining = previewSeconds - seconds;
        previewSeconds = remaining > 1e-9 ? remaining : 0;
    }

    /** Counts one successful head movement in Summer, including during the preview. */
    public void recordMove() {
        if (isActive()) {
            moves++;
        }
    }

    /**
     * Checks whether Summer is running.
     *
     * @return whether a formation was selected and the move goal has yet to be reached
     */
    public boolean isActive() {
        return activated && !isComplete();
    }

    /**
     * Checks the move goal.
     *
     * @return whether the required number of moves was made
     */
    public boolean isComplete() {
        return moves >= MOVE_GOAL;
    }

    /**
     * Checks whether the walls are still being announced.
     *
     * @return whether the phase and the preview are both active
     */
    public boolean isPreviewing() {
        return isActive() && previewSeconds > 0;
    }

    /**
     * Gets the current phase progress.
     *
     * @return number of successful moves
     */
    public int getMoves() {
        return moves;
    }

    /**
     * Gets the remaining preview duration.
     *
     * @return gameplay seconds left in the preview
     */
    public double getPreviewSeconds() {
        return previewSeconds;
    }

    /**
     * Gets the selected formation's name.
     *
     * @return the formation name, or an empty string before activation
     */
    public String getFormationName() {
        return formationName;
    }

    /**
     * Gets the formation cells awaiting placement.
     *
     * @return independent copies of the pending wall positions
     */
    public List<Point> getPendingCells() {
        return pendingCells.stream().map(Point::new).toList();
    }

    /**
     * Removes cells only after the controller actually places their walls. Placement is
     * ignored during the preview. The complete formation appears when the warning ends.
     * A placed wall removed by Break therefore cannot be placed again by this phase.
     *
     * @param cells wall positions that were placed
     * @throws NullPointerException if the cell collection is null
     */
    public void markPlaced(Collection<Point> cells) {
        Objects.requireNonNull(cells);
        if (isActive() && !isPreviewing()) {
            pendingCells.removeAll(cells);
        }
    }

    /** Prepares a fresh, inactive Summer with no retained formation or progress. */
    public void reset() {
        activated = false;
        moves = 0;
        previewSeconds = 0;
        formationName = "";
        pendingCells.clear();
    }
}
