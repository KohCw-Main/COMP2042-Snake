package com.comp2042;

import java.awt.Point;
import java.util.Arrays;
import java.util.List;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.scene.transform.Scale;

public class GameView {
    public static final double SCORE_HEIGHT = 40;
    public static final double PANEL_WIDTH = 180;
    public static final double PANEL_GAP = 16;
    private static final Image imageHead = new Image("resources/views/res/snakehead.png");
    private static final Image imageBody = new Image("resources/views/res/snakebody.png");
    private static final Image imageTurn = new Image("resources/views/res/snaketurnleft.png");
    private static final Image imageTail = new Image("resources/views/res/snaketail.png");

    private static final class SpringBackground {
        private static final Image IMAGE = new Image(
                "resources/views/res/seasons/spring.png", 1024, 1024, true, true);
    }

    private static final class SummerBackground {
        private static final Image IMAGE = new Image(
                "resources/views/res/seasons/summer.png", 1024, 1024, true, true);
    }

    public Canvas gridCanvas;
    public GraphicsContext gc;
    public Label gameOverLabel;
    public Label gameWonLabel;
    public Label scoreLabel;
    private boolean gameOverVis = false;
    private boolean gameWonVis = false;

    private final Game game;
    private double renderScale = 1;
    private double viewportWidth = -1;
    private double viewportHeight = -1;
    private final int[][] turnArray;
    private Coin displayedCoin;
    private Snake displayedSnake;
    private Obstacle displayedObstacle;
    private PowerUpPickup displayedPickup;
    private PowerUpPanel powerUpPanel;

    public GameView(Game game) {
        this.game = game;
        turnArray = new int[game.getWidth()][game.getHeight()];
    }

    public void makeScene(Scene scene, Snake snek, Coin coin) {
        displayedSnake = snek;
        displayedCoin = coin;
        viewportWidth = -1;
        viewportHeight = -1;
        gridCanvas = new Canvas();
        gc = gridCanvas.getGraphicsContext2D();
        gc.setImageSmoothing(false);

        gameOverLabel = new Label("GAME OVER");
        gameOverLabel.setId("gameOverLabel");
        gameOverLabel.setVisible(false);
        gameWonLabel = new Label("YOU WON!");
        gameWonLabel.setId("gameWonLabel");
        gameWonLabel.setVisible(false);
        scoreLabel = new Label("Score: " + game.getScoreText());
        scoreLabel.setId("scoreLabel");
        powerUpPanel = new PowerUpPanel(game);

        Pane viewport = new Pane() {
            @Override
            protected void layoutChildren() {
                layoutBoard(getWidth(), getHeight());
            }
        };
        viewport.setPrefSize(game.getWidth() * game.getMultiplier() + PANEL_GAP + PANEL_WIDTH,
                game.getHeight() * game.getMultiplier() + SCORE_HEIGHT);
        viewport.setMinSize(0, 0);
        viewport.getStylesheets().add(
                Main.class.getResource("/resources/views/styling.css").toExternalForm());
        viewport.getChildren().addAll(gridCanvas, gameOverLabel, gameWonLabel, scoreLabel, powerUpPanel);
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

        if (width == viewportWidth && height == viewportHeight) {
            return;
        }
        viewportWidth = width;
        viewportHeight = height;

        // Calculates board's original pixel width and height, reserves space for score and stores the aspect ratio.
        double logicalWidth = game.getWidth() * game.getMultiplier();
        double logicalHeight = game.getHeight() * game.getMultiplier();
        renderScale = Math.min(width / (logicalWidth + PANEL_GAP + PANEL_WIDTH),
                height / (logicalHeight + SCORE_HEIGHT));
        double boardWidth = logicalWidth * renderScale;
        double boardHeight = logicalHeight * renderScale;
        double scoreHeight = SCORE_HEIGHT * renderScale;
        double left = (width - (logicalWidth + PANEL_GAP + PANEL_WIDTH) * renderScale) / 2;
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
        powerUpPanel.resize(PANEL_WIDTH, logicalHeight + SCORE_HEIGHT);
        powerUpPanel.getTransforms().setAll(new Scale(renderScale, renderScale));
        powerUpPanel.setLayoutX(left + boardWidth + PANEL_GAP * renderScale);
        powerUpPanel.setLayoutY(top);
        powerUpPanel.layout();
        renderBoard();
    }

