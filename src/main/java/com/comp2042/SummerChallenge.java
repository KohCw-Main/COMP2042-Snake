package com.comp2042;

import java.awt.Point;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Successful-move progress and obstacle preparation for one Unlimited Summer phase. */
public final class SummerChallenge {
    public static final int MOVE_GOAL = 200;
    public static final double PREVIEW_SECONDS = 3;

    private boolean activated;
    private int moves;
    private double previewSeconds;
    private String formationName = "";
    private final Set<Point> pendingCells = new LinkedHashSet<>();

    /** Selects a formation and begins its preview as soon as the Summer phase starts. */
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

    /** Advances the obstacle preview using running gameplay time; paused time is omitted. */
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

    /** True between phase entry and the two-hundredth successful move. */
    public boolean isActive() {
        return activated && !isComplete();
    }

    public boolean isComplete() {
        return moves >= MOVE_GOAL;
    }

    /** True while the chosen formation is still being announced. */
    public boolean isPreviewing() {
        return isActive() && previewSeconds > 0;
    }

    public int getMoves() {
        return moves;
    }

    public double getPreviewSeconds() {
        return previewSeconds;
    }

    public String getFormationName() {
        return formationName;
    }

    /** Returns independent copies of the formation cells awaiting materialization. */
    public List<Point> getPendingCells() {
        return pendingCells.stream().map(Point::new).toList();
    }

    /**
     * Removes cells only after the controller actually places their walls. Placement is
     * ignored during the preview; the complete formation appears when the warning ends.
     * A placed wall removed by Break therefore cannot be placed again by this phase.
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
