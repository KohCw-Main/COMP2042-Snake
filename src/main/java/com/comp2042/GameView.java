package com.comp2042;

import java.awt.Point;
import java.util.Arrays;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class GameView {
    private static final double SCORE_HEIGHT = 40;
    private final ImageView imageHead = new ImageView(new Image("resources/views/res/snakehead.png"));
    private final ImageView imageBody = new ImageView(new Image("resources/views/res/snakebody.png"));
    private final ImageView imageTurn = new ImageView(new Image("resources/views/res/snaketurnleft.png"));
    private final ImageView imageTail = new ImageView(new Image("resources/views/res/snaketail.png"));

    public Canvas gridCanvas;
    public GraphicsContext gc;
    public Label gameOverLabel;
    public Label gameWonLabel;
    public Label scoreLabel;
    private boolean gameOverVis = false;
    private boolean gameWonVis = false;

    private final Game game;
    private double renderScale = 1;
    private final int[][] turnArray;
    private Coin displayedCoin;
    private Snake displayedSnake;
    private Obstacle displayedObstacle;

    public GameView(Game game) {
        this.game = game;
        turnArray = new int[game.getWidth()][game.getHeight()];
    }

    public void makeScene(Scene scene, Snake snek, Coin coin) {
        displayedSnake = snek;
        displayedCoin = coin;
        gridCanvas = new Canvas();
        gc = gridCanvas.getGraphicsContext2D();
        gc.setImageSmoothing(false);

        gameOverLabel = new Label("GAME OVER");
        gameOverLabel.setId("gameOverLabel");
        gameOverLabel.setVisible(false);
        gameWonLabel = new Label("YOU WON!");
        gameWonLabel.setId("gameWonLabel");
        gameWonLabel.setVisible(false);
        scoreLabel = new Label("Score: " + game.getScorePoints());
        scoreLabel.setId("scoreLabel");

        Pane viewport = new Pane() {
            @Override
            protected void layoutChildren() {
                layoutBoard(getWidth(), getHeight());
            }
        };
        viewport.setPrefSize(game.getWidth() * game.getMultiplier(),
                game.getHeight() * game.getMultiplier() + SCORE_HEIGHT);
        viewport.setMinSize(0, 0);
        viewport.getStylesheets().add(
                Main.class.getResource("/resources/views/styling.css").toExternalForm());
        viewport.getChildren().addAll(gridCanvas, gameOverLabel, gameWonLabel, scoreLabel);
        for (Node child : viewport.getChildren()) {
            child.setManaged(false);
        }
        gameOverLabel.setAlignment(Pos.CENTER);
        gameWonLabel.setAlignment(Pos.CENTER);
        scoreLabel.setAlignment(Pos.CENTER);
        scene.setRoot(viewport);
        layoutBoard(scene.getWidth(), scene.getHeight());
    }

    private void layoutBoard(double width, double height) {
        if (width <= 0 || height <= 0) {
            return;
        }

        // Calculates board's original pixel width and height, reserves space for score and stores the aspect ratio.
        double logicalWidth = game.getWidth() * game.getMultiplier();
        double logicalHeight = game.getHeight() * game.getMultiplier();
        renderScale = Math.min(width / logicalWidth, height / (logicalHeight + SCORE_HEIGHT));
        double boardWidth = logicalWidth * renderScale;
        double boardHeight = logicalHeight * renderScale;
        double scoreHeight = SCORE_HEIGHT * renderScale;
        double left = (width - boardWidth) / 2;
        double top = (height - boardHeight - scoreHeight) / 2;

        // When enlarged or minimized, redraw the game board and reposition it.
        gridCanvas.setWidth(boardWidth);
        gridCanvas.setHeight(boardHeight);
        gridCanvas.relocate(left, top);
        scoreLabel.setStyle("-fx-font-size: " + 20 * renderScale + "px;");
        gameOverLabel.setStyle("-fx-font-size: " + 30 * renderScale + "px;");
        gameWonLabel.setStyle("-fx-font-size: " + 30 * renderScale + "px;");
        scoreLabel.resizeRelocate(left, top + boardHeight, boardWidth, scoreHeight);
        gameOverLabel.resizeRelocate(left, top + 10 * renderScale, boardWidth, scoreHeight);
        gameWonLabel.resizeRelocate(left, top + 10 * renderScale, boardWidth, scoreHeight);
        renderBoard();
    }

    public void scaleToFullscreen(boolean fullScreen, Stage stage, Obstacle obstacle, Snake snek, Coin coin) {
        stage.setFullScreen(fullScreen);
    }

    public void drawGrid(Coin coin, Snake snek, Obstacle obstacle, GraphicsContext gc, boolean a, int b) {
        displayedCoin = coin;
        displayedSnake = snek;
        displayedObstacle = obstacle;
        Point tail = snek.getBody().get(0);
        turnArray[tail.x][tail.y] = 0;
        renderBoard();
    }

    private void renderBoard() {
        gc.setFill(game.getColor());
        gc.fillRect(0, 0, gridCanvas.getWidth(), gridCanvas.getHeight());

        double cellSize = game.getMultiplier() * renderScale;
        Point coinPosition = displayedCoin.getPos();
        gc.drawImage(displayedCoin.getImage(), coinPosition.x * cellSize, coinPosition.y * cellSize,
                cellSize - 3 * renderScale, cellSize - 3 * renderScale);

        int bodyIndex = 0;
        for (Point point : displayedSnake.getBody()) {
            drawBody(displayedSnake, point, bodyIndex++);
        }
        drawHead(displayedSnake);

        if (displayedObstacle != null) {
            gc.setFill(displayedObstacle.getColor());
            for (Point point : displayedObstacle.getObstacles()) {
                gc.fillRect(point.x * cellSize, point.y * cellSize, cellSize, cellSize);
            }
        }
    }
    private void drawHead(Snake snek) {
        imageHead.setRotate(snek.getSnakeDir());
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        Image rotatedImage = imageHead.snapshot(params, null);
        gc.drawImage(rotatedImage, (snek.getHead().x * game.getMultiplier()) * renderScale, (snek.getHead().y * game.getMultiplier()) * renderScale, game.getMultiplier() * renderScale, game.getMultiplier() * renderScale);
    }

    private void drawBody(Snake snek, Point point, int index) {
        Image rotatedImage;
        if (snek.getBody().size() <= 1) {
            imageTail.setRotate(snek.getSnakeDir());
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = imageTail.snapshot(params, null);
        } else if (index == 0) {
            Point next = snek.getBody().get(1); // get the segment beside the tail, calculate angle and pass it down to setRotate to apply
            imageTail.setRotate(tailRotation(point, next));
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = imageTail.snapshot(params, null);
        } else if (index > 0 && (turnArray[(int) snek.getBody().get(index).getX()][(int) snek.getBody().get(index).getY()] != 0)) {
            imageTurn.setRotate(90 * turnArray[(int) snek.getBody().get(index).getX()][(int) snek.getBody().get(index).getY()]);
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = imageTurn.snapshot(params, null);
        } else {
            imageBody.setRotate(point.y == snek.getBody().get(index - 1).y ? 270 : 0);
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = imageBody.snapshot(params, null);
        }

        gc.drawImage(rotatedImage, (point.x * game.getMultiplier()) * renderScale, (point.y * game.getMultiplier()) * renderScale, game.getMultiplier() * renderScale, game.getMultiplier() * renderScale);
    }

    private int tailRotation(Point tail, Point next) {
        if (tail.x == next.x) { //Check if two cells are same column (aka a vertical connection)
            int rowDifference = next.y - tail.y; // Check for vertical direction difference
            boolean pointsUp = rowDifference == -1 || rowDifference == game.getHeight() - 1;
            return pointsUp ? 0 : 180; // If either of these conditions are true, the snake is pointing up, otherwise it is pointing down
        }

        int columnDifference = next.x - tail.x; // Check for horizontal direction difference
        boolean pointsLeft = columnDifference == -1 || columnDifference == game.getWidth() - 1;
        return pointsLeft ? 270 : 90; // If either of these conditions are true, the snake is pointing left, otherwise it is pointing right
    }

    public void resetTurns() {
        for (int[] column : turnArray) {
            Arrays.fill(column, 0);
        }
    }

    public void turnDir(Snake snek, KeyCode previousKey, KeyCode key) {
        if ((previousKey == KeyCode.LEFT && key == KeyCode.UP) || (previousKey == KeyCode.DOWN && key == KeyCode.RIGHT)) {
            turnArray[(int) snek.getHead().getX()][(int) snek.getHead().getY()] = 2;
        } else if ((previousKey == KeyCode.LEFT && key == KeyCode.DOWN) || (previousKey == KeyCode.UP && key == KeyCode.RIGHT)) {
            turnArray[(int) snek.getHead().getX()][(int) snek.getHead().getY()] = 3;
        } else if ((previousKey == KeyCode.RIGHT && key == KeyCode.UP) || (previousKey == KeyCode.DOWN && key == KeyCode.LEFT)) {
            turnArray[(int) snek.getHead().getX()][(int) snek.getHead().getY()] = 1;
        } else if ((previousKey == KeyCode.UP && key == KeyCode.LEFT) || (previousKey == KeyCode.RIGHT && key == KeyCode.DOWN)) {
            turnArray[(int) snek.getHead().getX()][(int) snek.getHead().getY()] = 4;
        } else turnArray[(int) snek.getHead().getX()][(int) snek.getHead().getY()] = 0;
    }

    public void gameOver(Snake snek) {
        if (snek.getDead() && !gameOverVis) {
            gameOverVis = true;
            gameOverLabel.setVisible(true);
        } else if (!snek.getDead() && gameOverVis) {
            gameOverLabel.setVisible(false);
            gameOverVis = false;
        }
    }

    public void gameWon() {
        if (game.gameWon() && !gameWonVis) {
            gameWonVis = true;
            gameWonLabel.setVisible(true);
        } else if (!game.gameWon() && gameWonVis) {
            gameWonVis = false;
            gameWonLabel.setVisible(false);
        }
    }

    public void updateScoreLabel() {
        scoreLabel.setText("Score: " + game.getScorePoints());
    }

}
