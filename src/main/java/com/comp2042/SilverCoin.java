package com.comp2042;

import javafx.scene.image.Image;
import java.awt.Point;

/** A scoring coin whose collection triggers phase two in Classic Normal and Hard. */
public class SilverCoin extends Coin {
    /** Sprite that distinguishes the phase trigger from an ordinary coin. */
    private static final Image image = new Image("resources/views/res/silvercoin.png", 64, 64, true, false);

    /**
     * Places a silver coin away from the snake and walls.
     *
     * @param x board width in cells
     * @param y board height in cells
     * @param snek player snake whose cells are excluded
     * @param obstacle board walls whose cells are excluded
     * @throws IllegalStateException if no free cell remains
     */
    public SilverCoin(int x, int y, Snake snek, Obstacle obstacle) {
        this(x, y, snek, obstacle, null);
    }

    /**
     * Places a silver coin while leaving a reserved pickup cell free.
     *
     * @param x board width in cells
     * @param y board height in cells
     * @param snek player snake whose cells are excluded
     * @param obstacle board walls whose cells are excluded
     * @param reservedPosition reserved cell, or {@code null} if there is none
     * @throws IllegalStateException if no free cell remains
     */
    public SilverCoin(int x, int y, Snake snek, Obstacle obstacle, Point reservedPosition) {
        super(x, y, snek, obstacle, reservedPosition);
    }

    /**
     * {@inheritDoc}
     *
     * @return the shared silver coin image
     */
    public Image getImage() {
        return image;
    }

    /**
     * {@inheritDoc}
     *
     * @return five base points before applying multipliers
     */
    public int getPoints() {
        int points = 5;
        return points;
    }
}
