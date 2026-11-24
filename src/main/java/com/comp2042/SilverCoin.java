package com.comp2042;

import javafx.scene.image.Image;
import java.awt.Point;

public class SilverCoin extends Coin {
    private static final Image image = new Image("resources/views/res/silvercoin.png", 64, 64, true, false);

    public SilverCoin(int x, int y, Snake snek, Obstacle obstacle) {
        this(x, y, snek, obstacle, null);
    }

    public SilverCoin(int x, int y, Snake snek, Obstacle obstacle, Point reservedPosition) {
        super(x, y, snek, obstacle, reservedPosition);
    }

    public Image getImage() {
        return image;
    }

    public int getPoints() {
        int points = 5;
        return points;
    }
}