    public void showShieldBlocked(boolean blocked) {
        powerUpPanel.setShieldBlocked(blocked);
    }

    public void setPowerUpPickup(PowerUpPickup pickup) {
        displayedPickup = pickup;
    }

    /** Updates countdown and effect labels without redrawing the game board. */
    public void refreshStatus() {
        powerUpPanel.update();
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
        if (game.getMode() == GameMode.UNLIMITED) {
            Image background = game.getSeason() == Season.SUMMER
                    ? SummerBackground.IMAGE : SpringBackground.IMAGE;
            gc.drawImage(background, 0, 0, gridCanvas.getWidth(), gridCanvas.getHeight());
        }

        double cellSize = game.getMultiplier() * renderScale;
        drawSummerPreview(cellSize);
        Point coinPosition = displayedCoin.getPos();
        gc.drawImage(displayedCoin.getImage(), coinPosition.x * cellSize, coinPosition.y * cellSize,
                cellSize - 3 * renderScale, cellSize - 3 * renderScale);

        if (displayedPickup != null) {
            Image icon = powerUpPanel.imageFor(displayedPickup.getType());
            Point position = displayedPickup.getPos();
            double iconScale = cellSize / Math.max(icon.getWidth(), icon.getHeight());
            double iconWidth = icon.getWidth() * iconScale;
            double iconHeight = icon.getHeight() * iconScale;
            gc.drawImage(icon, position.x * cellSize + (cellSize - iconWidth) / 2,
                    position.y * cellSize + (cellSize - iconHeight) / 2, iconWidth, iconHeight);
            double scoreFactor = displayedPickup.getType().getScoreMultiplier();
            if (scoreFactor > 1) {
                gc.setFill(Color.web("#19271e"));
                gc.fillRect(position.x * cellSize, (position.y + 0.55) * cellSize,
                        cellSize, cellSize * 0.45);
                gc.setFill(Color.WHITE);
                gc.setFont(javafx.scene.text.Font.font("SF Pixelate", cellSize * 0.36));
                gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
                gc.fillText(String.format(java.util.Locale.ROOT, "%.1fx", scoreFactor),
                        (position.x + 0.5) * cellSize, (position.y + 0.93) * cellSize);
            }
        }
        powerUpPanel.update();

        List<Point> body = displayedSnake.getBody();
        for (int index = 0; index < body.size(); index++) {
            drawBody(displayedSnake, body, index);
        }
        drawHead(displayedSnake);

        if (displayedObstacle != null) {
            gc.setFill(displayedObstacle.getColor());
            for (Point point : displayedObstacle.getObstacles()) {
                gc.fillRect(point.x * cellSize, point.y * cellSize, cellSize, cellSize);
            }
        }
        drawMeteor();
    }

