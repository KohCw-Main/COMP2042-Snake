package com.comp2042;

import javafx.scene.paint.Color;
import java.math.BigDecimal;

public class Game {
    private Color color = Color.web("feffe4");
    private int width;
    private int height;
    private int score;
    private int maxScore;
    private double multiplier;
    private long scoreTenths;
    private double speed;
    private boolean powerUp;
    private boolean noBorder;
    private final PowerUpState powerUps = new PowerUpState();

    public Game(int x, int y, boolean powerUp, char difficulty) {
        if (difficulty == 'E') {
            speed = 8.5;
            noBorder = true;
        } else if (difficulty == 'N') {
            speed = 8.5;
            noBorder = false;
        } else if (difficulty == 'H') {
            speed = 13;
            noBorder = false;
        }
        this.powerUp = powerUp;
        width = x;
        height = y;
        maxScore = x * y - 2;
        this.powerUp = powerUp;
        if (height > 50) {
            multiplier = 10;
        } else {
            multiplier = 20;
        }
    }

    public boolean gameWon() {
        return score == maxScore;
    }

    public void incScore() {
        score++;
    }

    public void decMaxScore(int num) {
        this.maxScore -= num; //Includes the silver coin itself 
    }

    public void incMaxScore(int num) {
        maxScore += num;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void resetScore() { // resetScore now initializes score and scorepoints to default each time you start a new game.
        powerUps.reset();
        score = 0;
        scoreTenths = 0;
        maxScore = width * height - 2;
    }

    public Color getColor() {
        return color;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public void addPoints(int n) {
        scoreTenths += Math.round(n * powerUps.getScoreMultiplier() * 10);
    }

    public double getScorePoints() {
        return scoreTenths / 10.0;
    }

    public String getScoreText() {
        return BigDecimal.valueOf(scoreTenths, 1).stripTrailingZeros().toPlainString();
    }

    public PowerUpState getPowerUps() {
        return powerUps;
    }

    public boolean isPowerUp() {
        return powerUp;
    }

    public double getSpeed() {
        return speed;
    }

    public boolean isNoBorder() {
        return noBorder;
    }
}