    /** Marks future walls below sprites; pending cells remain marked until safe to place. */
    private void drawSummerPreview(double cellSize) {
        if (game.getMode() != GameMode.UNLIMITED || game.getSeason() != Season.SUMMER) {
            return;
        }
        gc.save();
        gc.setFill(Color.color(0.72, 0.74, 0.76, 0.35));
        gc.setStroke(Color.web("#a5a9ad"));
        gc.setLineWidth(Math.max(1, renderScale));
        gc.setLineDashes(3 * renderScale, 2 * renderScale);
        for (Point cell : game.getSummer().getPendingCells()) {
            double x = cell.x * cellSize;
            double y = cell.y * cellSize;
            gc.fillRect(x, y, cellSize, cellSize);
            gc.strokeRect(x + renderScale, y + renderScale,
                    cellSize - 2 * renderScale, cellSize - 2 * renderScale);
        }
        gc.restore();
    }
    private void drawMeteor() {
        MeteorChallenge meteors = game.getMeteors();
        Point target = meteors.getTarget();
        if (!meteors.isEnabled() || target == null) {
            return;
        }

        double cell = game.getMultiplier() * renderScale;
        double x = target.x * cell;
        double y = target.y * cell;
        gc.save();
        if (meteors.getPhase() == MeteorChallenge.Phase.WARNING) {
            gc.setFill(Color.color(1, 0.65, 0, 0.3));
            gc.fillRect(x, y, cell, cell);
            gc.setStroke(Color.web("#b96b09"));
            gc.setLineWidth(Math.max(1, 1.5 * renderScale));
            gc.setLineDashes(3 * renderScale, 2 * renderScale);
            gc.strokeRect(x + renderScale, y + renderScale,
                    cell - 2 * renderScale, cell - 2 * renderScale);
            gc.setFill(Color.web("#a04b00"));
            gc.setFont(javafx.scene.text.Font.font("SF Pixelate", cell * 0.7));
            gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
            gc.fillText("!", x + cell / 2, y + cell * 0.8);

            if (meteors.getRemainingSeconds() <= 0.8) {
                double fallProgress = 1 - meteors.getRemainingSeconds() / 0.8;
                double rockY = y + cell / 2 - (1 - fallProgress) * cell * 4;
                gc.setFill(Color.web("#ff9b29"));
                gc.fillRect(x + cell * 0.4, rockY - cell, cell * 0.2, cell);
                gc.setFill(Color.web("#72503d"));
                gc.fillOval(x + cell * 0.22, rockY - cell * 0.28, cell * 0.56, cell * 0.56);
                gc.setFill(Color.web("#bc865a"));
                gc.fillRect(x + cell * 0.32, rockY - cell * 0.15, cell * 0.18, cell * 0.18);
            }
        } else if (meteors.getPhase() == MeteorChallenge.Phase.IMPACT) {
            gc.setFill(Color.web("#f26124"));
            gc.fillRect(x, y, cell, cell);
            gc.setFill(Color.web("#ffc740"));
            gc.fillOval(x + cell * 0.1, y + cell * 0.1, cell * 0.8, cell * 0.8);
            gc.setFill(Color.web("#fff3ab"));
            gc.fillRect(x + cell * 0.3, y + cell * 0.3, cell * 0.4, cell * 0.4);
        }
        gc.restore();
    }

    private void drawHead(Snake snek) {
        drawSprite(imageHead, snek.getHead(), snek.getSnakeDir());
    }

    private void drawBody(Snake snek, List<Point> body, int index) {
        Point point = body.get(index);
        if (body.size() <= 1) {
            drawSprite(imageTail, point, snek.getSnakeDir());
        } else if (index == 0) {
            drawSprite(imageTail, point, tailRotation(point, body.get(1)));
        } else if (turnArray[point.x][point.y] != 0) {
            drawSprite(imageTurn, point, 90 * turnArray[point.x][point.y]);
        } else {
            int angle = point.y == body.get(index - 1).y ? 270 : 0;
            drawSprite(imageBody, point, angle);
        }
    }

    private void drawSprite(Image image, Point point, int angle) {
        double cellSize = game.getMultiplier() * renderScale;
        gc.save();
        gc.translate((point.x + 0.5) * cellSize, (point.y + 0.5) * cellSize);
        gc.rotate(angle);
        gc.drawImage(image, -cellSize / 2, -cellSize / 2, cellSize, cellSize);
        gc.restore();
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

    public void clearTurnAt(Point position) {
        turnArray[position.x][position.y] = 0;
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
        boolean timedOut = game.getMode() == GameMode.UNLIMITED
                && game.getSeason() == Season.SPRING && game.getSpring().isExpired();
        gameOverLabel.setText(timedOut ? "TIME UP" : "GAME OVER");
        boolean ended = snek.getDead() || timedOut;
        if (ended && !gameOverVis) {
            gameOverVis = true;
            gameOverLabel.setVisible(true);
        } else if (!ended && gameOverVis) {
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
        scoreLabel.setText("Score: " + game.getScoreText());
    }

}
